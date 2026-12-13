package gui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicMenuBarUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicMenuUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.plaf.basic.BasicToolBarUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Colour palette, typography, vector icons, and Swing styling helpers for light
 * and dark mode.
 */
final class Theme {
    private static final String THEME_KEY = "editor.theme";
    private static final String FLAT_KEY = "editor.flatButton";
    private static final String MONO_FAMILY = pickFont(
            new String[] { "JetBrains Mono", "Cascadia Code", "Fira Code", "Consolas", "DejaVu Sans Mono",
                    "Liberation Mono" },
            Font.MONOSPACED);
    private static final String UI_FAMILY = pickFont(
            new String[] { "Inter", "Segoe UI", "Ubuntu", "Noto Sans", "Liberation Sans" },
            Font.SANS_SERIF);

    private static String pickFont(String[] preferred, String fallback) {
        try {
            Set<String> available = new HashSet<>(
                    Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String name : preferred) {
                if (available.contains(name)) {
                    return name;
                }
            }
        } catch (Exception ignored) {
            // headless or restricted environment
        }
        return fallback;
    }

    static Font monoFont(int style, float size) {
        return new Font(MONO_FAMILY, style, Math.round(size)).deriveFont(size);
    }

    static Font uiFont(int style, float size) {
        return new Font(UI_FAMILY, style, Math.round(size)).deriveFont(size);
    }

    static final Theme LIGHT = new Theme(
            false,
            new Color(0xE1E2E7), // canvasBg (Tokyo Night Day)
            new Color(0xD5D6DB), // gutterBg
            new Color(0x848CB5), // gutterFg
            new Color(0x3760BF), // text
            new Color(0x6172B0), // softText
            new Color(0x3760BF), // statusText
            new Color(0xD5D8E6), // currentLine
            new Color(0x2E7DE9), // caret
            new Color(0xE9D2A0), // match
            new Color(0xF52A65), // mark
            new Color(0xF52A65), // error
            "#F52A65",
            new Color(0x587539), // success
            new Color(0xD5D6DB), // panelBg
            new Color(0xE9EBF0), // controlBg
            new Color(0xC8CCE0), // controlHoverBg
            new Color(0xB4B8D0), // controlBorder
            new Color(0xC2C6DA), // border
            new Color(0xD9DBE4), // cardBg
            new Color(0xE1E2E7), // listBg
            new Color(0xCFD2E0), // listLine
            new Color(0xB6C7F0), // bar
            new Color(0x2E7DE9), // barSelected
            new Color(0x9AA5CE), // treeEdge
            new Color(0x3760BF), // treeNode
            new Color(0xE9EBF0), // treeNodeFill
            new Color(0x2E7DE9), // treeAccent
            new Color(0x2E7DE9), // treeAccentFill
            new Color(0x587539), // treeFirst
            new Color(0xB7C1E3), // selectionBg
            new Color(0x1E2640), // selectionFg
            new Color(0xEDE0BF), // matchAll
            new Color(0x8C6C3E), // matchBorder
            new Color(0x8990B3), // disabledText
            new Color(0x9854F1), // synKeyword (purple)
            new Color(0x007197), // synType (teal)
            new Color(0x587539), // synString (green)
            new Color(0x848CB5), // synComment (slate)
            new Color(0xB15C00), // synNumber (orange)
            new Color(0x8C6C3E), // synAnnotation (gold)
            new Color(0xC8D3F5), // bracketMatch
            new Color(0x2E7DE9), // synFunction (blue)
            new Color(0x006A83), // synOperator (cyan)
            new Color(0x188092)); // synProperty (mint)

    static final Theme DARK = new Theme(
            true,
            new Color(0x1A1B26), // canvasBg (Tokyo Night)
            new Color(0x16161E), // gutterBg
            new Color(0x565F89), // gutterFg
            new Color(0xC0CAF5), // text
            new Color(0x787C99), // softText
            new Color(0xA9B1D6), // statusText
            new Color(0x24283B), // currentLine
            new Color(0x7AA2F7), // caret
            new Color(0x5B4A24), // match
            new Color(0xF7768E), // mark
            new Color(0xF7768E), // error
            "#F7768E",
            new Color(0x9ECE6A), // success
            new Color(0x16161E), // panelBg
            new Color(0x24283B), // controlBg
            new Color(0x292E42), // controlHoverBg
            new Color(0x3B4261), // controlBorder
            new Color(0x292E42), // border
            new Color(0x1F2335), // cardBg
            new Color(0x1A1B26), // listBg
            new Color(0x24283B), // listLine
            new Color(0x283457), // bar
            new Color(0x7AA2F7), // barSelected
            new Color(0x414868), // treeEdge
            new Color(0xA9B1D6), // treeNode
            new Color(0x1F2335), // treeNodeFill
            new Color(0x7AA2F7), // treeAccent
            new Color(0x3D59A1), // treeAccentFill
            new Color(0x9ECE6A), // treeFirst
            new Color(0x283457), // selectionBg
            new Color(0xC0CAF5), // selectionFg
            new Color(0x3B3322), // matchAll
            new Color(0xE0AF68), // matchBorder
            new Color(0x545C7E), // disabledText
            new Color(0xBB9AF7), // synKeyword (Tokyo Night purple)
            new Color(0x2AC3DE), // synType (Tokyo Night cyan)
            new Color(0x9ECE6A), // synString (Tokyo Night green)
            new Color(0x565F89), // synComment (Tokyo Night comment)
            new Color(0xFF9E64), // synNumber (Tokyo Night orange)
            new Color(0xE0AF68), // synAnnotation (Tokyo Night yellow)
            new Color(0x363D59), // bracketMatch
            new Color(0x7AA2F7), // synFunction (Tokyo Night blue)
            new Color(0x89DDFF), // synOperator (Tokyo Night ice cyan)
            new Color(0x73DACA)); // synProperty (Tokyo Night teal)

    private final boolean dark;
    private final Color canvasBg;
    private final Color gutterBg;
    private final Color gutterFg;
    private final Color text;
    private final Color softText;
    private final Color statusText;
    private final Color currentLine;
    private final Color caret;
    private final Color match;
    private final Color mark;
    private final Color error;
    private final String errorHex;
    private final Color success;
    private final Color panelBg;
    private final Color controlBg;
    private final Color controlHoverBg;
    private final Color controlBorder;
    private final Color border;
    private final Color cardBg;
    private final Color listBg;
    private final Color listLine;
    private final Color bar;
    private final Color barSelected;
    private final Color treeEdge;
    private final Color treeNode;
    private final Color treeNodeFill;
    private final Color treeAccent;
    private final Color treeAccentFill;
    private final Color treeFirst;
    private final Color selectionBg;
    private final Color selectionFg;
    private final Color matchAll;
    private final Color matchBorder;
    private final Color disabledText;
    private final Color synKeyword;
    private final Color synType;
    private final Color synString;
    private final Color synComment;
    private final Color synNumber;
    private final Color synAnnotation;
    private final Color bracketMatch;
    private final Color synFunction;
    private final Color synOperator;
    private final Color synProperty;

    private Theme(
            boolean dark,
            Color canvasBg,
            Color gutterBg,
            Color gutterFg,
            Color text,
            Color softText,
            Color statusText,
            Color currentLine,
            Color caret,
            Color match,
            Color mark,
            Color error,
            String errorHex,
            Color success,
            Color panelBg,
            Color controlBg,
            Color controlHoverBg,
            Color controlBorder,
            Color border,
            Color cardBg,
            Color listBg,
            Color listLine,
            Color bar,
            Color barSelected,
            Color treeEdge,
            Color treeNode,
            Color treeNodeFill,
            Color treeAccent,
            Color treeAccentFill,
            Color treeFirst,
            Color selectionBg,
            Color selectionFg,
            Color matchAll,
            Color matchBorder,
            Color disabledText,
            Color synKeyword,
            Color synType,
            Color synString,
            Color synComment,
            Color synNumber,
            Color synAnnotation,
            Color bracketMatch,
            Color synFunction,
            Color synOperator,
            Color synProperty) {
        this.dark = dark;
        this.canvasBg = canvasBg;
        this.gutterBg = gutterBg;
        this.gutterFg = gutterFg;
        this.text = text;
        this.softText = softText;
        this.statusText = statusText;
        this.currentLine = currentLine;
        this.caret = caret;
        this.match = match;
        this.mark = mark;
        this.error = error;
        this.errorHex = errorHex;
        this.success = success;
        this.panelBg = panelBg;
        this.controlBg = controlBg;
        this.controlHoverBg = controlHoverBg;
        this.controlBorder = controlBorder;
        this.border = border;
        this.cardBg = cardBg;
        this.listBg = listBg;
        this.listLine = listLine;
        this.bar = bar;
        this.barSelected = barSelected;
        this.treeEdge = treeEdge;
        this.treeNode = treeNode;
        this.treeNodeFill = treeNodeFill;
        this.treeAccent = treeAccent;
        this.treeAccentFill = treeAccentFill;
        this.treeFirst = treeFirst;
        this.selectionBg = selectionBg;
        this.selectionFg = selectionFg;
        this.matchAll = matchAll;
        this.matchBorder = matchBorder;
        this.disabledText = disabledText;
        this.synKeyword = synKeyword;
        this.synType = synType;
        this.synString = synString;
        this.synComment = synComment;
        this.synNumber = synNumber;
        this.synAnnotation = synAnnotation;
        this.bracketMatch = bracketMatch;
        this.synFunction = synFunction;
        this.synOperator = synOperator;
        this.synProperty = synProperty;
    }

    boolean isDark() {
        return dark;
    }

    Color canvasBg() {
        return canvasBg;
    }

    Color gutterBg() {
        return gutterBg;
    }

    Color gutterFg() {
        return gutterFg;
    }

    Color text() {
        return text;
    }

    Color softText() {
        return softText;
    }

    Color statusText() {
        return statusText;
    }

    Color currentLine() {
        return currentLine;
    }

    Color caret() {
        return caret;
    }

    Color match() {
        return match;
    }

    Color mark() {
        return mark;
    }

    Color error() {
        return error;
    }

    String errorHex() {
        return errorHex;
    }

    Color success() {
        return success;
    }

    Color synKeyword() {
        return synKeyword;
    }

    Color synType() {
        return synType;
    }

    Color synString() {
        return synString;
    }

    Color synComment() {
        return synComment;
    }

    Color synNumber() {
        return synNumber;
    }

    Color synAnnotation() {
        return synAnnotation;
    }

    Color bracketMatch() {
        return bracketMatch;
    }

    Color synFunction() {
        return synFunction;
    }

    Color synOperator() {
        return synOperator;
    }

    Color synProperty() {
        return synProperty;
    }

    Color panelBg() {
        return panelBg;
    }

    Color controlBg() {
        return controlBg;
    }

    Color controlHoverBg() {
        return controlHoverBg;
    }

    Color controlBorder() {
        return controlBorder;
    }

    Color border() {
        return border;
    }

    Color cardBg() {
        return cardBg;
    }

    Color listBg() {
        return listBg;
    }

    Color listLine() {
        return listLine;
    }

    Color bar() {
        return bar;
    }

    Color barSelected() {
        return barSelected;
    }

    Color treeEdge() {
        return treeEdge;
    }

    Color treeNode() {
        return treeNode;
    }

    Color treeNodeFill() {
        return treeNodeFill;
    }

    Color treeAccent() {
        return treeAccent;
    }

    Color treeAccentFill() {
        return treeAccentFill;
    }

    Color treeFirst() {
        return treeFirst;
    }

    Color selectionBg() {
        return selectionBg;
    }

    Color selectionFg() {
        return selectionFg;
    }

    Color matchAll() {
        return matchAll;
    }

    Color matchBorder() {
        return matchBorder;
    }

    Color disabledText() {
        return disabledText;
    }

    private static Theme of(JComponent c) {
        Object t = c.getClientProperty(THEME_KEY);
        return t instanceof Theme ? (Theme) t : DARK;
    }

    // ------------------------------------------------------------ Swing styling

    void stylePanel(JPanel panel) {
        panel.setOpaque(true);
        panel.setBackground(panelBg);
    }

    void styleLabel(JLabel label, Color fg) {
        label.setForeground(fg);
    }

    void styleButton(JButton button) {
        styleButton(button, false);
    }

    void styleFlatButton(JButton button) {
        styleButton(button, true);
    }

    private void styleButton(JButton button, boolean flat) {
        button.putClientProperty(THEME_KEY, this);
        button.putClientProperty(FLAT_KEY, flat);
        if (!(button.getUI() instanceof ThemedButtonUI)) {
            button.setUI(new ThemedButtonUI());
        }
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setRolloverEnabled(true);
        button.setFont(uiFont(Font.PLAIN, 14.5f));
        button.setForeground(button.isEnabled() ? text : disabledText);
        button.setBackground(controlBg);
        button.setBorder(flat
                ? BorderFactory.createEmptyBorder(7, 11, 7, 11)
                : BorderFactory.createEmptyBorder(8, 15, 8, 15));
        button.repaint();
    }

    void styleToolBar(JToolBar bar) {
        bar.putClientProperty(THEME_KEY, this);
        if (!(bar.getUI() instanceof ThemedToolBarUI)) {
            bar.setUI(new ThemedToolBarUI());
            bar.setLayout(new BoxLayout(bar, BoxLayout.X_AXIS));
        }
        bar.setFloatable(false);
        bar.setOpaque(true);
        bar.setBackground(panelBg);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, border),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        bar.repaint();
    }

    void styleTextField(JTextField tf) {
        tf.putClientProperty(THEME_KEY, this);
        if (!(tf.getUI() instanceof ThemedTextFieldUI)) {
            tf.setUI(new ThemedTextFieldUI());
        }
        tf.setOpaque(true);
        tf.setBackground(canvasBg);
        tf.setForeground(text);
        tf.setCaretColor(caret);
        tf.setSelectionColor(selectionBg);
        tf.setSelectedTextColor(selectionFg);
        tf.setFont(monoFont(Font.PLAIN, 14.5f));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(controlBorder),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        tf.repaint();
    }

    void styleMenuBar(JMenuBar menuBar) {
        menuBar.putClientProperty(THEME_KEY, this);
        if (!(menuBar.getUI() instanceof ThemedMenuBarUI)) {
            menuBar.setUI(new ThemedMenuBarUI());
        }
        menuBar.setOpaque(true);
        menuBar.setBackground(panelBg);
        menuBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, border));
        for (int i = 0; i < menuBar.getMenuCount(); i++) {
            JMenu m = menuBar.getMenu(i);
            if (m != null) {
                styleMenu(m);
            }
        }
        menuBar.repaint();
    }

    void styleMenu(JMenu menu) {
        menu.putClientProperty(THEME_KEY, this);
        if (!(menu.getUI() instanceof ThemedMenuUI)) {
            menu.setUI(new ThemedMenuUI());
        }
        menu.setOpaque(false);
        menu.setFont(uiFont(Font.PLAIN, 14f));
        menu.setForeground(text);
        menu.setBorder(BorderFactory.createEmptyBorder(6, 11, 6, 11));
        JPopupMenu popup = menu.getPopupMenu();
        stylePopupMenu(popup);
        for (int i = 0; i < menu.getItemCount(); i++) {
            JMenuItem item = menu.getItem(i);
            if (item != null) {
                styleMenuItem(item);
            }
        }
    }

    void stylePopupMenu(JPopupMenu popup) {
        popup.putClientProperty(THEME_KEY, this);
        if (!(popup.getUI() instanceof ThemedPopupMenuUI)) {
            popup.setUI(new ThemedPopupMenuUI());
        }
        popup.setOpaque(true);
        popup.setBackground(controlBg);
        popup.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(controlBorder),
                BorderFactory.createEmptyBorder(4, 0, 4, 0)));
        for (Component c : popup.getComponents()) {
            if (c instanceof JMenuItem) {
                styleMenuItem((JMenuItem) c);
            } else if (c instanceof JPopupMenu.Separator) {
                JPopupMenu.Separator sep = (JPopupMenu.Separator) c;
                sep.setForeground(border);
                sep.setBackground(controlBg);
            }
        }
    }

    void styleMenuItem(JMenuItem item) {
        item.putClientProperty(THEME_KEY, this);
        if (!(item.getUI() instanceof ThemedMenuItemUI)) {
            item.setUI(new ThemedMenuItemUI());
        }
        item.setOpaque(false);
        item.setFont(uiFont(Font.PLAIN, 14f));
        item.setForeground(item.isEnabled() ? text : disabledText);
        item.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
    }

    void styleTabbedPane(JTabbedPane tabs) {
        tabs.putClientProperty(THEME_KEY, this);
        if (!(tabs.getUI() instanceof ThemedTabbedPaneUI)) {
            tabs.setUI(new ThemedTabbedPaneUI());
        }
        tabs.setOpaque(true);
        tabs.setFont(uiFont(Font.PLAIN, 15f));
        tabs.setBackground(panelBg);
        tabs.setForeground(text);
        tabs.repaint();
    }

    void styleSplitPane(JSplitPane split) {
        split.putClientProperty(THEME_KEY, this);
        if (!(split.getUI() instanceof ThemedSplitPaneUI)) {
            int loc = split.getDividerLocation();
            split.setUI(new ThemedSplitPaneUI());
            split.setDividerLocation(loc);
        }
        split.setOpaque(true);
        split.setBackground(panelBg);
        split.setBorder(null);
        split.repaint();
    }

    void styleSpinner(JSpinner spinner) {
        spinner.putClientProperty(THEME_KEY, this);
        if (!(spinner.getUI() instanceof ThemedSpinnerUI)) {
            spinner.setUI(new ThemedSpinnerUI());
        }
        spinner.setOpaque(true);
        spinner.setBackground(controlBg);
        spinner.setForeground(text);
        spinner.setBorder(BorderFactory.createLineBorder(controlBorder));
        JComponent ed = spinner.getEditor();
        if (ed instanceof JSpinner.DefaultEditor) {
            JTextField tf = ((JSpinner.DefaultEditor) ed).getTextField();
            if (!(tf.getUI() instanceof ThemedTextFieldUI)) {
                tf.setUI(new ThemedTextFieldUI());
            }
            ed.setOpaque(true);
            ed.setBackground(controlBg);
            tf.setOpaque(true);
            tf.setBackground(controlBg);
            tf.setForeground(text);
            tf.setCaretColor(caret);
            tf.setSelectionColor(selectionBg);
            tf.setSelectedTextColor(selectionFg);
            tf.setFont(uiFont(Font.PLAIN, 14f));
            tf.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        }
        for (Component child : spinner.getComponents()) {
            if (child instanceof ThemedArrowButton) {
                ((ThemedArrowButton) child).applyTheme(this);
            }
        }
        spinner.repaint();
    }

    void styleScrollPane(JScrollPane scroll, Color viewportBg, boolean matteLeftLess) {
        scroll.putClientProperty(THEME_KEY, this);
        scroll.setOpaque(true);
        scroll.setBackground(panelBg);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(viewportBg);
        scroll.setBorder(matteLeftLess
                ? BorderFactory.createMatteBorder(0, 0, 0, 1, border)
                : BorderFactory.createLineBorder(border));

        styleScrollBar(scroll.getVerticalScrollBar());
        styleScrollBar(scroll.getHorizontalScrollBar());

        Component corner = scroll.getCorner(JScrollPane.LOWER_RIGHT_CORNER);
        if (!(corner instanceof JPanel)) {
            corner = new JPanel();
            scroll.setCorner(JScrollPane.LOWER_RIGHT_CORNER, corner);
        }
        corner.setBackground(panelBg);
        scroll.repaint();
    }

    private void styleScrollBar(JScrollBar sb) {
        sb.putClientProperty(THEME_KEY, this);
        if (!(sb.getUI() instanceof ThemedScrollBarUI)) {
            sb.setUI(new ThemedScrollBarUI());
        }
        sb.setOpaque(true);
        sb.setBackground(panelBg);
        sb.repaint();
    }

    void styleList(JList<?> list) {
        list.setOpaque(true);
        list.setBackground(listBg);
        list.setForeground(text);
        list.setSelectionBackground(selectionBg);
        list.setSelectionForeground(selectionFg);
    }

    void styleTextArea(JTextArea area) {
        area.setOpaque(true);
        area.setBackground(canvasBg);
        area.setForeground(text);
        area.setCaretColor(caret);
        area.setSelectionColor(selectionBg);
        area.setSelectedTextColor(selectionFg);
    }

    void styleDialog(JDialog dialog) {
        if (dialog.getContentPane() instanceof JPanel) {
            stylePanel((JPanel) dialog.getContentPane());
        } else {
            dialog.getContentPane().setBackground(panelBg);
        }
    }

    // ------------------------------------------------------------ vector icons

    enum IconType {
        NEW_FILE, OPEN, SAVE, SAMPLE, UNDO, REDO, FIND, BOOKMARK, SUN, MOON, SIDEBAR, CLOSE, UP, DOWN
    }

    Icon icon(IconType type) {
        return new ThemedIcon(this, type, 20);
    }

    Icon icon(IconType type, int size) {
        return new ThemedIcon(this, type, size);
    }

    private static final class ThemedIcon implements Icon {
        private final Theme theme;
        private final IconType type;
        private final int size;

        ThemedIcon(Theme theme, IconType type, int size) {
            this.theme = theme;
            this.type = type;
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            boolean enabled = c == null || c.isEnabled();
            g.setColor(enabled ? theme.text() : theme.disabledText());
            Stroke s = new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            g.setStroke(s);
            g.translate(x, y);
            double scale = size / 15.0;
            g.scale(scale, scale);

            switch (type) {
                case NEW_FILE:
                    g.drawRoundRect(3, 1, 9, 13, 2, 2);
                    g.drawLine(8, 1, 12, 5);
                    g.drawLine(7, 7, 7, 11);
                    g.drawLine(5, 9, 9, 9);
                    break;
                case OPEN:
                    g.drawRoundRect(1, 3, 13, 10, 2, 2);
                    g.drawLine(2, 5, 6, 5);
                    g.drawLine(6, 5, 8, 3);
                    break;
                case SAVE:
                    g.drawRoundRect(2, 2, 11, 11, 2, 2);
                    g.drawRect(4, 2, 6, 4);
                    g.drawRect(4, 8, 7, 5);
                    break;
                case SAMPLE:
                    g.drawLine(3, 3, 12, 3);
                    g.drawLine(3, 7, 12, 7);
                    g.drawLine(3, 11, 9, 11);
                    break;
                case UNDO:
                    g.drawArc(3, 5, 9, 8, 0, 170);
                    g.drawLine(3, 9, 3, 5);
                    g.drawLine(3, 9, 7, 9);
                    break;
                case REDO:
                    g.drawArc(3, 5, 9, 8, 10, 170);
                    g.drawLine(12, 9, 12, 5);
                    g.drawLine(12, 9, 8, 9);
                    break;
                case FIND:
                    g.drawOval(2, 2, 8, 8);
                    g.drawLine(9, 9, 13, 13);
                    break;
                case BOOKMARK:
                    g.drawPolygon(new int[] { 4, 11, 11, 7, 4 }, new int[] { 2, 2, 13, 10, 13 }, 5);
                    break;
                case SUN:
                    g.drawOval(5, 5, 5, 5);
                    g.drawLine(7, 1, 7, 3);
                    g.drawLine(7, 12, 7, 14);
                    g.drawLine(1, 7, 3, 7);
                    g.drawLine(12, 7, 14, 7);
                    g.drawLine(3, 3, 4, 4);
                    g.drawLine(11, 11, 12, 12);
                    g.drawLine(12, 3, 11, 4);
                    g.drawLine(4, 11, 3, 12);
                    break;
                case MOON:
                    g.drawArc(3, 2, 10, 10, 50, 230);
                    g.drawArc(6, 3, 7, 7, 60, 200);
                    break;
                case SIDEBAR:
                    g.drawRoundRect(1, 2, 13, 11, 2, 2);
                    g.drawLine(9, 2, 9, 13);
                    break;
                case CLOSE:
                    g.drawLine(4, 4, 11, 11);
                    g.drawLine(11, 4, 4, 11);
                    break;
                case UP:
                    g.drawPolyline(new int[] { 3, 7, 11 }, new int[] { 10, 5, 10 }, 3);
                    break;
                case DOWN:
                    g.drawPolyline(new int[] { 3, 7, 11 }, new int[] { 5, 10, 5 }, 3);
                    break;
            }
            g.dispose();
        }
    }

    // ------------------------------------------------------------ persistent
    // themed UI delegates

    private static final class ThemedToolBarUI extends BasicToolBarUI {
        @Override
        public void paint(Graphics g, JComponent c) {
            Theme theme = Theme.of(c);
            g.setColor(theme.panelBg());
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }
    }

    private static final class ThemedTextFieldUI extends BasicTextFieldUI {
    }

    private static final class ThemedButtonUI extends BasicButtonUI {
        @Override
        public void paint(Graphics g, JComponent c) {
            Theme theme = Theme.of(c);
            JButton b = (JButton) c;
            boolean flat = Boolean.TRUE.equals(b.getClientProperty(FLAT_KEY));
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ButtonModel m = b.getModel();
            boolean enabled = b.isEnabled();
            if (flat) {
                if (enabled && (m.isPressed() || m.isRollover() || m.isArmed())) {
                    g2.setColor(m.isPressed() ? theme.border() : theme.controlHoverBg());
                    g2.fillRoundRect(1, 1, b.getWidth() - 2, b.getHeight() - 2, 6, 6);
                }
            } else {
                Color fill = !enabled ? theme.panelBg()
                        : m.isPressed() ? theme.border()
                                : (m.isRollover() || m.isArmed() ? theme.controlHoverBg() : theme.controlBg());
                g2.setColor(fill);
                g2.fillRoundRect(2, 1, b.getWidth() - 4, b.getHeight() - 2, 6, 6);
                g2.setColor(enabled ? theme.controlBorder() : theme.border());
                g2.drawRoundRect(2, 1, b.getWidth() - 5, b.getHeight() - 3, 6, 6);
            }
            g2.dispose();
            b.setForeground(enabled ? theme.text() : theme.disabledText());
            super.paint(g, c);
        }
    }

    private static final class ThemedMenuBarUI extends BasicMenuBarUI {
        @Override
        public void paint(Graphics g, JComponent c) {
            Theme theme = Theme.of(c);
            g.setColor(theme.panelBg());
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }
    }

    private static final class ThemedMenuUI extends BasicMenuUI {
        @Override
        protected void paintBackground(Graphics g, JMenuItem menuItem, Color bgColor) {
            Theme theme = Theme.of(menuItem);
            ButtonModel model = menuItem.getModel();
            boolean hot = model.isArmed() || model.isSelected() || model.isRollover();
            g.setColor(hot ? theme.controlHoverBg() : theme.panelBg());
            g.fillRect(0, 0, menuItem.getWidth(), menuItem.getHeight());
        }

        @Override
        protected void paintText(Graphics g, JMenuItem menuItem, Rectangle textRect, String text) {
            Theme theme = Theme.of(menuItem);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(menuItem.getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(theme.text());
            g2.drawString(text, textRect.x, textRect.y + fm.getAscent());
            g2.dispose();
        }
    }

    private static final class ThemedPopupMenuUI extends BasicPopupMenuUI {
        @Override
        public void paint(Graphics g, JComponent c) {
            Theme theme = Theme.of(c);
            g.setColor(theme.controlBg());
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }
    }

    private static final class ThemedMenuItemUI extends BasicMenuItemUI {
        @Override
        public void paint(Graphics g, JComponent c) {
            Theme theme = Theme.of(c);
            JMenuItem item = (JMenuItem) c;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean armed = item.isEnabled() && (item.getModel().isArmed() || item.isSelected());
            g2.setColor(armed ? theme.selectionBg() : theme.controlBg());
            g2.fillRect(0, 0, item.getWidth(), item.getHeight());

            g2.setFont(item.getFont());
            FontMetrics fm = g2.getFontMetrics();
            int textY = (item.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(item.isEnabled() ? (armed ? theme.selectionFg() : theme.text()) : theme.disabledText());
            String text = item.getText();
            if (text != null) {
                g2.drawString(text, 14, textY);
            }

            KeyStroke acc = item.getAccelerator();
            if (acc != null) {
                String accText = formatKeyStroke(acc);
                g2.setColor(armed ? theme.selectionFg() : theme.softText());
                g2.drawString(accText, item.getWidth() - 14 - fm.stringWidth(accText), textY);
            }
            g2.dispose();
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            JMenuItem item = (JMenuItem) c;
            FontMetrics fm = item.getFontMetrics(item.getFont());
            int w = 28 + fm.stringWidth(item.getText() == null ? "" : item.getText());
            if (item.getAccelerator() != null) {
                w += 32 + fm.stringWidth(formatKeyStroke(item.getAccelerator()));
            }
            return new Dimension(Math.max(180, w), Math.max(26, fm.getHeight() + 10));
        }

        private static String formatKeyStroke(KeyStroke ks) {
            StringBuilder sb = new StringBuilder();
            int mod = ks.getModifiers();
            if ((mod & java.awt.event.InputEvent.CTRL_DOWN_MASK) != 0)
                sb.append("Ctrl+");
            if ((mod & java.awt.event.InputEvent.ALT_DOWN_MASK) != 0)
                sb.append("Alt+");
            if ((mod & java.awt.event.InputEvent.SHIFT_DOWN_MASK) != 0)
                sb.append("Shift+");
            if ((mod & java.awt.event.InputEvent.META_DOWN_MASK) != 0)
                sb.append("Cmd+");
            sb.append(KeyEvent.getKeyText(ks.getKeyCode()));
            return sb.toString();
        }
    }

    private static final class ThemedArrowButton extends BasicArrowButton {
        private static final long serialVersionUID = 1L;
        private Theme theme;

        ThemedArrowButton(int direction, Theme theme) {
            super(direction, theme.controlBg(), theme.controlBorder(), theme.text(), theme.controlHoverBg());
            this.theme = theme;
            applyTheme(theme);
        }

        void applyTheme(Theme theme) {
            this.theme = theme;
            setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, theme.controlBorder()));
            repaint();
        }

        @Override
        public void paint(Graphics g) {
            Color bg = getModel().isPressed() ? theme.border()
                    : (getModel().isRollover() ? theme.controlHoverBg() : theme.controlBg());
            g.setColor(bg);
            g.fillRect(0, 0, getWidth(), getHeight());
            int size = Math.min((getHeight() - 4) / 2, (getWidth() - 4) / 2);
            size = Math.max(size, 3);
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            g.setColor(theme.text());
            if (direction == NORTH) {
                for (int i = 0; i < size; i++) {
                    g.drawLine(x + size / 2 - i / 2, y + i, x + size / 2 + i / 2, y + i);
                }
            } else {
                for (int i = 0; i < size; i++) {
                    g.drawLine(x + i / 2, y + i, x + size - 1 - i / 2, y + i);
                }
            }
            g.setColor(theme.controlBorder());
            g.drawLine(0, 0, 0, getHeight() - 1);
        }
    }

    private static final class ThemedSpinnerUI extends BasicSpinnerUI {
        @Override
        protected Component createNextButton() {
            Component c = new ThemedArrowButton(SwingConstants.NORTH, Theme.of(spinner));
            c.setName("Spinner.nextButton");
            installNextButtonListeners(c);
            return c;
        }

        @Override
        protected Component createPreviousButton() {
            Component c = new ThemedArrowButton(SwingConstants.SOUTH, Theme.of(spinner));
            c.setName("Spinner.previousButton");
            installPreviousButtonListeners(c);
            return c;
        }
    }

    private static final class ThemedSplitPaneUI extends BasicSplitPaneUI {
        @Override
        public BasicSplitPaneDivider createDefaultDivider() {
            return new BasicSplitPaneDivider(this) {
                private static final long serialVersionUID = 1L;

                @Override
                public void paint(Graphics g) {
                    Theme theme = Theme.of(splitPane);
                    g.setColor(theme.panelBg());
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(theme.border());
                    if (getOrientation() == JSplitPane.HORIZONTAL_SPLIT) {
                        g.drawLine(0, 0, 0, getHeight());
                        g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                    } else {
                        g.drawLine(0, 0, getWidth(), 0);
                        g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                    }
                }
            };
        }
    }

    private static final class ThemedTabbedPaneUI extends BasicTabbedPaneUI {
        @Override
        protected void installDefaults() {
            super.installDefaults();
            contentBorderInsets = new Insets(1, 0, 0, 0);
            tabAreaInsets = new Insets(4, 6, 0, 6);
            tabInsets = new Insets(8, 16, 8, 16);
        }

        @Override
        protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                int x, int y, int w, int h, boolean isSelected) {
            Theme theme = Theme.of(tabPane);
            boolean hovered = getRolloverTab() == tabIndex && !isSelected;
            g.setColor(isSelected ? theme.controlBg() : (hovered ? theme.controlHoverBg() : theme.panelBg()));
            g.fillRect(x, y, w, h);
            if (isSelected) {
                g.setColor(theme.treeAccent());
                g.fillRect(x, y, w, 2);
            }
        }

        @Override
        protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                int x, int y, int w, int h, boolean isSelected) {
            Theme theme = Theme.of(tabPane);
            g.setColor(theme.border());
            if (isSelected) {
                g.drawLine(x, y, x, y + h - 1);
                g.drawLine(x + w - 1, y, x + w - 1, y + h - 1);
            } else {
                g.drawLine(x, y + h - 1, x + w - 1, y + h - 1);
            }
        }

        @Override
        protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            Theme theme = Theme.of(tabPane);
            int width = tabPane.getWidth();
            Insets insets = tabPane.getInsets();
            int tabAreaHeight = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight);
            int y = insets.top + tabAreaHeight;
            g.setColor(theme.border());
            g.drawLine(insets.left, y, width - insets.right - 1, y);
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
            // keep tab look clean without dashed focus box
        }
    }

    private static final class ThemedScrollBarUI extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            Theme theme = Theme.of(c);
            g.setColor(theme.panelBg());
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled())
                return;
            Theme theme = Theme.of(c);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging || isThumbRollover() ? theme.softText() : theme.controlBorder());
            int pad = 3;
            if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
                g2.fillRoundRect(r.x + pad, r.y + 2, Math.max(2, r.width - 2 * pad), Math.max(8, r.height - 4), 6, 6);
            } else {
                g2.fillRoundRect(r.x + 2, r.y + pad, Math.max(8, r.width - 4), Math.max(2, r.height - 2 * pad), 6, 6);
            }
            g2.dispose();
        }
    }
}
