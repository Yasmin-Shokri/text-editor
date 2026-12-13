package gui;

import editor.Editor;
import history.EditSession;
import history.History;
import history.Version;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JToolBar;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The whole window content: toolbar, text, word statistics, history drawing,
 * bookmarks and status bar.
 * Every change of the text goes through EditSession, which records it in
 * VersionHistory and
 * reports the changed words to the word statistics (WordTracker).
 */
public class EditorView extends JPanel {
    private static final long serialVersionUID = 1L;

    static final String SAMPLE = "The editor counts the words of the text.\n"
            + "\n"
            + "A word is counted when you leave it:\n"
            + "type a space, or move the cursor.\n"
            + "Capital letters don't matter: \"The\" and \"the\" are one word.\n"
            + "Punctuation doesn't matter: \"the,\" and \"the.\" are the word the.\n"
            + "Don't and dont are one word; so are well-known and wellknown.\n"
            + "\n"
            + "Click a word in the text to see how many times it is used.\n"
            + "The list shows every word, the most used word first.\n"
            + "Words with the same count are in alphabetical order.\n"
            + "Undo and redo change the text, so they change the list too.\n";

    private final EditSession session = new EditSession();
    private final TextCanvas canvas = new TextCanvas();
    private final TreeDrawing<Version> historyPanel = new TreeDrawing<>(historyModel(), true, this::goTo);
    private final TreeLab treeLab = new TreeLab();
    private final WordPanel wordPanel = new WordPanel(session);
    private final JTabbedPane tabs = new JTabbedPane();
    private JSplitPane split;
    private final JLabel historyInfo = new JLabel(" ");
    private final JLabel position = new JLabel();
    private final JLabel stats = new JLabel();
    private final JLabel historyStats = new JLabel();
    private final JLabel message = new JLabel(" ");
    private final DefaultListModel<String> bookmarkModel = new DefaultListModel<>();
    private final JList<String> bookmarkList = new JList<>(bookmarkModel);
    private final JSpinner limitSpinner = new JSpinner(new SpinnerNumberModel(200, 2, 100000, 1));
    private String[] bookmarkNames = new String[0];
    private String lastPattern = "";

    public EditorView() {
        super(new BorderLayout());
        add(toolbar(), BorderLayout.NORTH);
        JScrollPane textScroll = new JScrollPane(canvas);
        textScroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 1, new Color(0xD5DAE1)));
        tabs.addTab("Words", wordPanel);
        tabs.addTab("History", historyTab());
        tabs.addTab("Tree lab", treeLab);
        tabs.addTab("Bookmarks", bookmarkTab());
        split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, textScroll, tabs);
        split.setResizeWeight(0.68);
        split.setDividerLocation(700);
        add(split, BorderLayout.CENTER);
        add(statusBar(), BorderLayout.SOUTH);
        installKeys();
        installMouse();
        canvas.setEditor(session.editor());
        refresh("Ready");
    }

    public TextCanvas canvas() {
        return canvas;
    }

    public EditSession session() {
        return session;
    }

    TreeDrawing<Version> historyPanel() {
        return historyPanel;
    }

    TreeLab treeLab() {
        return treeLab;
    }

    WordPanel wordPanel() {
        return wordPanel;
    }

    void showTab(int index) {
        tabs.setSelectedIndex(index);
    }

    void dividerAt(int x) {
        split.setDividerLocation(x);
    }

    /** The History tab draws the versions through the History interface only. */
    private TreeDrawing.Model<Version> historyModel() {
        return new TreeDrawing.Model<Version>() {
            @Override
            public Version root() {
                return session.history().first();
            }

            @Override
            public Iterable<Version> children(Version v) {
                return session.history().branches(v);
            }

            @Override
            public String label(Version v) {
                return String.valueOf(v.id());
            }

            @Override
            public String tooltip(Version v) {
                History h = session.history();
                return "v" + v.id() + "   " + (v.edit() == null ? "first version" : v.edit().describe())
                        + "   (depth " + h.depth(v) + ", " + h.branchCount(v) + " branch(es))";
            }

            @Override
            public boolean isCurrent(Version v) {
                return v == session.history().current();
            }

            @Override
            public boolean isMarked(Version v) {
                History h = session.history();
                for (Version c = h.current(); c != null; c = h.base(c))
                    if (c == v)
                        return true;
                return false;
            }

            @Override
            public String unavailable() {
                return session.history() == null ? session.lastError() : null;
            }
        };
    }

    static String describe(RuntimeException e) {
        return EditSession.describe(e);
    }

    // ------------------------------------------------------------ layout

    private JToolBar toolbar() {
        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.add(button("New", "New empty document (Ctrl+N)", () -> load("")));
        bar.add(button("Open...", "Open a text file (Ctrl+O)", this::openFile));
        bar.add(button("Save...", "Save the text (Ctrl+S)", this::saveFile));
        bar.add(button("Sample", "Load a sample text", () -> load(SAMPLE)));
        bar.addSeparator();
        bar.add(button("Undo", "Undo (Ctrl+Z)", this::undo));
        bar.add(button("Redo", "Redo (Ctrl+Y)", this::redo));
        bar.addSeparator();
        bar.add(button("Find...", "Find text (Ctrl+F)", this::askFind));
        bar.add(button("Bookmark...", "Bookmark the character at the cursor (Ctrl+B)", this::askBookmark));
        bar.addSeparator();
        bar.add(new JLabel(" Keep at most "));
        limitSpinner.setMaximumSize(new Dimension(80, 28));
        limitSpinner.setToolTipText("History limit: setLimit(k)");
        limitSpinner.addChangeListener(e -> setLimit((Integer) limitSpinner.getValue()));
        bar.add(limitSpinner);
        bar.add(new JLabel(" versions "));
        return bar;
    }

    private JButton button(String text, String tip, Runnable action) {
        JButton b = new JButton(text);
        b.setToolTipText(tip);
        b.setFocusable(false);
        b.addActionListener(e -> {
            action.run();
            canvas.requestFocusInWindow();
        });
        return b;
    }

    private JPanel historyTab() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JLabel help = new JLabel("Circle = version.  Blue = way to the current one.  Click to load.");
        help.setFont(help.getFont().deriveFont(11f));
        p.add(help, BorderLayout.NORTH);
        JScrollPane historyScroll = new JScrollPane(historyPanel);
        historyScroll.getViewport().setBackground(TreeDrawing.BG);
        p.add(historyScroll, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 4));
        historyInfo.setFont(historyInfo.getFont().deriveFont(Font.PLAIN, 12f));
        south.add(historyInfo, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new GridLayout(1, 3, 6, 0));
        buttons.add(button("Verify", "Check the history and visit every version", this::verify));
        buttons.add(button("As text", "describe(): the history in parentheses", this::showDescribe));
        buttons.add(button("Demo", "Make a small history with branches", this::demo));
        south.add(buttons, BorderLayout.SOUTH);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel bookmarkTab() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        bookmarkList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2)
                    jumpToSelected();
            }
        });
        p.add(new JScrollPane(bookmarkList), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.add(button("Go to", "Move the cursor to the selected bookmark", this::jumpToSelected));
        buttons.add(button("Remove", "Remove the selected bookmark", this::removeSelected));
        p.add(buttons, BorderLayout.SOUTH);
        return p;
    }

    private JPanel statusBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        JPanel left = new JPanel(new GridLayout(1, 3, 18, 0));
        left.add(position);
        left.add(stats);
        left.add(historyStats);
        p.add(left, BorderLayout.WEST);
        message.setHorizontalAlignment(JLabel.RIGHT);
        p.add(message, BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------ input

    private void installKeys() {
        canvas.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                boolean ctrl = e.isControlDown() || e.isMetaDown();
                Editor ed = session.editor();
                if (ctrl) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_Z:
                            if (e.isShiftDown())
                                redo();
                            else
                                undo();
                            break;
                        case KeyEvent.VK_Y:
                            redo();
                            break;
                        case KeyEvent.VK_N:
                            load("");
                            break;
                        case KeyEvent.VK_O:
                            openFile();
                            break;
                        case KeyEvent.VK_S:
                            saveFile();
                            break;
                        case KeyEvent.VK_F:
                            askFind();
                            break;
                        case KeyEvent.VK_B:
                            askBookmark();
                            break;
                        default:
                            return;
                    }
                    e.consume();
                    return;
                }
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:
                        act("Left", () -> session.move(ed::moveLeft));
                        break;
                    case KeyEvent.VK_RIGHT:
                        act("Right", () -> session.move(ed::moveRight));
                        break;
                    case KeyEvent.VK_UP:
                        act("Up", () -> session.move(ed::moveUp));
                        break;
                    case KeyEvent.VK_DOWN:
                        act("Down", () -> session.move(ed::moveDown));
                        break;
                    case KeyEvent.VK_HOME:
                        act("Home", () -> session.move(ed::moveHome));
                        break;
                    case KeyEvent.VK_END:
                        act("End", () -> session.move(ed::moveEnd));
                        break;
                    case KeyEvent.VK_ENTER:
                        edit("Enter", session::newLine);
                        break;
                    case KeyEvent.VK_BACK_SPACE:
                        edit("Backspace", session::backspace);
                        break;
                    case KeyEvent.VK_DELETE:
                        edit("Delete", session::delete);
                        break;
                    case KeyEvent.VK_TAB:
                        edit("Tab", () -> typeText("    "));
                        break;
                    case KeyEvent.VK_F3:
                        findNext();
                        break;
                    default:
                        return;
                }
                e.consume();
            }

            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (c >= 32 && c != 127 && !e.isControlDown() && !e.isMetaDown()) {
                    edit("Typing", () -> session.type(c));
                }
            }
        });
    }

    private void installMouse() {
        canvas.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                canvas.requestFocusInWindow();
                int line = canvas.lineAt(e.getY()), col = canvas.columnAt(e.getX());
                act("Mouse click", () -> session.move(() -> session.editor().moveTo(line, col)));
            }
        });
    }

    // ------------------------------------------------------------ actions (public
    // ones are used by tests)

    public void typeText(String s) {
        for (char c : s.toCharArray())
            session.type(c);
        refresh("Typing");
    }

    public void undo() {
        act("Undo", session::undo);
    }

    public void redo() {
        act("Redo", session::redo);
    }

    public void goTo(Version v) {
        act("Loaded v" + v.id(), () -> session.goTo(v));
    }

    public void setLimit(int k) {
        act("Limit " + k, () -> session.setLimit(k));
    }

    public void load(String text) {
        act("New history", () -> session.load(text.replace("\t", "    ")));
    }

    /** Builds a small history with several branches. */
    public void demo() {
        session.load("");
        typeText("The quick brown fox ");
        session.undo();
        session.undo();
        typeText("red fox ");
        session.newLine();
        typeText("jumps over the dog ");
        Version after = findVersionWith("over ");
        session.undo();
        session.undo();
        typeText("sleeps ");
        if (after != null)
            session.goTo(after);
        typeText("under the table ");
        refresh("Demo history created");
    }

    /** A kept version whose edit inserted exactly this text, or null. */
    private Version findVersionWith(String text) {
        try {
            for (Version v : session.history().byTime()) {
                if (v.edit() != null && v.edit().text().equals(text))
                    return v;
            }
        } catch (RuntimeException e) {
            // history not ready
        }
        return null;
    }

    public String verify() {
        String report = session.verify();
        refresh(report.startsWith("OK") ? "Verify: OK" : "Verify: problems found");
        if (isShowing())
            showText("Verify history", report);
        return report;
    }

    private void showDescribe() {
        History h = session.history();
        String text;
        try {
            text = h == null ? session.lastError() : h.describe();
        } catch (RuntimeException e) {
            text = describe(e);
        }
        showText("History as text", text);
    }

    private void showText(String title, String text) {
        JTextArea area = new JTextArea(text, 14, 60);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), title, JOptionPane.PLAIN_MESSAGE);
    }

    private void openFile() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        try {
            load(new String(Files.readAllBytes(chooser.getSelectedFile().toPath()), StandardCharsets.UTF_8));
        } catch (Exception e) {
            showError("Cannot read the file: " + e.getMessage());
        }
    }

    private void saveFile() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        try {
            Files.write(chooser.getSelectedFile().toPath(),
                    session.editor().getText().getBytes(StandardCharsets.UTF_8));
            refresh("Saved " + chooser.getSelectedFile().getName());
        } catch (Exception e) {
            showError("Cannot write the file: " + e.getMessage());
        }
    }

    private void askFind() {
        String p = (String) JOptionPane.showInputDialog(this, "Find:", "Find", JOptionPane.PLAIN_MESSAGE, null, null,
                lastPattern);
        if (p == null || p.isEmpty())
            return;
        lastPattern = p;
        findNext();
    }

    private void findNext() {
        if (lastPattern.isEmpty())
            return;
        act("Find", () -> session.move(() -> {
            Editor ed = session.editor();
            if (ed.find(lastPattern)) {
                canvas.setMatch(ed.cursorLine(), ed.cursorColumn(), lastPattern.length());
            } else {
                throw new IllegalStateException("\"" + lastPattern + "\" not found");
            }
        }));
    }

    private void askBookmark() {
        String name = JOptionPane.showInputDialog(this, "Bookmark name:", "Add bookmark", JOptionPane.PLAIN_MESSAGE);
        if (name == null)
            return;
        act("Bookmark", () -> {
            if (!session.editor().addBookmark(name)) {
                throw new IllegalStateException("addBookmark returned false (empty name or empty line)");
            }
        });
    }

    private void jumpToSelected() {
        int k = bookmarkList.getSelectedIndex();
        if (k < 0 || k >= bookmarkNames.length)
            return;
        String name = bookmarkNames[k];
        act("Go to bookmark", () -> session.move(() -> {
            if (!session.editor().goToBookmark(name)) {
                throw new IllegalStateException("bookmark \"" + name + "\" is lost");
            }
        }));
    }

    private void removeSelected() {
        int k = bookmarkList.getSelectedIndex();
        if (k < 0 || k >= bookmarkNames.length)
            return;
        String name = bookmarkNames[k];
        act("Remove bookmark", () -> session.editor().removeBookmark(name));
    }

    // ------------------------------------------------------------ running actions
    // safely

    private void edit(String what, Runnable action) {
        canvas.clearMatch();
        act(what, action);
    }

    private void act(String what, Runnable action) {
        try {
            action.run();
            refresh(what);
        } catch (IllegalStateException e) {
            refresh(" ");
            showError(e.getMessage());
        } catch (RuntimeException e) {
            refresh(" ");
            showError(what + ": " + describe(e));
        }
    }

    private void refresh(String what) {
        canvas.textChanged();
        historyPanel.modelChanged();
        wordPanel.refresh();
        updateStatus();
        updateBookmarks();
        String err = session.lastError();
        if (err != null && !err.isEmpty()) {
            showError("History: " + err);
        } else if (!session.words().lastError().isEmpty()) {
            showError("Words: " + session.words().lastError());
        } else {
            message.setForeground(new Color(0x3C4655));
            message.setText(what);
        }
    }

    private void showError(String text) {
        message.setForeground(TextCanvas.ERROR);
        message.setText(text);
    }

    private void updateStatus() {
        Editor ed = session.editor();
        position.setText("Ln " + (ed.cursorLine() + 1) + ", Col " + (ed.cursorColumn() + 1));
        stats.setText(ed.lineCount() + " lines   " + ed.wordCount() + " words");
        History h = session.history();
        String hs, info;
        try {
            if (h == null)
                throw new IllegalStateException(session.lastError());
            Version c = h.current();
            hs = "Version " + c.id() + " (depth " + h.depth(c) + ")   " + h.size() + " of max " + h.limit() + " kept";
            info = "Current: v" + c.id() + "  " + (c.edit() == null ? "first version" : c.edit().describe())
                    + (h.canRedo() ? "   |   redo possible" : "");
        } catch (RuntimeException e) {
            hs = "Version ?";
            info = "<html><font color='#B3261E'>" + (e instanceof IllegalStateException ? e.getMessage() : describe(e))
                    + "</font></html>";
        }
        historyStats.setText(hs);
        historyInfo.setText(info);
    }

    private void updateBookmarks() {
        bookmarkModel.clear();
        Editor ed = session.editor();
        bookmarkNames = ed.bookmarkNames();
        for (String name : bookmarkNames) {
            int line = ed.bookmarkLine(name);
            bookmarkModel.addElement(line >= 0 ? name + "   (line " + (line + 1) + ")" : name + "   (lost)");
        }
    }

    public String statusMessage() {
        return message.getText();
    }

    public String statusText() {
        return position.getText() + " | " + stats.getText() + " | " + historyStats.getText();
    }
}
