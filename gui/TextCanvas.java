package gui;

import editor.Editor;

import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.font.FontRenderContext;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the document: line numbers, text, selection, blinking cursor, bookmark
 * marks,
 * and search matches. It only reads the editor through the Editor interface.
 */
class TextCanvas extends JComponent implements Scrollable {
    private static final long serialVersionUID = 1L;

    static final Color BG = new Color(0xFBFBF8);
    static final Color GUTTER_BG = new Color(0xEEF1F5);
    static final Color GUTTER_FG = new Color(0x8A93A0);
    static final Color TEXT = new Color(0x1E2430);
    static final Color CURRENT_LINE = new Color(0xEAF2FF);
    static final Color CARET = new Color(0x1F5FD6);
    static final Color MATCH = new Color(0xFFE08A);
    static final Color MARK = new Color(0xE0533D);
    static final Color ERROR = new Color(0xB3261E);

    private static final int TEXT_PAD = 12;
    private static final int TOP_PAD = 8;
    private static final float DEFAULT_FONT_SIZE = 16.5f;
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    private float fontSize = DEFAULT_FONT_SIZE;
    private Font font = Theme.monoFont(Font.PLAIN, fontSize);
    private Font small = Theme.uiFont(Font.PLAIN, 13.5f);
    private Theme theme = Theme.LIGHT;
    private Editor editor;
    private String paintError;
    private String noEditorReason = "";

    // Search highlights
    private int matchLine = -1, matchCol, matchLen;
    private String searchPattern = "";

    // Selection anchor
    private boolean hasSelection;
    private int selAnchorLine, selAnchorCol;

    // Syntax highlighting
    private SyntaxHighlighter.Language language = SyntaxHighlighter.Language.PLAIN;
    private int[] lineStartStates = new int[0];

    // Blinking & smear caret
    private boolean caretVisible = true;
    private final Timer caretTimer;
    private final Timer smearTimer;
    private double headX = -1, headY = -1, tailX = -1, tailY = -1;
    private double targetCaretX = -1, targetCaretY = -1;

    TextCanvas() {
        setFocusable(true);
        setFocusTraversalKeysEnabled(false); // let the editor receive Tab
        setOpaque(true);
        setBackground(theme.canvasBg());
        ToolTipManager.sharedInstance().registerComponent(this);

        caretTimer = new Timer(530, e -> {
            caretVisible = !caretVisible;
            repaint();
        });
        caretTimer.setRepeats(true);

        smearTimer = new Timer(16, e -> stepSmear());
        smearTimer.setRepeats(true);

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                caretVisible = true;
                caretTimer.restart();
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                caretTimer.stop();
                caretVisible = false;
                repaint();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                setCursor(e.getX() >= gutterWidth()
                        ? Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR)
                        : Cursor.getDefaultCursor());
            }
        });
    }

    void resetCaretBlink() {
        caretVisible = true;
        if (isFocusOwner()) {
            caretTimer.restart();
        }
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        setBackground(theme.canvasBg());
        repaint();
    }

    void setEditor(Editor editor) {
        setEditor(editor, "");
    }

    void setEditor(Editor editor, String reason) {
        this.editor = editor;
        this.noEditorReason = reason;
        this.headX = -1;
        this.tailX = -1;
        smearTimer.stop();
        clearMatch();
        clearSelection();
    }

    void setLanguage(SyntaxHighlighter.Language language) {
        this.language = language == null ? SyntaxHighlighter.Language.PLAIN : language;
        recomputeSyntaxStates();
        repaint();
    }

    SyntaxHighlighter.Language language() {
        return language;
    }

    private void recomputeSyntaxStates() {
        if (editor == null || language == SyntaxHighlighter.Language.PLAIN) {
            lineStartStates = new int[0];
            return;
        }
        try {
            int n = editor.lineCount();
            int[] states = new int[n];
            int state = SyntaxHighlighter.STATE_NORMAL;
            for (int i = 0; i < n; i++) {
                states[i] = state;
                state = SyntaxHighlighter.tokenize(editor.lineText(i), language, state).endState;
            }
            lineStartStates = states;
        } catch (RuntimeException e) {
            lineStartStates = new int[0];
        }
    }

    // ------------------------------------------------------------ zoom

    float fontSize() {
        return fontSize;
    }

    int zoomPercent() {
        return Math.round((fontSize / DEFAULT_FONT_SIZE) * 100f);
    }

    void setFontSize(float size) {
        float clamped = Math.max(10f, Math.min(32f, size));
        if (Math.abs(clamped - this.fontSize) < 0.01f) {
            return;
        }
        this.fontSize = clamped;
        this.font = Theme.monoFont(Font.PLAIN, clamped);
        this.small = Theme.uiFont(Font.PLAIN, Math.max(11f, clamped - 3.5f));
        textChanged();
    }

    void zoomIn() {
        setFontSize(fontSize + 1f);
    }

    void zoomOut() {
        setFontSize(fontSize - 1f);
    }

    void resetZoom() {
        setFontSize(DEFAULT_FONT_SIZE);
    }

    // ------------------------------------------------------------ search

    void setMatch(int line, int col, int len) {
        matchLine = line;
        matchCol = col;
        matchLen = len;
        repaint();
    }

    void setSearchPattern(String pattern) {
        this.searchPattern = pattern == null ? "" : pattern;
        repaint();
    }

    void clearMatch() {
        matchLine = -1;
        repaint();
    }

    // ------------------------------------------------------------ selection

    void setSelectionAnchor(int line, int col) {
        this.selAnchorLine = line;
        this.selAnchorCol = col;
        this.hasSelection = true;
    }

    void clearSelection() {
        this.hasSelection = false;
        repaint();
    }

    boolean hasSelection() {
        return selectionRange() != null;
    }

    /**
     * Returns {startLine, startCol, endLine, endCol} in document order, or null if
     * empty.
     */
    int[] selectionRange() {
        if (!hasSelection || editor == null) {
            return null;
        }
        try {
            int curLine = editor.cursorLine();
            int curCol = editor.cursorColumn();
            if (selAnchorLine == curLine && selAnchorCol == curCol) {
                return null;
            }
            if (selAnchorLine < curLine || (selAnchorLine == curLine && selAnchorCol < curCol)) {
                return new int[] { selAnchorLine, selAnchorCol, curLine, curCol };
            }
            return new int[] { curLine, curCol, selAnchorLine, selAnchorCol };
        } catch (RuntimeException e) {
            return null;
        }
    }

    String selectedText() {
        int[] r = selectionRange();
        if (r == null || editor == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int line = r[0]; line <= r[2]; line++) {
            String text = editor.lineText(line);
            int c0 = (line == r[0]) ? Math.min(r[1], text.length()) : 0;
            int c1 = (line == r[2]) ? Math.min(r[3], text.length()) : text.length();
            sb.append(text, c0, c1);
            if (line < r[2]) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    int selectedCharCount() {
        int[] r = selectionRange();
        if (r == null || editor == null) {
            return 0;
        }
        int count = 0;
        for (int line = r[0]; line <= r[2]; line++) {
            int len = editor.lineLength(line);
            int c0 = (line == r[0]) ? Math.min(r[1], len) : 0;
            int c1 = (line == r[2]) ? Math.min(r[3], len) : len;
            count += Math.max(0, c1 - c0);
            if (line < r[2]) {
                count++; // newline
            }
        }
        return count;
    }

    // ------------------------------------------------------------ geometry

    int charWidth() {
        return getFontMetrics(font).charWidth('m');
    }

    double exactCharWidth() {
        return font.getStringBounds("m", FRC).getWidth();
    }

    int xOf(int col) {
        return (int) Math.round(col * exactCharWidth());
    }

    int lineHeight() {
        return getFontMetrics(font).getHeight() + 5;
    }

    int gutterWidth() {
        int digits = 4;
        if (editor != null) {
            try {
                digits = Math.max(4, String.valueOf(editor.lineCount()).length());
            } catch (RuntimeException ignored) {
                // fallback
            }
        }
        StringBuilder sample = new StringBuilder();
        for (int i = 0; i < digits; i++) {
            sample.append('0');
        }
        return 20 + getFontMetrics(small).stringWidth(sample.toString()) + 12;
    }

    int columnAt(int x) {
        return Math.max(0, (int) Math.round((x - gutterWidth() - TEXT_PAD) / exactCharWidth()));
    }

    int lineAt(int y) {
        return Math.max(0, (y - TOP_PAD) / lineHeight());
    }

    void textChanged() {
        resetCaretBlink();
        int lines = 1, longest = 0;
        try {
            lines = editor.lineCount();
            for (int i = 0; i < lines; i++) {
                longest = Math.max(longest, editor.lineLength(i));
            }
        } catch (RuntimeException e) {
            // drawn as an error by paintComponent
        }
        setPreferredSize(new Dimension(gutterWidth() + 60 + xOf(longest), TOP_PAD + lines * lineHeight() + 60));
        recomputeSyntaxStates();
        revalidate();
        try {
            int curLine = editor.cursorLine();
            int curCol = editor.cursorColumn();
            int y = TOP_PAD + curLine * lineHeight();
            int x = gutterWidth() + TEXT_PAD + xOf(curCol);
            targetCaretX = x;
            targetCaretY = y;
            if (headX < 0) {
                headX = tailX = x;
                headY = tailY = y;
            } else if (Math.abs(targetCaretX - tailX) > 1.0 || Math.abs(targetCaretY - tailY) > 1.0) {
                if (!smearTimer.isRunning()) {
                    smearTimer.start();
                }
            }
            scrollRectToVisible(new Rectangle(Math.max(0, x - 48), Math.max(0, y - 8), 96, lineHeight() + 16));
        } catch (RuntimeException e) {
            // ignored: cursor methods not ready yet
        }
        repaint();
    }

    private void stepSmear() {
        headX += (targetCaretX - headX) * 0.48;
        headY += (targetCaretY - headY) * 0.48;
        tailX += (targetCaretX - tailX) * 0.24;
        tailY += (targetCaretY - tailY) * 0.24;
        if (Math.abs(targetCaretX - headX) < 0.6 && Math.abs(targetCaretY - headY) < 0.6
                && Math.abs(targetCaretX - tailX) < 0.6 && Math.abs(targetCaretY - tailY) < 0.6) {
            headX = tailX = targetCaretX;
            headY = tailY = targetCaretY;
            smearTimer.stop();
        }
        repaint();
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (editor == null || e.getX() > gutterWidth()) {
            return null;
        }
        int line = lineAt(e.getY());
        try {
            if (line < 0 || line >= editor.lineCount()) {
                return null;
            }
            List<String> names = new ArrayList<>();
            for (String name : editor.bookmarkNames()) {
                if (editor.bookmarkLine(name) == line) {
                    names.add(name);
                }
            }
            if (!names.isEmpty()) {
                return "Bookmark: " + String.join(", ", names);
            }
        } catch (RuntimeException ignored) {
            // ignore
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Rectangle clip = g.getClipBounds() != null ? g.getClipBounds() : new Rectangle(0, 0, getWidth(), getHeight());
        g.setColor(theme.canvasBg());
        g.fill(clip);

        int gw = gutterWidth(), lh = lineHeight();
        g.setColor(theme.gutterBg());
        g.fillRect(0, clip.y, gw, clip.height);
        g.setColor(theme.border());
        g.drawLine(gw - 1, clip.y, gw - 1, clip.y + clip.height);

        if (editor == null) {
            drawError(g, gw, noEditorReason.isEmpty() ? "no editor" : noEditorReason);
            return;
        }

        try {
            int n = editor.lineCount();
            int curLine = editor.cursorLine();
            int curCol = editor.cursorColumn();
            int[] sel = selectionRange();
            int[] brackets = (sel == null && language != SyntaxHighlighter.Language.PLAIN)
                    ? findMatchingBrackets(curLine, curCol, n)
                    : null;
            boolean[] marked = bookmarkedLines(n);
            FontMetrics fm = g.getFontMetrics(font);
            FontMetrics sfm = g.getFontMetrics(small);
            int textStart = gw + TEXT_PAD;
            int fullW = Math.max(getWidth(), clip.x + clip.width);

            int first = Math.max(0, (clip.y - TOP_PAD) / lh);
            int last = Math.min(n - 1, (clip.y + clip.height - TOP_PAD) / lh + 1);

            for (int i = first; i <= last; i++) {
                int top = TOP_PAD + i * lh;
                String lineStr = editor.lineText(i);

                // Current line highlight (only when no multi-line selection or on cursor line)
                if (i == curLine && sel == null) {
                    g.setColor(theme.currentLine());
                    g.fillRect(gw, top, fullW - gw, lh);
                }

                // Matching bracket highlight
                if (brackets != null) {
                    if (brackets[0] == i) {
                        drawBracketBox(g, textStart + xOf(brackets[1]), top, lh);
                    }
                    if (brackets[2] == i) {
                        drawBracketBox(g, textStart + xOf(brackets[3]), top, lh);
                    }
                }

                // Selection highlight
                if (sel != null && i >= sel[0] && i <= sel[2]) {
                    int c0 = (i == sel[0]) ? Math.min(sel[1], lineStr.length()) : 0;
                    int c1 = (i == sel[2]) ? Math.min(sel[3], lineStr.length()) : lineStr.length();
                    int sx = textStart + xOf(c0);
                    int sw = xOf(c1 - c0);
                    if (i < sel[2]) {
                        sw += Math.max(6, charWidth() / 2);
                    }
                    if (sw > 0) {
                        g.setColor(theme.selectionBg());
                        g.fillRect(sx, top, sw, lh);
                    }
                }

                // All search matches on this line
                if (!searchPattern.isEmpty()) {
                    int idx = 0;
                    while ((idx = lineStr.indexOf(searchPattern, idx)) >= 0) {
                        boolean isActive = (i == matchLine && idx == matchCol);
                        if (!isActive) {
                            int mx = textStart + xOf(idx);
                            int mw = xOf(searchPattern.length());
                            g.setColor(theme.matchAll());
                            g.fillRoundRect(mx, top + 1, mw, lh - 2, 3, 3);
                        }
                        idx += Math.max(1, searchPattern.length());
                    }
                }

                // Active search match highlight
                if (i == matchLine && matchLen > 0) {
                    int mx = textStart + xOf(matchCol);
                    int mw = xOf(matchLen);
                    g.setColor(theme.match());
                    g.fillRoundRect(mx, top + 1, mw, lh - 2, 3, 3);
                    g.setColor(theme.matchBorder());
                    g.drawRoundRect(mx, top + 1, Math.max(1, mw - 1), lh - 3, 3, 3);
                }

                // Gutter line number
                g.setFont(i == curLine ? small.deriveFont(Font.BOLD) : small);
                g.setColor(i == curLine ? theme.text() : theme.gutterFg());
                String num = String.valueOf(i + 1);
                int numBaseline = top + (lh - sfm.getHeight()) / 2 + sfm.getAscent();
                g.drawString(num, gw - 10 - sfm.stringWidth(num), numBaseline);

                // Bookmark ribbon in gutter
                if (marked[i]) {
                    drawBookmarkMark(g, 5, top + lh / 2 - 5);
                }

                // Line text
                int textBaseline = top + (lh - fm.getHeight()) / 2 + fm.getAscent();
                if (language == SyntaxHighlighter.Language.PLAIN) {
                    g.setFont(font);
                    g.setColor(theme.text());
                    g.drawString(lineStr, textStart, textBaseline);
                } else {
                    int startState = i < lineStartStates.length ? lineStartStates[i] : SyntaxHighlighter.STATE_NORMAL;
                    SyntaxHighlighter.LineResult res = SyntaxHighlighter.tokenize(lineStr, language, startState);
                    Font italicFont = null;
                    for (SyntaxHighlighter.Token tok : res.tokens) {
                        int style = SyntaxHighlighter.fontStyleFor(tok.type);
                        if (style == Font.ITALIC) {
                            if (italicFont == null) {
                                italicFont = font.deriveFont(Font.ITALIC);
                            }
                            g.setFont(italicFont);
                        } else {
                            g.setFont(font);
                        }
                        g.setColor(SyntaxHighlighter.colorFor(tok.type, theme));
                        g.drawString(lineStr.substring(tok.start, tok.end), textStart + xOf(tok.start), textBaseline);
                    }
                }
            }

            // Blinking & smear caret
            if (caretVisible || !isFocusOwner() || smearTimer.isRunning()) {
                Color caretColor = isFocusOwner() ? theme.caret() : theme.softText();
                int targetX = textStart + xOf(curCol);
                int targetY = TOP_PAD + curLine * lh;
                int hx = headX >= 0 ? (int) Math.round(headX) : targetX;
                int hy = headY >= 0 ? (int) Math.round(headY) : targetY;
                int tx = tailX >= 0 ? (int) Math.round(tailX) : targetX;
                int ty = tailY >= 0 ? (int) Math.round(tailY) : targetY;

                if (isFocusOwner() && (Math.abs(hx - tx) > 1 || Math.abs(hy - ty) > 1)) {
                    g.setColor(new Color(caretColor.getRed(), caretColor.getGreen(), caretColor.getBlue(), 105));
                    int topH = hy + 2, botH = hy + lh - 2;
                    int topT = ty + 2, botT = ty + lh - 2;
                    if (tx <= hx) {
                        g.fillPolygon(
                                new int[] { tx - 1, hx + 1, hx + 1, tx - 1 },
                                new int[] { topT, topH, botH, botT },
                                4);
                    } else {
                        g.fillPolygon(
                                new int[] { hx - 1, tx + 1, tx + 1, hx - 1 },
                                new int[] { topH, topT, botT, botH },
                                4);
                    }
                }
                g.setColor(caretColor);
                g.fillRect(hx - 1, hy + 2, 2, lh - 4);
            }
            paintError = null;
        } catch (RuntimeException e) {
            drawError(g, gw, EditorView.describe(e));
        }
    }

    private void drawBracketBox(Graphics2D g, int x, int top, int lh) {
        int w = Math.max(4, (int) Math.round(exactCharWidth()));
        g.setColor(theme.bracketMatch());
        g.fillRoundRect(x, top + 1, w, lh - 2, 3, 3);
        g.setColor(theme.controlBorder());
        g.drawRoundRect(x, top + 1, w - 1, lh - 3, 3, 3);
    }

    private int[] findMatchingBrackets(int line, int col, int lineCount) {
        if (line < 0 || line >= lineCount)
            return null;
        String text = editor.lineText(line);
        int bCol = -1;
        char ch = 0;
        if (col < text.length() && isBracket(text.charAt(col))) {
            bCol = col;
            ch = text.charAt(col);
        } else if (col > 0 && col - 1 < text.length() && isBracket(text.charAt(col - 1))) {
            bCol = col - 1;
            ch = text.charAt(col - 1);
        }
        if (bCol < 0)
            return null;
        char matchChar = matchingBracket(ch);
        int dir = (ch == '(' || ch == '[' || ch == '{') ? 1 : -1;
        int depth = 0;
        int scanned = 0;
        int curL = line, curC = bCol;
        while (curL >= 0 && curL < lineCount && scanned < 10000) {
            String lText = editor.lineText(curL);
            while (curC >= 0 && curC < lText.length()) {
                char c = lText.charAt(curC);
                if (c == ch)
                    depth++;
                else if (c == matchChar) {
                    depth--;
                    if (depth == 0) {
                        return new int[] { line, bCol, curL, curC };
                    }
                }
                curC += dir;
                scanned++;
            }
            curL += dir;
            if (curL >= 0 && curL < lineCount) {
                curC = dir > 0 ? 0 : editor.lineLength(curL) - 1;
            }
        }
        return null;
    }

    private static boolean isBracket(char c) {
        return c == '(' || c == ')' || c == '[' || c == ']' || c == '{' || c == '}';
    }

    private static char matchingBracket(char c) {
        switch (c) {
            case '(':
                return ')';
            case ')':
                return '(';
            case '[':
                return ']';
            case ']':
                return '[';
            case '{':
                return '}';
            case '}':
                return '{';
            default:
                return 0;
        }
    }

    private void drawBookmarkMark(Graphics2D g, int x, int y) {
        g.setColor(theme.mark());
        Polygon p = new Polygon(
                new int[] { x, x + 9, x + 9, x + 4, x },
                new int[] { y, y, y + 11, y + 8, y + 11 },
                5);
        g.fillPolygon(p);
    }

    private boolean[] bookmarkedLines(int n) {
        boolean[] marked = new boolean[n];
        try {
            for (String name : editor.bookmarkNames()) {
                int line = editor.bookmarkLine(name);
                if (line >= 0 && line < n) {
                    marked[line] = true;
                }
            }
        } catch (RuntimeException e) {
            // bookmarks not ready yet: draw no marks
        }
        return marked;
    }

    private void drawError(Graphics2D g, int gw, String message) {
        paintError = message;
        g.setFont(small.deriveFont(Font.BOLD, 14f));
        g.setColor(theme.error());
        g.drawString("Cannot draw the text:", gw + 14, 30);
        g.drawString(message, gw + 14, 52);
    }

    String paintError() {
        return paintError;
    }

    // ------------------------------------------------------------ Scrollable

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(760, 460);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? lineHeight() : charWidth();
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? r.height - lineHeight() : r.width / 2;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() != null && getParent().getWidth() > getPreferredSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
