package gui;

import history.EditSession;
import stats.WordCount;
import stats.WordStats;
import stats.WordTracker;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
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

    private static final Color INK = new Color(0x1E2430);
    private static final Color SOFT = new Color(0x5B6675);
    private static final Color BAR = new Color(0xC9DBF7);
    private static final Color BAR_SELECTED = new Color(0x8FB4F0);
    private static final Color ROW_SELECTED = new Color(0xEAF2FF);
    private static final Color LINE = new Color(0xE3E7ED);
    private static final Color CARD = new Color(0xF4F7FB);

    private final EditSession session;
    private final JLabel wordLabel = new JLabel(" ");
    private final JLabel countLabel = new JLabel(" ");
    private final JLabel noteLabel = new JLabel(" ");
    private final JLabel summary = new JLabel(" ");
    private final JLabel reading = new JLabel(" ");
    private final JLabel calls = new JLabel(" ");
    private final WordList list = new WordList();
    private String shown = ""; // the word in the box at the top

    WordPanel(EditSession session) {
        super(new BorderLayout(0, 6));
        this.session = session;
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel card = new JPanel(new GridLayout(3, 1, 0, 0));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5DAE1)), BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        wordLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        wordLabel.setForeground(INK);
        countLabel.setFont(countLabel.getFont().deriveFont(Font.PLAIN, 14f));
        noteLabel.setFont(noteLabel.getFont().deriveFont(Font.PLAIN, 11f));
        noteLabel.setForeground(SOFT);
        card.add(wordLabel);
        card.add(countLabel);
        card.add(noteLabel);
        add(card, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(list);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setColumnHeaderView(new Header());
        scroll.getViewport().addChangeListener(e -> updateReading());
        add(scroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        JPanel lines = new JPanel(new GridLayout(3, 1, 0, 2));
        for (JLabel l : new JLabel[] { summary, reading, calls }) {
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
            lines.add(l);
        }
        south.add(lines, BorderLayout.CENTER);
        JButton check = new JButton("Check");
        check.setToolTipText("Count the words of the text again and compare with your structure");
        check.setFocusable(false);
        check.addActionListener(e -> showCheck());
        JPanel east = new JPanel(new BorderLayout());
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
            summary.setForeground(SOFT);
            summary.setText(st.size() + " different words,  " + st.total() + " words in total");
        } catch (RuntimeException e) {
            summary.setForeground(TextCanvas.ERROR);
            summary.setText(e instanceof IllegalStateException ? e.getMessage() : WordTracker.describe(e));
        }
        String err = tracker.lastError();
        if (!err.isEmpty()) {
            calls.setForeground(TextCanvas.ERROR);
            calls.setText(err);
        } else {
            calls.setForeground(SOFT);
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
            countLabel.setForeground(SOFT);
            countLabel.setText("no word selected");
            return;
        }
        wordLabel.setText(word);
        try {
            if (st == null)
                throw new IllegalStateException(session.words().lastError());
            int c = st.count(word);
            countLabel.setForeground(INK);
            countLabel.setText(c == 0 ? "not counted yet (0 times)" : c == 1 ? "used 1 time" : "used " + c + " times");
        } catch (RuntimeException e) {
            countLabel.setForeground(TextCanvas.ERROR);
            countLabel.setText(e instanceof IllegalStateException ? e.getMessage() : WordTracker.describe(e));
        }
    }

    private void updateReading() {
        int read = list.fetchVisible();
        reading.setForeground(SOFT);
        reading.setText("Rows read from your iterator: " + read + " of " + list.rowCount());
    }

    private void showCheck() {
        String report = check();
        JTextArea area = new JTextArea(report, 12, 60);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        if (isShowing())
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Check the word statistics",
                    JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Runs WordTracker.check() and shows the first line at the bottom of the tab.
     */
    String check() {
        String report = session.words().check();
        refresh();
        boolean ok = report.startsWith("OK");
        calls.setForeground(ok ? new Color(0x1B7F3B) : TextCanvas.ERROR);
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

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 22);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0xEEF1F5));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            g.setColor(SOFT);
            g.drawString("#", 10, 15);
            g.drawString("word", WordList.WORD_X, 15);
            String c = "count";
            g.drawString(c, getWidth() - 10 - g.getFontMetrics().stringWidth(c), 15);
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
        static final int ROW = 22, WORD_X = 48;

        private final Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 14);
        private final Font small = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
        private final List<WordCount> rows = new ArrayList<>(); // rows read so far
        private Iterator<WordCount> it;
        private int n; // size() when the iterator was made
        private int top = 1; // count of the first row (for the bars)
        private String selected = "";
        private String error;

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
            g.setColor(Color.WHITE);
            g.fill(clip);
            int first = Math.max(0, clip.y / ROW), last = Math.min(n - 1, (clip.y + clip.height) / ROW);
            fetch(last);
            if (error != null) {
                g.setFont(small.deriveFont(Font.BOLD, 12f));
                g.setColor(TextCanvas.ERROR);
                g.drawString("Cannot show the list:", 10, 20);
                g.drawString(error, 10, 38);
                return;
            }
            if (n == 0) {
                g.setFont(small);
                g.setColor(SOFT);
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
                    g.setColor(ROW_SELECTED);
                    g.fillRect(0, y, w, ROW);
                }
                g.setColor(sel ? BAR_SELECTED : BAR);
                int bar = Math.max(2, (int) Math.round(barMax * (wc.count() / (double) top)));
                g.fillRect(w - 58 - bar, y + 5, bar, ROW - 10);
                g.setColor(LINE);
                g.drawLine(0, y + ROW - 1, w, y + ROW - 1);
                g.setFont(small);
                g.setColor(SOFT);
                g.drawString(String.valueOf(i + 1), 10, y + 15);
                g.setFont(mono);
                g.setColor(INK);
                String word = wc.word();
                int room = Math.max(40, w - WORD_X - 70);
                while (word.length() > 1 && fm.stringWidth(word) > room)
                    word = word.substring(0, word.length() - 1);
                g.drawString(word.equals(wc.word()) ? word : word + "~", WORD_X, y + 16);
                String c = String.valueOf(wc.count());
                g.drawString(c, w - 10 - fm.stringWidth(c), y + 16);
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
