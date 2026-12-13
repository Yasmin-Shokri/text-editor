package gui;

import history.EditSession;
import stats.WordCount;
import stats.WordStats;
import stats.WordTracker;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The "Words" tab. Everything it shows comes from the student's WordStats:
 * - the box at the top: count(word) for the word at the cursor (or the clicked
 * row);
 * - the list: the rows of iterator(), read only as far as they are visible;
 * - the lines at the bottom: size(), total(), and the last add/remove calls.
 */
class WordPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private enum CallsState {
        NORMAL, ERROR, OK
    }

    private EditSession session;
    private Theme theme = Theme.LIGHT;
    private final JPanel card = new JPanel(new GridLayout(3, 1, 0, 0));
    private final JLabel wordLabel = new JLabel(" ");
    private final JLabel countLabel = new JLabel(" ");
    private final JLabel noteLabel = new JLabel(" ");
    private final JLabel summary = new JLabel(" ");
    private final JLabel reading = new JLabel(" ");
    private final JLabel calls = new JLabel(" ");
    private final Header header = new Header();
    private final WordList list = new WordList();
    private final JScrollPane scroll;
    private final JPanel south = new JPanel(new BorderLayout(0, 4));
    private final JPanel lines = new JPanel(new GridLayout(3, 1, 0, 2));
    private final JPanel east = new JPanel(new BorderLayout());
    private final JButton check = new JButton("Check");
    private String shown = ""; // the word in the box at the top
    private boolean countError;
    private boolean countEmpty = true;
    private boolean summaryError;
    private CallsState callsState = CallsState.NORMAL;

    WordPanel(EditSession session) {
        super(new BorderLayout(0, 6));
        this.session = session;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        wordLabel.setFont(Theme.monoFont(Font.BOLD, 21f));
        countLabel.setFont(Theme.uiFont(Font.PLAIN, 16f));
        noteLabel.setFont(Theme.uiFont(Font.PLAIN, 14.5f));
        card.add(wordLabel);
        card.add(countLabel);
        card.add(noteLabel);
        add(card, BorderLayout.NORTH);

        scroll = new JScrollPane(list);
        scroll.setColumnHeaderView(header);
        scroll.getViewport().addChangeListener(e -> updateReading());
        add(scroll, BorderLayout.CENTER);

        for (JLabel l : new JLabel[] { summary, reading, calls }) {
            l.setFont(Theme.uiFont(Font.PLAIN, 14f));
            lines.add(l);
        }
        south.add(lines, BorderLayout.CENTER);
        check.setToolTipText("Count the words of the text again and compare with your structure");
        check.setFocusable(false);
        check.addActionListener(e -> showCheck());
        east.add(check, BorderLayout.NORTH);
        south.add(east, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                WordCount row = list.rowAt(e.getY());
                if (row != null)
                    show(row.word(), "row clicked in the list");
            }
        });
        applyTheme();
    }

    void setSession(EditSession session) {
        this.session = session;
        refresh();
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        applyTheme();
    }

    private void applyTheme() {
        theme.stylePanel(this);
        card.setOpaque(true);
        card.setBackground(theme.cardBg());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border()), BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        wordLabel.setForeground(theme.text());
        noteLabel.setForeground(theme.softText());
        countLabel.setForeground(countError ? theme.error() : (countEmpty ? theme.softText() : theme.text()));

        header.setTheme(theme);
        list.setTheme(theme);
        theme.styleScrollPane(scroll, theme.listBg(), false);

        theme.stylePanel(south);
        theme.stylePanel(lines);
        theme.stylePanel(east);
        theme.styleButton(check);

        summary.setForeground(summaryError ? theme.error() : theme.softText());
        reading.setForeground(theme.softText());
        calls.setForeground(callsState == CallsState.ERROR ? theme.error()
                : (callsState == CallsState.OK ? theme.success() : theme.softText()));
        repaint();
    }

    /** Called after every action in the window. */
    void refresh() {
        WordTracker tracker = session.words();
        list.modelChanged(tracker.stats());
        String w = tracker.wordAtCursor();
        show(w, w.isEmpty() ? "click a word in the text, or a row of the list"
                : tracker.pending() ? "this word is being edited: it is counted when you leave it"
                        : "word at the cursor");
        WordStats st = tracker.stats();
        try {
            if (st == null)
                throw new IllegalStateException(tracker.lastError());
            summaryError = false;
            summary.setForeground(theme.softText());
            summary.setText(st.size() + " different words,  " + st.total() + " words in total");
        } catch (RuntimeException e) {
            summaryError = true;
            summary.setForeground(theme.error());
            summary.setText(e instanceof IllegalStateException ? e.getMessage() : WordTracker.describe(e));
        }
        String err = tracker.lastError();
        if (!err.isEmpty()) {
            callsState = CallsState.ERROR;
            calls.setForeground(theme.error());
            calls.setText(err);
        } else {
            callsState = CallsState.NORMAL;
            calls.setForeground(theme.softText());
            calls.setText(
                    tracker.lastCalls().isEmpty() ? "Last calls: none yet" : "Last calls: " + tracker.lastCalls());
        }
        updateReading();
    }

    /** Shows count(word) of the student's structure in the box at the top. */
    private void show(String word, String why) {
        shown = word;
        list.setSelected(word);
        WordStats st = session.words().stats();
        noteLabel.setText(why);
        if (word.isEmpty()) {
            wordLabel.setText("-");
            countError = false;
            countEmpty = true;
            countLabel.setForeground(theme.softText());
            countLabel.setText("no word selected");
            return;
        }
        wordLabel.setText(word);
        try {
            if (st == null)
                throw new IllegalStateException(session.words().lastError());
            int c = st.count(word);
            countError = false;
            countEmpty = false;
            countLabel.setForeground(theme.text());
            countLabel.setText(c == 0 ? "not counted yet (0 times)" : c == 1 ? "used 1 time" : "used " + c + " times");
        } catch (RuntimeException e) {
            countError = true;
            countEmpty = false;
            countLabel.setForeground(theme.error());
            countLabel.setText(e instanceof IllegalStateException ? e.getMessage() : WordTracker.describe(e));
        }
    }

    private void updateReading() {
        int read = list.fetchVisible();
        reading.setForeground(theme.softText());
        reading.setText("Rows read from your iterator: " + read + " of " + list.rowCount());
    }

    private void showCheck() {
        String report = check();
        if (!isShowing()) {
            return;
        }
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Check Word Statistics",
                JDialog.ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        theme.stylePanel(content);

        JTextArea area = new JTextArea(report, 12, 58);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.monoFont(Font.PLAIN, 13f));
        theme.styleTextArea(area);
        JScrollPane dialogScroll = new JScrollPane(area);
        theme.styleScrollPane(dialogScroll, theme.canvasBg(), false);
        content.add(dialogScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        theme.stylePanel(footer);
        JButton close = new JButton("Close");
        theme.styleButton(close);
        close.addActionListener(e -> dialog.dispose());
        footer.add(close);
        content.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(close);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * Runs WordTracker.check() and shows the first line at the bottom of the tab.
     */
    String check() {
        String report = session.words().check();
        refresh();
        boolean ok = report.startsWith("OK");
        callsState = ok ? CallsState.OK : CallsState.ERROR;
        calls.setForeground(ok ? theme.success() : theme.error());
        calls.setText("Check: " + report.split("\n")[0]);
        return report;
    }

    // ------------------------------------------------------------ for tests

    String shownWord() {
        return shown;
    }

    String shownCount() {
        return countLabel.getText();
    }

    String infoText() {
        return summary.getText() + " | " + reading.getText() + " | " + calls.getText();
    }

    WordList wordList() {
        return list;
    }

    // ------------------------------------------------------------ the header of
    // the list

    private static final class Header extends JComponent {

        private static final long serialVersionUID = 1L;
        private Theme theme = Theme.LIGHT;

        void setTheme(Theme theme) {
            this.theme = theme;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 28);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(theme.gutterBg());
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(theme.listLine());
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g.setFont(Theme.uiFont(Font.BOLD, 14f));
            g.setColor(theme.softText());
            g.drawString("#", 10, 19);
            g.drawString("word", WordList.WORD_X, 19);
            String c = "count";
            g.drawString(c, getWidth() - 10 - g.getFontMetrics().stringWidth(c), 19);
        }
    }

    // ------------------------------------------------------------ the list

    /**
     * Draws the rows of the iterator. A new iterator is taken after every change;
     * rows are read
     * from it only when they have to be drawn, and remembered until the next
     * change.
     */
    static final class WordList extends JComponent implements Scrollable {

        private static final long serialVersionUID = 1L;
        static final int ROW = 28, WORD_X = 48;

        private final Font mono = Theme.monoFont(Font.PLAIN, 14.5f);
        private final Font small = Theme.uiFont(Font.PLAIN, 14f);
        private final List<WordCount> rows = new ArrayList<>(); // rows read so far
        private Theme theme = Theme.LIGHT;
        private Iterator<WordCount> it;
        private int n; // size() when the iterator was made
        private int top = 1; // count of the first row (for the bars)
        private String selected = "";
        private String error;

        void setTheme(Theme theme) {
            this.theme = theme;
            repaint();
        }

        void modelChanged(WordStats stats) {
            rows.clear();
            it = null;
            error = null;
            n = 0;
            try {
                if (stats == null)
                    throw new IllegalStateException("new LiveWordStats() failed");
                n = stats.size();
                it = stats.iterator();
            } catch (RuntimeException e) {
                error = e instanceof IllegalStateException ? e.getMessage() : WordTracker.describe(e);
            }
            setPreferredSize(new Dimension(120, Math.max(1, n) * ROW + 4));
            revalidate();
            repaint();
        }

        void setSelected(String word) {
            selected = word;
            repaint();
        }

        int rowCount() {
            return n;
        }

        int rowsRead() {
            return rows.size();
        }

        String error() {
            return error;
        }

        /**
         * Reads rows from the iterator until row `last` is known (or the iterator
         * ends).
         */
        private void fetch(int last) {
            if (error != null || it == null)
                return;
            try {
                while (rows.size() <= last && rows.size() < n && it.hasNext()) {
                    WordCount wc = it.next();
                    if (rows.isEmpty())
                        top = Math.max(1, wc.count());
                    rows.add(wc);
                }
            } catch (RuntimeException e) {
                error = WordTracker.describe(e);
            }
        }

        /**
         * Reads the rows that are visible now; returns the number of rows read so far.
         */
        int fetchVisible() {
            Rectangle r = getVisibleRect();
            if (r.height > 0)
                fetch((r.y + r.height) / ROW);
            return rows.size();
        }

        /** The row at a y coordinate, or null. */
        WordCount rowAt(int y) {
            int i = y / ROW;
            fetch(i);
            return i >= 0 && i < rows.size() ? rows.get(i) : null;
        }

        /** The first rows as text, for tests: "the:4 a:2 ...". */
        String firstRows(int k) {
            fetch(k - 1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < k && i < rows.size(); i++)
                sb.append(i == 0 ? "" : " ").append(rows.get(i));
            return sb.toString();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Rectangle clip = g.getClipBounds() != null ? g.getClipBounds()
                    : new Rectangle(0, 0, getWidth(), getHeight());
            g.setColor(theme.listBg());
            g.fill(clip);
            int first = Math.max(0, clip.y / ROW), last = Math.min(n - 1, (clip.y + clip.height) / ROW);
            fetch(last);
            if (error != null) {
                g.setFont(small.deriveFont(Font.BOLD, 12f));
                g.setColor(theme.error());
                g.drawString("Cannot show the list:", 10, 20);
                g.drawString(error, 10, 38);
                return;
            }
            if (n == 0) {
                g.setFont(small);
                g.setColor(theme.softText());
                g.drawString("No words yet. Type something, or press Sample.", 10, 20);
                return;
            }
            FontMetrics fm = g.getFontMetrics(mono);
            int w = getWidth(), barMax = Math.max(20, w - WORD_X - 120);
            for (int i = first; i <= last && i < rows.size(); i++) {
                WordCount wc = rows.get(i);
                int y = i * ROW;
                boolean sel = wc.word().equals(selected);
                if (sel) {
                    g.setColor(theme.currentLine());
                    g.fillRect(0, y, w, ROW);
                }
                g.setColor(sel ? theme.barSelected() : theme.bar());
                int bar = Math.max(4, (int) Math.round(barMax * (wc.count() / (double) top)));
                g.fillRoundRect(w - 58 - bar, y + 5, bar, ROW - 10, 4, 4);
                g.setColor(theme.listLine());
                g.drawLine(0, y + ROW - 1, w, y + ROW - 1);
                g.setFont(small);
                g.setColor(theme.softText());
                g.drawString(String.valueOf(i + 1), 10, y + 20);
                g.setFont(mono);
                g.setColor(theme.text());
                String word = wc.word();
                int room = Math.max(40, w - WORD_X - 70);
                while (word.length() > 1 && fm.stringWidth(word) > room)
                    word = word.substring(0, word.length() - 1);
                g.drawString(word.equals(wc.word()) ? word : word + "~", WORD_X, y + 20);
                String c = String.valueOf(wc.count());
                g.drawString(c, w - 10 - fm.stringWidth(c), y + 20);
            }
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(260, 300);
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return ROW;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return orientation == SwingConstants.VERTICAL ? Math.max(ROW, r.height - ROW) : 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
