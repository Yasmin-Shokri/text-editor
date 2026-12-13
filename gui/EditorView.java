package gui;

import editor.Editor;
import history.EditSession;
import history.History;
import history.Version;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * The whole window content: menu bar, toolbar, inline find bar, text canvas,
 * word statistics, history drawing, bookmarks, and status bar.
 */
public class EditorView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String APP_TITLE = "Text Editor";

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

    private static final class DocumentTab {
        final EditSession session = new EditSession();
        File file;
        boolean dirty;
        SyntaxHighlighter.Language language = SyntaxHighlighter.Language.PLAIN;
        int preferredColumn = -1;

        String title() {
            return file != null ? file.getName() : "Untitled";
        }

        boolean isCleanEmptyUntitled() {
            return file == null && !dirty && session.editor().lineCount() == 1
                    && session.editor().lineLength(0) == 0;
        }
    }

    private Theme theme = Theme.DARK;
    private final List<DocumentTab> docTabs = new ArrayList<>();
    private final DocumentTab fallbackTab = new DocumentTab();
    private DocumentTab activeTab = null;
    private EditSession session = fallbackTab.session;
    private final TextCanvas canvas = new TextCanvas();
    private final JPanel welcomePanel = new JPanel(new java.awt.GridBagLayout());
    private final JLabel welcomeTitle = new JLabel("Text Editor");
    private final JLabel welcomeSub = new JLabel("Tokyo Night Workspace  \u00B7  Java / Python / C++ / JS");
    private final List<JButton> welcomeButtons = new ArrayList<>();
    private final TreeDrawing<Version> historyPanel = new TreeDrawing<>(historyModel(), true, this::goTo);
    private final TreeLab treeLab = new TreeLab();
    private final WordPanel wordPanel = new WordPanel(session);
    private final JTabbedPane tabs = new JTabbedPane();
    private final FileExplorerPanel explorer = new FileExplorerPanel(new File("."), this::openFileFromExplorer);
    private final TerminalPanel terminal = new TerminalPanel(new File("."), this::toggleTerminal);
    private final JSplitPane editorTerminalSplit;
    private final JSplitPane outerSplit;
    private final JSplitPane split;
    private final JPanel editorPane = new JPanel(new BorderLayout());
    private final JPanel editorTopStack = new JPanel(new BorderLayout());
    private final JPanel docTabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final JScrollPane textScroll;

    // Menu & Toolbar
    private final JMenuBar menuBar = new JMenuBar();
    private final JPopupMenu contextMenu = new JPopupMenu();
    private final JToolBar toolbar = new JToolBar();
    private final JLabel keepLabel = new JLabel(" Keep ");
    private final JLabel versionsLabel = new JLabel(" versions ");
    private final JButton newButton;
    private final JButton openButton;
    private final JButton saveButton;
    private final JButton sampleButton;
    private final JButton undoButton;
    private final JButton redoButton;
    private final JButton findButton;
    private final JButton bookmarkButton;
    private final JButton explorerButton;
    private final JButton sidebarButton;
    private final JButton darkButton;
    private final List<JButton> allButtons = new ArrayList<>();
    private final List<JButton> flatButtons = new ArrayList<>();

    // Inline Find Bar
    private final JPanel findBar = new JPanel(new BorderLayout(8, 0));
    private final JLabel findLabel = new JLabel("Find:");
    private final JTextField findField = new JTextField(22);
    private final JLabel findCountLabel = new JLabel("");
    private final JButton findPrevButton;
    private final JButton findNextButton;
    private final JButton findCloseButton;

    // History tab
    private final JLabel historyHelp = new JLabel(
            "Circle = version.  Blue = path to current.  Click any node to jump.");
    private final JScrollPane historyScroll;
    private final JPanel historyTabPanel;
    private final JPanel historySouthPanel;
    private final JPanel historyButtonsPanel;

    // Bookmarks tab
    private final JPanel bookmarkTabPanel;
    private final JPanel bookmarkButtonsPanel;
    private final JScrollPane bookmarkScroll;
    private final DefaultListModel<String> bookmarkModel = new DefaultListModel<>();
    private final JList<String> bookmarkList = new JList<>(bookmarkModel);

    // Status bar
    private final JPanel statusPanel;
    private final JPanel statusLeftPanel;
    private final JPanel statusRightPanel;
    private final JLabel historyInfo = new JLabel(" ");
    private final JLabel position = new JLabel();
    private final JLabel stats = new JLabel();
    private final JLabel historyStats = new JLabel();
    private final JLabel message = new JLabel(" ");
    private final JLabel zoomLabel = new JLabel("100%");
    private final JLabel languageLabel = new JLabel("Plain Text");
    private final JLabel encodingLabel = new JLabel("UTF-8");
    private final JPopupMenu languageMenu = new JPopupMenu();

    private final JSpinner limitSpinner = new JSpinner(new SpinnerNumberModel(200, 2, 100000, 1));
    private String[] bookmarkNames = new String[0];
    private String lastPattern = "";
    private boolean isErrorMessage;
    private File currentFile;
    private boolean dirty;
    private boolean sidebarVisible = true;
    private boolean explorerVisible = true;
    private boolean terminalVisible = false;
    private int lastDividerLocation = 760;
    private int lastExplorerLocation = 290;
    private int lastTerminalLocation = -1;
    private int preferredColumn = -1;

    public EditorView() {
        super(new BorderLayout());

        newButton = toolbarButton("New", Theme.IconType.NEW_FILE, "New empty document (Ctrl+N)", () -> newDocument());
        openButton = toolbarButton("Open", Theme.IconType.OPEN, "Open a text file (Ctrl+O)", this::openFile);
        saveButton = toolbarButton("Save", Theme.IconType.SAVE, "Save the document (Ctrl+S)", this::saveFile);
        sampleButton = toolbarButton("Sample", Theme.IconType.SAMPLE, "Load sample text", this::loadSample);
        undoButton = toolbarButton("Undo", Theme.IconType.UNDO, "Undo (Ctrl+Z)", this::undo);
        redoButton = toolbarButton("Redo", Theme.IconType.REDO, "Redo (Ctrl+Y)", this::redo);
        findButton = toolbarButton("Find", Theme.IconType.FIND, "Find text (Ctrl+F)", this::openFindBar);
        bookmarkButton = toolbarButton("Bookmark", Theme.IconType.BOOKMARK, "Bookmark line at cursor (Ctrl+B)",
                this::askBookmark);
        explorerButton = iconOnlyButton(Theme.IconType.OPEN, "Toggle File Explorer (Ctrl+Shift+E)",
                this::toggleExplorer);
        sidebarButton = iconOnlyButton(Theme.IconType.SIDEBAR, "Toggle right panel (Ctrl+\\)", this::toggleSidebar);
        darkButton = iconOnlyButton(Theme.IconType.SUN, "Switch to light mode (Ctrl+Alt+T)", this::toggleDarkMode);

        findPrevButton = iconOnlyButton(Theme.IconType.UP, "Previous match (Shift+F3)", this::findPrev);
        findNextButton = iconOnlyButton(Theme.IconType.DOWN, "Next match (F3 / Enter)", this::findNext);
        findCloseButton = iconOnlyButton(Theme.IconType.CLOSE, "Close find bar (Esc)", this::closeFindBar);

        initMenuBar();
        initContextMenu();
        initToolbar();
        add(toolbar, BorderLayout.NORTH);
        initFindBar();
        initWelcomePanel();
        textScroll = new JScrollPane(canvas);
        terminal.setVisible(false);
        editorTerminalSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, welcomePanel, terminal);
        editorTerminalSplit.setResizeWeight(1.0);
        editorTerminalSplit.setDividerSize(0);
        docTabBar.setVisible(false);
        editorTopStack.add(docTabBar, BorderLayout.NORTH);
        editorTopStack.add(findBar, BorderLayout.SOUTH);
        editorPane.add(editorTopStack, BorderLayout.NORTH);
        editorPane.add(editorTerminalSplit, BorderLayout.CENTER);

        tabs.addTab("Words", wordPanel);

        historyScroll = new JScrollPane(historyPanel);
        historyTabPanel = new JPanel(new BorderLayout(0, 6));
        historySouthPanel = new JPanel(new BorderLayout(0, 4));
        historyButtonsPanel = new JPanel(new GridLayout(1, 3, 6, 0));
        initHistoryTab();
        tabs.addTab("History", historyTabPanel);

        tabs.addTab("Tree lab", treeLab);

        bookmarkTabPanel = new JPanel(new BorderLayout(0, 6));
        bookmarkButtonsPanel = new JPanel(new GridLayout(1, 2, 6, 0));
        bookmarkScroll = new JScrollPane(bookmarkList);
        initBookmarkTab();
        tabs.addTab("Bookmarks", bookmarkTabPanel);

        split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorPane, tabs);
        editorPane.setMinimumSize(new Dimension(240, 100));
        tabs.setMinimumSize(new Dimension(400, 100));
        split.setResizeWeight(1.0);
        split.setDividerLocation(lastDividerLocation);

        outerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, explorer, split);
        outerSplit.setResizeWeight(0.0);
        outerSplit.setDividerLocation(lastExplorerLocation);
        add(outerSplit, BorderLayout.CENTER);

        statusPanel = new JPanel(new BorderLayout(12, 0));
        statusLeftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        statusRightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        initStatusBar();
        add(statusPanel, BorderLayout.SOUTH);

        installKeys();
        installMouse();
        int shortcutMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_E, shortcutMask | InputEvent.SHIFT_DOWN_MASK),
                "focusOrOpenExplorer");
        getActionMap().put("focusOrOpenExplorer", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                focusOrOpenExplorer();
            }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_B, shortcutMask),
                "toggleExplorer");
        getActionMap().put("toggleExplorer", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                toggleExplorer();
            }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_BACK_QUOTE, shortcutMask),
                "toggleTerminal");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_J, shortcutMask),
                "toggleTerminal");
        getActionMap().put("toggleTerminal", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                toggleTerminal();
            }
        });
        canvas.setEditor(session.editor());
        applyTheme();
        refresh("Ready");
    }

    public JMenuBar menuBar() {
        return menuBar;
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

    void fitRightPanelToTabs() {
        if (!sidebarVisible || split.getWidth() <= 0) {
            return;
        }
        java.awt.FontMetrics fm = tabs.getFontMetrics(tabs.getFont());
        int tabsWidth = 24;
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabsWidth += fm.stringWidth(tabs.getTitleAt(i)) + 36;
        }
        tabsWidth = Math.max(400, tabsWidth);
        int target = Math.max(240, split.getWidth() - tabsWidth);
        split.setDividerLocation(target);
    }

    int dividerLocation() {
        return sidebarVisible ? split.getDividerLocation() : lastDividerLocation;
    }

    boolean isSidebarVisible() {
        return sidebarVisible;
    }

    void setSidebarVisible(boolean visible) {
        if (this.sidebarVisible != visible) {
            toggleSidebar();
        }
    }

    void setEditorFontSize(float size) {
        canvas.setFontSize(size);
        updateStatus();
    }

    // ------------------------------------------------------------ menus

    private void initMenuBar() {
        int shortcutMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu fileMenu = new JMenu("File");
        fileMenu.add(menuItem("New Tab", KeyStroke.getKeyStroke(KeyEvent.VK_N, shortcutMask), this::openNewTab));
        fileMenu.add(menuItem("Open...", KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcutMask), this::openFile));
        fileMenu.add(menuItem("Save", KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcutMask), this::saveFile));
        fileMenu.add(menuItem("Save As...",
                KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcutMask | InputEvent.SHIFT_DOWN_MASK), this::saveFileAs));
        fileMenu.add(
                menuItem("Close Tab", KeyStroke.getKeyStroke(KeyEvent.VK_W, shortcutMask), () -> closeTab(activeTab)));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Load Sample", null, this::loadSample));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Exit", null, this::requestExit));

        JMenu editMenu = new JMenu("Edit");
        editMenu.add(menuItem("Undo", KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutMask), this::undo));
        editMenu.add(menuItem("Redo", KeyStroke.getKeyStroke(KeyEvent.VK_Y, shortcutMask), this::redo));
        editMenu.addSeparator();
        editMenu.add(menuItem("Cut", KeyStroke.getKeyStroke(KeyEvent.VK_X, shortcutMask), this::cutSelection));
        editMenu.add(menuItem("Copy", KeyStroke.getKeyStroke(KeyEvent.VK_C, shortcutMask), this::copySelection));
        editMenu.add(menuItem("Paste", KeyStroke.getKeyStroke(KeyEvent.VK_V, shortcutMask), this::pasteClipboard));
        editMenu.add(menuItem("Select All", KeyStroke.getKeyStroke(KeyEvent.VK_A, shortcutMask), this::selectAll));
        editMenu.addSeparator();
        editMenu.add(menuItem("Toggle Line Comment", KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, shortcutMask),
                this::toggleLineComment));
        editMenu.add(menuItem("Select Line", KeyStroke.getKeyStroke(KeyEvent.VK_L, shortcutMask),
                this::selectCurrentLine));
        editMenu.add(menuItem("Select Word", KeyStroke.getKeyStroke(KeyEvent.VK_D, shortcutMask),
                this::selectWordAtCursor));
        editMenu.add(menuItem("Delete Line",
                KeyStroke.getKeyStroke(KeyEvent.VK_K, shortcutMask | InputEvent.SHIFT_DOWN_MASK),
                this::deleteCurrentLines));
        editMenu.add(menuItem("Move Line Up", KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.ALT_DOWN_MASK),
                () -> moveSelectedLines(-1)));
        editMenu.add(menuItem("Move Line Down", KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.ALT_DOWN_MASK),
                () -> moveSelectedLines(1)));
        editMenu.addSeparator();
        editMenu.add(menuItem("Find...", KeyStroke.getKeyStroke(KeyEvent.VK_F, shortcutMask), this::openFindBar));
        editMenu.add(menuItem("Find Next", KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0), this::findNext));
        editMenu.add(menuItem("Find Previous", KeyStroke.getKeyStroke(KeyEvent.VK_F3, InputEvent.SHIFT_DOWN_MASK),
                this::findPrev));
        editMenu.add(menuItem("Go to Line...", KeyStroke.getKeyStroke(KeyEvent.VK_G, shortcutMask), this::goToLine));

        JMenu viewMenu = new JMenu("View");
        viewMenu.add(menuItem("Toggle Explorer", KeyStroke.getKeyStroke(KeyEvent.VK_B, shortcutMask),
                this::toggleExplorer));
        viewMenu.add(menuItem("Focus Explorer",
                KeyStroke.getKeyStroke(KeyEvent.VK_E, shortcutMask | InputEvent.SHIFT_DOWN_MASK),
                this::focusOrOpenExplorer));
        viewMenu.add(menuItem("Toggle Terminal", KeyStroke.getKeyStroke(KeyEvent.VK_J, shortcutMask),
                this::toggleTerminal));
        viewMenu.add(menuItem("Toggle Right Panel", KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SLASH, shortcutMask),
                this::toggleSidebar));
        viewMenu.add(menuItem("Toggle Dark/Light Mode",
                KeyStroke.getKeyStroke(KeyEvent.VK_T, shortcutMask | InputEvent.ALT_DOWN_MASK),
                this::toggleDarkMode));
        viewMenu.addSeparator();
        viewMenu.add(menuItem("Zoom In", KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, shortcutMask), () -> zoom(1)));
        viewMenu.add(menuItem("Zoom Out", KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, shortcutMask), () -> zoom(-1)));
        viewMenu.add(menuItem("Reset Zoom", KeyStroke.getKeyStroke(KeyEvent.VK_0, shortcutMask), () -> zoom(0)));

        JMenu syntaxMenu = new JMenu("Syntax");
        for (SyntaxHighlighter.Language lang : SyntaxHighlighter.Language.values()) {
            syntaxMenu.add(menuItem(lang.displayName(), null, () -> setSyntaxLanguage(lang)));
            languageMenu.add(menuItem(lang.displayName(), null, () -> setSyntaxLanguage(lang)));
        }

        JMenu bookmarkMenu = new JMenu("Bookmarks");
        bookmarkMenu.add(
                menuItem("Add Bookmark...", KeyStroke.getKeyStroke(KeyEvent.VK_B, shortcutMask), this::askBookmark));

        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(viewMenu);
        menuBar.add(syntaxMenu);
        menuBar.add(bookmarkMenu);
    }

    private void initContextMenu() {
        contextMenu.add(menuItem("Cut", null, this::cutSelection));
        contextMenu.add(menuItem("Copy", null, this::copySelection));
        contextMenu.add(menuItem("Paste", null, this::pasteClipboard));
        contextMenu.add(menuItem("Select All", null, this::selectAll));
        contextMenu.addSeparator();
        contextMenu.add(menuItem("Add Bookmark...", null, this::askBookmark));
        contextMenu.add(menuItem("Find...", null, this::openFindBar));
    }

    private JMenuItem menuItem(String label, KeyStroke acc, Runnable action) {
        JMenuItem item = new JMenuItem(label);
        if (acc != null) {
            item.setAccelerator(acc);
        }
        item.addActionListener(e -> {
            action.run();
            canvas.requestFocusInWindow();
        });
        return item;
    }

    // ------------------------------------------------------------ History model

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
                for (Version c = h.current(); c != null; c = h.base(c)) {
                    if (c == v) {
                        return true;
                    }
                }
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

    // ------------------------------------------------------------ Theme

    public void setTheme(Theme theme) {
        this.theme = theme;
        applyTheme();
    }

    public void setDarkMode(boolean dark) {
        setTheme(dark ? Theme.DARK : Theme.LIGHT);
    }

    public boolean isDarkMode() {
        return theme.isDark();
    }

    public void toggleDarkMode() {
        setDarkMode(!isDarkMode());
    }

    public Theme theme() {
        return theme;
    }

    private void applyTheme() {
        theme.stylePanel(this);
        theme.stylePanel(editorPane);
        theme.stylePanel(editorTopStack);
        theme.stylePanel(docTabBar);
        docTabBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, theme.border()));
        rebuildDocTabBar();
        theme.styleMenuBar(menuBar);
        theme.stylePopupMenu(contextMenu);
        theme.stylePopupMenu(languageMenu);
        theme.styleToolBar(toolbar);

        for (JButton b : allButtons) {
            theme.styleButton(b);
        }
        for (JButton b : flatButtons) {
            theme.styleFlatButton(b);
        }

        newButton.setIcon(theme.icon(Theme.IconType.NEW_FILE));
        openButton.setIcon(theme.icon(Theme.IconType.OPEN));
        saveButton.setIcon(theme.icon(Theme.IconType.SAVE));
        sampleButton.setIcon(theme.icon(Theme.IconType.SAMPLE));
        undoButton.setIcon(theme.icon(Theme.IconType.UNDO));
        redoButton.setIcon(theme.icon(Theme.IconType.REDO));
        findButton.setIcon(theme.icon(Theme.IconType.FIND));
        bookmarkButton.setIcon(theme.icon(Theme.IconType.BOOKMARK));
        explorerButton.setIcon(theme.icon(Theme.IconType.OPEN));
        sidebarButton.setIcon(theme.icon(Theme.IconType.SIDEBAR));
        darkButton.setIcon(theme.icon(theme.isDark() ? Theme.IconType.SUN : Theme.IconType.MOON));
        darkButton.setToolTipText(
                theme.isDark() ? "Switch to light mode (Ctrl+Alt+T)" : "Switch to dark mode (Ctrl+Alt+T)");

        findPrevButton.setIcon(theme.icon(Theme.IconType.UP));
        findNextButton.setIcon(theme.icon(Theme.IconType.DOWN));
        findCloseButton.setIcon(theme.icon(Theme.IconType.CLOSE));

        theme.stylePanel(findBar);
        findBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, theme.border()),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        findLabel.setForeground(theme.softText());
        findLabel.setFont(Theme.uiFont(Font.PLAIN, 14f));
        theme.styleTextField(findField);
        findCountLabel.setForeground(theme.softText());
        findCountLabel.setFont(Theme.uiFont(Font.PLAIN, 14f));

        keepLabel.setForeground(theme.softText());
        keepLabel.setFont(Theme.uiFont(Font.PLAIN, 14f));
        versionsLabel.setForeground(theme.softText());
        versionsLabel.setFont(Theme.uiFont(Font.PLAIN, 14f));
        theme.styleSpinner(limitSpinner);

        canvas.setTheme(theme);
        theme.styleScrollPane(textScroll, theme.canvasBg(), true);

        wordPanel.setTheme(theme);

        theme.stylePanel(historyTabPanel);
        theme.stylePanel(historySouthPanel);
        theme.stylePanel(historyButtonsPanel);
        historyHelp.setForeground(theme.softText());
        historyHelp.setFont(Theme.uiFont(Font.PLAIN, 14.5f));
        historyPanel.setTheme(theme);
        theme.styleScrollPane(historyScroll, theme.canvasBg(), false);

        treeLab.setTheme(theme);

        theme.stylePanel(bookmarkTabPanel);
        theme.stylePanel(bookmarkButtonsPanel);
        theme.styleList(bookmarkList);
        bookmarkList.setCellRenderer(new BookmarkRenderer());
        theme.styleScrollPane(bookmarkScroll, theme.listBg(), false);

        theme.styleTabbedPane(tabs);
        theme.stylePanel(welcomePanel);
        welcomeTitle.setFont(Theme.uiFont(Font.BOLD, 28f));
        welcomeTitle.setForeground(theme.text());
        welcomeSub.setFont(Theme.uiFont(Font.PLAIN, 14.5f));
        welcomeSub.setForeground(theme.softText());
        for (JButton wb : welcomeButtons) {
            theme.styleButton(wb);
        }
        explorer.setTheme(theme);
        terminal.setTheme(theme);
        theme.styleSplitPane(editorTerminalSplit);
        theme.styleSplitPane(split);
        theme.styleSplitPane(outerSplit);

        theme.stylePanel(statusPanel);
        statusPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, theme.border()),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        theme.stylePanel(statusLeftPanel);
        theme.stylePanel(statusRightPanel);
        Font statusFont = Theme.uiFont(Font.PLAIN, 14f);
        for (JLabel l : new JLabel[] { position, stats, historyStats, message, zoomLabel, languageLabel,
                encodingLabel }) {
            l.setFont(statusFont);
            l.setForeground(theme.statusText());
        }
        zoomLabel.setForeground(theme.softText());
        languageLabel.setForeground(theme.treeAccent());
        encodingLabel.setForeground(theme.softText());
        message.setForeground(isErrorMessage ? theme.error() : theme.softText());

        updateStatus();
        revalidate();
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) {
            w.repaint();
        } else {
            repaint();
        }
    }

    // ------------------------------------------------------------ layout

    private void initToolbar() {
        toolbar.setFloatable(false);
        toolbar.add(newButton);
        toolbar.add(openButton);
        toolbar.add(saveButton);
        toolbar.add(sampleButton);
        toolbar.addSeparator(new Dimension(10, 20));
        toolbar.add(undoButton);
        toolbar.add(redoButton);
        toolbar.addSeparator(new Dimension(10, 20));
        toolbar.add(findButton);
        toolbar.add(bookmarkButton);
        toolbar.add(Box.createHorizontalGlue());
        toolbar.add(keepLabel);
        limitSpinner.setMaximumSize(new Dimension(92, 34));
        limitSpinner.setPreferredSize(new Dimension(92, 34));
        limitSpinner.setToolTipText("History limit: setLimit(k)");
        limitSpinner.addChangeListener(e -> setLimit((Integer) limitSpinner.getValue()));
        toolbar.add(limitSpinner);
        toolbar.add(versionsLabel);
        toolbar.addSeparator(new Dimension(8, 20));
        toolbar.add(explorerButton);
        toolbar.add(sidebarButton);
        toolbar.add(darkButton);
    }

    private JButton toolbarButton(String text, Theme.IconType icon, String tip, Runnable action) {
        JButton b = new JButton(text);
        b.setIconTextGap(6);
        b.setToolTipText(tip);
        b.setFocusable(false);
        b.addActionListener(e -> {
            action.run();
            canvas.requestFocusInWindow();
        });
        flatButtons.add(b);
        return b;
    }

    private JButton iconOnlyButton(Theme.IconType icon, String tip, Runnable action) {
        JButton b = new JButton();
        b.setToolTipText(tip);
        b.setFocusable(false);
        b.addActionListener(e -> {
            action.run();
            canvas.requestFocusInWindow();
        });
        flatButtons.add(b);
        return b;
    }

    private JButton button(String text, String tip, Runnable action) {
        JButton b = new JButton(text);
        b.setToolTipText(tip);
        b.setFocusable(false);
        b.addActionListener(e -> {
            action.run();
            canvas.requestFocusInWindow();
        });
        allButtons.add(b);
        return b;
    }

    private void initFindBar() {
        findBar.setVisible(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        left.add(findLabel);
        left.add(findField);
        left.add(findPrevButton);
        left.add(findNextButton);
        left.add(findCountLabel);

        findBar.add(left, BorderLayout.WEST);
        findBar.add(findCloseButton, BorderLayout.EAST);

        findField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onFindTextChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onFindTextChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onFindTextChanged();
            }
        });

        findField.addActionListener(e -> findNext());
        findField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    closeFindBar();
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_F3) {
                    if (e.isShiftDown()) {
                        findPrev();
                    } else {
                        findNext();
                    }
                    e.consume();
                }
            }
        });
    }

    private void initHistoryTab() {
        historyTabPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        historyTabPanel.add(historyHelp, BorderLayout.NORTH);
        historyTabPanel.add(historyScroll, BorderLayout.CENTER);
        historyInfo.setFont(Theme.uiFont(Font.PLAIN, 14.5f));
        historySouthPanel.add(historyInfo, BorderLayout.NORTH);
        historyButtonsPanel.add(button("Verify", "Check the history and visit every version", this::verify));
        historyButtonsPanel.add(button("As text", "describe(): the history in parentheses", this::showDescribe));
        historyButtonsPanel.add(button("Demo", "Make a small history with branches", this::demo));
        historySouthPanel.add(historyButtonsPanel, BorderLayout.SOUTH);
        historyTabPanel.add(historySouthPanel, BorderLayout.SOUTH);
    }

    private void initBookmarkTab() {
        bookmarkTabPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        bookmarkList.setFixedCellHeight(34);
        bookmarkList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    jumpToSelected();
                }
            }
        });
        bookmarkTabPanel.add(bookmarkScroll, BorderLayout.CENTER);
        bookmarkButtonsPanel.add(button("Go to", "Move the cursor to the selected bookmark", this::jumpToSelected));
        bookmarkButtonsPanel.add(button("Remove", "Remove the selected bookmark", this::removeSelected));
        bookmarkTabPanel.add(bookmarkButtonsPanel, BorderLayout.SOUTH);
    }

    private void initStatusBar() {
        statusLeftPanel.add(position);
        statusLeftPanel.add(stats);
        statusLeftPanel.add(historyStats);
        statusRightPanel.add(message);
        statusRightPanel.add(zoomLabel);
        languageLabel.setToolTipText("Click to change syntax highlighting");
        languageLabel.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        languageLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                languageMenu.show(languageLabel, 0, -languageMenu.getPreferredSize().height);
            }
        });
        statusRightPanel.add(languageLabel);
        statusRightPanel.add(encodingLabel);
        statusPanel.add(statusLeftPanel, BorderLayout.WEST);
        statusPanel.add(statusRightPanel, BorderLayout.EAST);
    }

    // ------------------------------------------------------------ input

    private void installKeys() {
        canvas.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                boolean ctrl = e.isControlDown() || e.isMetaDown();
                boolean shift = e.isShiftDown();
                boolean alt = e.isAltDown();
                Editor ed = session.editor();
                if (ctrl && alt) {
                    if (e.getKeyCode() == KeyEvent.VK_T) {
                        toggleDarkMode();
                        e.consume();
                        return;
                    }
                }
                if (!ctrl && alt) {
                    if (e.getKeyCode() == KeyEvent.VK_UP) {
                        if (shift)
                            duplicateCurrentLines(-1);
                        else
                            moveSelectedLines(-1);
                        e.consume();
                        return;
                    }
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        if (shift)
                            duplicateCurrentLines(1);
                        else
                            moveSelectedLines(1);
                        e.consume();
                        return;
                    }
                }
                if (ctrl) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_Z:
                            if (shift)
                                redo();
                            else
                                undo();
                            break;
                        case KeyEvent.VK_Y:
                            redo();
                            break;
                        case KeyEvent.VK_N:
                            openNewTab();
                            break;
                        case KeyEvent.VK_T:
                            openNewTab();
                            break;
                        case KeyEvent.VK_W:
                            closeTab(activeTab);
                            break;
                        case KeyEvent.VK_PAGE_UP:
                            cycleTab(-1);
                            break;
                        case KeyEvent.VK_PAGE_DOWN:
                            cycleTab(1);
                            break;
                        case KeyEvent.VK_O:
                            openFile();
                            break;
                        case KeyEvent.VK_S:
                            if (shift)
                                saveFileAs();
                            else
                                saveFile();
                            break;
                        case KeyEvent.VK_F:
                            openFindBar();
                            break;
                        case KeyEvent.VK_G:
                            goToLine();
                            break;
                        case KeyEvent.VK_B:
                            if (shift)
                                askBookmark();
                            else
                                toggleExplorer();
                            break;
                        case KeyEvent.VK_BACK_QUOTE:
                        case KeyEvent.VK_J:
                            toggleTerminal();
                            break;
                        case KeyEvent.VK_D:
                            selectWordAtCursor();
                            break;
                        case KeyEvent.VK_L:
                            selectCurrentLine();
                            break;
                        case KeyEvent.VK_K:
                            if (shift)
                                deleteCurrentLines();
                            else
                                return;
                            break;
                        case KeyEvent.VK_E:
                            if (shift)
                                focusOrOpenExplorer();
                            else
                                return;
                            break;
                        case KeyEvent.VK_SLASH:
                            toggleLineComment();
                            break;
                        case KeyEvent.VK_CLOSE_BRACKET:
                            indentLines(true);
                            break;
                        case KeyEvent.VK_OPEN_BRACKET:
                            indentLines(false);
                            break;
                        case KeyEvent.VK_ENTER:
                            if (shift)
                                insertLineAbove();
                            else
                                insertLineBelow();
                            break;
                        case KeyEvent.VK_A:
                            selectAll();
                            break;
                        case KeyEvent.VK_C:
                            copySelection();
                            break;
                        case KeyEvent.VK_X:
                            cutSelection();
                            break;
                        case KeyEvent.VK_V:
                            pasteClipboard();
                            break;
                        case KeyEvent.VK_BACK_SLASH:
                            toggleSidebar();
                            break;
                        case KeyEvent.VK_EQUALS:
                        case KeyEvent.VK_PLUS:
                        case KeyEvent.VK_ADD:
                            zoom(1);
                            break;
                        case KeyEvent.VK_MINUS:
                        case KeyEvent.VK_SUBTRACT:
                            zoom(-1);
                            break;
                        case KeyEvent.VK_0:
                        case KeyEvent.VK_NUMPAD0:
                            zoom(0);
                            break;
                        case KeyEvent.VK_LEFT:
                            moveWithSelection(shift, () -> moveWordLeft(ed));
                            break;
                        case KeyEvent.VK_RIGHT:
                            moveWithSelection(shift, () -> moveWordRight(ed));
                            break;
                        case KeyEvent.VK_UP:
                            scrollViewportBy(-canvas.lineHeight() * 2);
                            break;
                        case KeyEvent.VK_DOWN:
                            scrollViewportBy(canvas.lineHeight() * 2);
                            break;
                        case KeyEvent.VK_HOME:
                            moveWithSelection(shift, () -> ed.moveTo(0, 0));
                            break;
                        case KeyEvent.VK_END:
                            moveWithSelection(shift, () -> {
                                int last = ed.lineCount() - 1;
                                ed.moveTo(last, ed.lineLength(last));
                            });
                            break;
                        default:
                            return;
                    }
                    e.consume();
                    return;
                }
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:
                        handleHorizontalMove(shift, -1, ed);
                        break;
                    case KeyEvent.VK_RIGHT:
                        handleHorizontalMove(shift, 1, ed);
                        break;
                    case KeyEvent.VK_UP:
                        moveVertical(shift, -1);
                        break;
                    case KeyEvent.VK_DOWN:
                        moveVertical(shift, 1);
                        break;
                    case KeyEvent.VK_HOME:
                        moveWithSelection(shift, ed::moveHome);
                        break;
                    case KeyEvent.VK_END:
                        moveWithSelection(shift, ed::moveEnd);
                        break;
                    case KeyEvent.VK_PAGE_UP:
                        moveVertical(shift,
                                -Math.max(1, textScroll.getViewport().getHeight() / canvas.lineHeight() - 1));
                        break;
                    case KeyEvent.VK_PAGE_DOWN:
                        moveVertical(shift,
                                Math.max(1, textScroll.getViewport().getHeight() / canvas.lineHeight() - 1));
                        break;
                    case KeyEvent.VK_ENTER:
                        edit("Enter", () -> {
                            deleteSelectionIfAny();
                            insertNewLineWithAutoIndent();
                        });
                        break;
                    case KeyEvent.VK_BACK_SPACE:
                        edit("Backspace", () -> {
                            if (!deleteSelectionIfAny()) {
                                session.backspace();
                            }
                        });
                        break;
                    case KeyEvent.VK_DELETE:
                        edit("Delete", () -> {
                            if (!deleteSelectionIfAny()) {
                                session.delete();
                            }
                        });
                        break;
                    case KeyEvent.VK_TAB:
                        if (shift) {
                            indentLines(false);
                        } else if (canvas.hasSelection()) {
                            indentLines(true);
                        } else {
                            edit("Tab", () -> {
                                for (int i = 0; i < 4; i++) {
                                    session.type(' ');
                                }
                            });
                        }
                        break;
                    case KeyEvent.VK_F3:
                        if (shift)
                            findPrev();
                        else
                            findNext();
                        break;
                    case KeyEvent.VK_ESCAPE:
                        if (canvas.hasSelection()) {
                            canvas.clearSelection();
                            updateStatus();
                        } else if (findBar.isVisible()) {
                            closeFindBar();
                        }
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
                    edit("Typing", () -> {
                        deleteSelectionIfAny();
                        session.type(c);
                    });
                }
            }
        });
    }

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                canvas.requestFocusInWindow();
                preferredColumn = -1;
                if (SwingUtilities.isRightMouseButton(e)) {
                    if (!canvas.hasSelection()) {
                        int line = canvas.lineAt(e.getY()), col = canvas.columnAt(e.getX());
                        act("Ready", () -> session.move(() -> session.editor().moveTo(line, col)));
                    }
                    contextMenu.show(canvas, e.getX(), e.getY());
                    return;
                }
                int line = canvas.lineAt(e.getY()), col = canvas.columnAt(e.getX());
                if (e.getClickCount() == 2) {
                    selectWordAt(line, col);
                    return;
                }
                if (e.getClickCount() >= 3) {
                    selectLineAt(line);
                    return;
                }
                if (e.isShiftDown()) {
                    if (!canvas.hasSelection()) {
                        canvas.setSelectionAnchor(session.editor().cursorLine(), session.editor().cursorColumn());
                    }
                    act("Select", () -> session.move(() -> session.editor().moveTo(line, col)));
                } else {
                    canvas.clearSelection();
                    act("Ready", () -> {
                        session.move(() -> session.editor().moveTo(line, col));
                        canvas.setSelectionAnchor(session.editor().cursorLine(), session.editor().cursorColumn());
                    });
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                int line = canvas.lineAt(e.getY()), col = canvas.columnAt(e.getX());
                act("Select", () -> session.move(() -> session.editor().moveTo(line, col)));
            }
        };
        canvas.addMouseListener(ma);
        canvas.addMouseMotionListener(ma);
        canvas.addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                zoom(e.getWheelRotation() < 0 ? 1 : -1);
            } else if (e.isShiftDown()) {
                javax.swing.JScrollBar hsb = textScroll.getHorizontalScrollBar();
                int next = hsb.getValue() + e.getUnitsToScroll() * canvas.charWidth() * 2;
                hsb.setValue(Math.max(hsb.getMinimum(), Math.min(hsb.getMaximum() - hsb.getVisibleAmount(), next)));
            } else {
                scrollViewportBy(e.getUnitsToScroll() * canvas.lineHeight());
            }
            e.consume();
        });
    }

    // ------------------------------------------------------------ navigation &
    // selection helpers

    private void handleHorizontalMove(boolean shift, int dir, Editor ed) {
        preferredColumn = -1;
        if (!shift && canvas.hasSelection()) {
            int[] sel = canvas.selectionRange();
            canvas.clearSelection();
            if (sel != null) {
                act("Move", () -> session.move(() -> {
                    if (dir < 0)
                        ed.moveTo(sel[0], sel[1]);
                    else
                        ed.moveTo(sel[2], sel[3]);
                }));
                return;
            }
        }
        moveWithSelection(shift, dir < 0 ? ed::moveLeft : ed::moveRight);
    }

    private void moveVertical(boolean shift, int deltaLines) {
        Editor ed = session.editor();
        if (ed.cursorLine() == ed.lineCount() - 1 && deltaLines > 0) {
            preferredColumn = ed.cursorColumn();
            return;
        }
        if (preferredColumn < 0) {
            preferredColumn = ed.cursorColumn();
        }
        int targetLine = Math.max(0, Math.min(ed.lineCount() - 1, ed.cursorLine() + deltaLines));
        int targetCol = preferredColumn;
        moveWithSelection(shift, () -> ed.moveTo(targetLine, targetCol), true);
    }

    private void scrollViewportBy(int deltaY) {
        javax.swing.JScrollBar vsb = textScroll.getVerticalScrollBar();
        int maxVal = Math.max(0, vsb.getMaximum() - vsb.getVisibleAmount());
        vsb.setValue(Math.max(vsb.getMinimum(), Math.min(maxVal, vsb.getValue() + deltaY)));
    }

    private void moveWithSelection(boolean shift, Runnable moveAction) {
        moveWithSelection(shift, moveAction, false);
    }

    private void moveWithSelection(boolean shift, Runnable moveAction, boolean keepPreferredColumn) {
        if (!keepPreferredColumn) {
            preferredColumn = -1;
        }
        Editor ed = session.editor();
        if (shift && !canvas.hasSelection()) {
            canvas.setSelectionAnchor(ed.cursorLine(), ed.cursorColumn());
        } else if (!shift) {
            canvas.clearSelection();
        }
        act(shift ? "Select" : "Move", () -> session.move(moveAction));
    }

    private void moveWordLeft(Editor ed) {
        int line = ed.cursorLine();
        int col = ed.cursorColumn();
        if (col == 0) {
            ed.moveLeft();
            return;
        }
        String text = ed.lineText(line);
        while (col > 0 && !Character.isLetterOrDigit(text.charAt(col - 1))) {
            col--;
        }
        while (col > 0 && Character.isLetterOrDigit(text.charAt(col - 1))) {
            col--;
        }
        ed.moveTo(line, col);
    }

    private void moveWordRight(Editor ed) {
        int line = ed.cursorLine();
        int col = ed.cursorColumn();
        String text = ed.lineText(line);
        int len = text.length();
        if (col >= len) {
            ed.moveRight();
            return;
        }
        while (col < len && Character.isLetterOrDigit(text.charAt(col))) {
            col++;
        }
        while (col < len && !Character.isLetterOrDigit(text.charAt(col))) {
            col++;
        }
        ed.moveTo(line, col);
    }

    private void selectWordAt(int line, int col) {
        Editor ed = session.editor();
        int safeLine = Math.max(0, Math.min(ed.lineCount() - 1, line));
        String text = ed.lineText(safeLine);
        if (text.isEmpty()) {
            canvas.clearSelection();
            act("Ready", () -> session.move(() -> ed.moveTo(safeLine, 0)));
            return;
        }
        int c = Math.max(0, Math.min(text.length() - 1, col));
        boolean wordChar = Character.isLetterOrDigit(text.charAt(c)) || text.charAt(c) == '_';
        int start = c, end = c + 1;
        while (start > 0 && isSameTokenClass(text.charAt(start - 1), wordChar)) {
            start--;
        }
        while (end < text.length() && isSameTokenClass(text.charAt(end), wordChar)) {
            end++;
        }
        final int s = start, en = end;
        canvas.setSelectionAnchor(safeLine, s);
        act("Selected word", () -> session.move(() -> ed.moveTo(safeLine, en)));
    }

    private boolean isSameTokenClass(char ch, boolean wordChar) {
        return wordChar ? (Character.isLetterOrDigit(ch) || ch == '_')
                : (!Character.isLetterOrDigit(ch) && ch != '_' && !Character.isWhitespace(ch));
    }

    private void selectLineAt(int line) {
        Editor ed = session.editor();
        int safeLine = Math.max(0, Math.min(ed.lineCount() - 1, line));
        canvas.setSelectionAnchor(safeLine, 0);
        act("Selected line", () -> session.move(() -> ed.moveTo(safeLine, ed.lineLength(safeLine))));
    }

    public void selectAll() {
        Editor ed = session.editor();
        int last = ed.lineCount() - 1;
        canvas.setSelectionAnchor(0, 0);
        act("Selected all", () -> session.move(() -> ed.moveTo(last, ed.lineLength(last))));
    }

    private boolean deleteSelectionIfAny() {
        int[] sel = canvas.selectionRange();
        if (sel == null) {
            return false;
        }
        int count = canvas.selectedCharCount();
        canvas.clearSelection();
        Editor ed = session.editor();
        ed.moveTo(sel[2], sel[3]);
        for (int i = 0; i < count; i++) {
            session.backspace();
        }
        return true;
    }

    public void copySelection() {
        String text = canvas.selectedText();
        if (text.isEmpty()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        refresh("Copied " + text.length() + " chars");
    }

    public void cutSelection() {
        String text = canvas.selectedText();
        if (text.isEmpty()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        edit("Cut " + text.length() + " chars", this::deleteSelectionIfAny);
    }

    public void pasteClipboard() {
        try {
            String data = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (data == null || data.isEmpty()) {
                return;
            }
            String clean = data.replace("\r", "").replace("\t", "    ");
            edit("Pasted " + clean.length() + " chars", () -> {
                deleteSelectionIfAny();
                for (char c : clean.toCharArray()) {
                    session.type(c);
                }
            });
            autoDetectLanguageIfPlain();
        } catch (Exception e) {
            showError("Cannot paste: " + e.getMessage());
        }
    }

    private void autoDetectLanguageIfPlain() {
        if (canvas.language() != SyntaxHighlighter.Language.PLAIN) {
            return;
        }
        if (currentFile != null
                && SyntaxHighlighter.Language.fromFileName(currentFile.getName()) != SyntaxHighlighter.Language.PLAIN) {
            return;
        }
        SyntaxHighlighter.Language detected = SyntaxHighlighter.detectFromContent(session.editor().getText());
        if (detected != SyntaxHighlighter.Language.PLAIN) {
            activeTab.language = detected;
            canvas.setLanguage(detected);
            languageLabel.setText(detected.displayName());
        }
    }

    // ------------------------------------------------------------ actions (public
    // ones are used by tests)

    public void typeText(String s) {
        for (char c : s.toCharArray()) {
            session.type(c);
        }
        dirty = true;
        refresh("Typing");
    }

    public void undo() {
        canvas.clearSelection();
        act("Undo", () -> {
            session.undo();
            dirty = true;
        });
    }

    public void redo() {
        canvas.clearSelection();
        act("Redo", () -> {
            session.redo();
            dirty = true;
        });
    }

    public void goTo(Version v) {
        canvas.clearSelection();
        act("Loaded v" + v.id(), () -> {
            session.goTo(v);
            dirty = true;
        });
    }

    public void setLimit(int k) {
        act("Limit " + k, () -> session.setLimit(k));
    }

    public void load(String text) {
        canvas.clearSelection();
        canvas.clearMatch();
        act("New document", () -> session.load(text.replace("\t", "    ")));
        dirty = false;
        updateWindowTitle();
    }

    private void setSyntaxLanguage(SyntaxHighlighter.Language lang) {
        if (activeTab != null) {
            activeTab.language = lang;
        } else {
            fallbackTab.language = lang;
        }
        canvas.setLanguage(lang);
        languageLabel.setText(lang.displayName());
        refresh("Syntax: " + lang.displayName());
    }

    private void initWelcomePanel() {
        JPanel card = new JPanel(new BorderLayout(0, 18));
        card.setOpaque(false);
        JPanel head = new JPanel(new BorderLayout(0, 6));
        head.setOpaque(false);
        head.add(welcomeTitle, BorderLayout.NORTH);
        head.add(welcomeSub, BorderLayout.SOUTH);
        card.add(head, BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(welcomeAction("New File...", "Ctrl+N", this::openNewTab));
        actions.add(welcomeAction("Open File...", "Ctrl+O", this::openFile));
        actions.add(welcomeAction("Open Folder...", "", explorer::chooseFolder));
        actions.add(welcomeAction("Toggle Terminal", "Ctrl+J", this::toggleTerminal));
        actions.add(welcomeAction("Load Sample Text", "", this::loadSample));
        card.add(actions, BorderLayout.CENTER);

        welcomePanel.add(card);
    }

    private JButton welcomeAction(String label, String shortcut, Runnable action) {
        String text = shortcut.isEmpty() ? label : label + "   (" + shortcut + ")";
        JButton b = new JButton(text);
        b.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        b.setFocusable(false);
        b.addActionListener(e -> action.run());
        welcomeButtons.add(b);
        return b;
    }

    private void ensureActiveTab() {
        if (activeTab == null) {
            openNewTab();
        }
    }

    private void openNewTab() {
        DocumentTab tab = new DocumentTab();
        docTabs.add(tab);
        switchToTab(tab);
        refresh("New tab");
    }

    private void cycleTab(int dir) {
        if (docTabs.size() <= 1)
            return;
        int idx = docTabs.indexOf(activeTab);
        int next = (idx + dir + docTabs.size()) % docTabs.size();
        switchToTab(docTabs.get(next));
    }

    private void closeTab(DocumentTab tab) {
        if (tab == null)
            return;
        if (tab != activeTab) {
            switchToTab(tab);
        }
        if (!confirmDiscardTab(tab)) {
            return;
        }
        int idx = docTabs.indexOf(tab);
        docTabs.remove(tab);
        if (docTabs.isEmpty()) {
            activeTab = null;
            session = fallbackTab.session;
            currentFile = null;
            dirty = false;
            docTabBar.setVisible(false);
            editorTerminalSplit.setTopComponent(welcomePanel);
            canvas.setEditor(session.editor());
            wordPanel.setSession(session);
            historyPanel.modelChanged();
            updateStatus();
            updateWindowTitle();
            revalidate();
            repaint();
        } else {
            switchToTab(docTabs.get(Math.min(idx, docTabs.size() - 1)));
            refresh("Closed tab");
        }
    }

    private void switchToTab(DocumentTab tab) {
        if (tab == null)
            return;
        if (activeTab != null) {
            activeTab.file = currentFile;
            activeTab.dirty = dirty;
            activeTab.preferredColumn = preferredColumn;
        }

        activeTab = tab;
        session = tab.session;
        currentFile = tab.file;
        dirty = tab.dirty;
        preferredColumn = tab.preferredColumn;

        if (editorTerminalSplit.getTopComponent() != textScroll) {
            editorTerminalSplit.setTopComponent(textScroll);
        }
        docTabBar.setVisible(true);

        canvas.setEditor(session.editor());
        canvas.setLanguage(tab.language);
        languageLabel.setText(tab.language.displayName());
        wordPanel.setSession(session);
        historyPanel.modelChanged();
        rebuildDocTabBar();
        refresh(tab.file != null ? tab.file.getName() : "Untitled");
        canvas.requestFocusInWindow();
    }

    private void rebuildDocTabBar() {
        docTabBar.removeAll();
        for (DocumentTab tab : docTabs) {
            boolean isActive = (tab == activeTab);
            JPanel tabItem = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            tabItem.setOpaque(true);
            tabItem.setBackground(isActive ? theme.canvasBg() : theme.panelBg());
            tabItem.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(isActive ? 2 : 0, 0, 0, 1,
                            isActive ? theme.treeAccent() : theme.border()),
                    BorderFactory.createEmptyBorder(isActive ? 2 : 4, 8, 4, 4)));

            JLabel titleLbl = new JLabel(tab.title());
            titleLbl.setFont(Theme.uiFont(isActive ? Font.BOLD : Font.PLAIN, 14.5f));
            titleLbl.setForeground(isActive ? theme.text() : theme.softText());
            titleLbl.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            titleLbl.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isMiddleMouseButton(e)) {
                        closeTab(tab);
                    } else {
                        switchToTab(tab);
                    }
                }
            });

            JPanel closeBtn = new JPanel() {
                private static final long serialVersionUID = 1L;
                private boolean hovered = false;
                {
                    setOpaque(false);
                    setPreferredSize(new Dimension(18, 18));
                    setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                    addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseEntered(MouseEvent e) {
                            hovered = true;
                            repaint();
                        }

                        @Override
                        public void mouseExited(MouseEvent e) {
                            hovered = false;
                            repaint();
                        }

                        @Override
                        public void mousePressed(MouseEvent e) {
                            closeTab(tab);
                        }
                    });
                }

                @Override
                protected void paintComponent(java.awt.Graphics g0) {
                    java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
                    g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    if (tab.dirty && !hovered) {
                        g.setColor(theme.text());
                        g.fillOval(5, 5, 8, 8);
                    } else {
                        g.setColor(hovered ? theme.error() : theme.softText());
                        g.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_ROUND,
                                java.awt.BasicStroke.JOIN_ROUND));
                        g.drawLine(5, 5, 12, 12);
                        g.drawLine(12, 5, 5, 12);
                    }
                    g.dispose();
                }
            };

            tabItem.add(titleLbl);
            tabItem.add(closeBtn);
            docTabBar.add(tabItem);
        }

        JButton addTabBtn = new JButton("+");
        theme.styleFlatButton(addTabBtn);
        addTabBtn.setToolTipText("New Tab (Ctrl+T)");
        addTabBtn.addActionListener(e -> openNewTab());
        docTabBar.add(addTabBtn);

        docTabBar.revalidate();
        docTabBar.repaint();
    }

    private void newDocument() {
        openNewTab();
    }

    private void loadSample() {
        ensureActiveTab();
        if (!confirmDiscardIfDirty()) {
            return;
        }
        currentFile = null;
        canvas.setLanguage(SyntaxHighlighter.Language.PLAIN);
        languageLabel.setText(SyntaxHighlighter.Language.PLAIN.displayName());
        load(SAMPLE);
        refresh("Sample loaded");
    }

    public void demo() {
        currentFile = null;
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
        if (after != null) {
            session.goTo(after);
        }
        typeText("under the table ");
        dirty = false;
        refresh("Demo history created");
    }

    private Version findVersionWith(String text) {
        try {
            for (Version v : session.history().byTime()) {
                if (v.edit() != null && v.edit().text().equals(text)) {
                    return v;
                }
            }
        } catch (RuntimeException e) {
            // history not ready
        }
        return null;
    }

    public String verify() {
        String report = session.verify();
        refresh(report.startsWith("OK") ? "Verify: OK" : "Verify: problems found");
        if (isShowing()) {
            showText("Verify history", report);
        }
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
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title,
                JDialog.ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        theme.stylePanel(content);

        JTextArea area = new JTextArea(text, 14, 58);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.monoFont(Font.PLAIN, 13f));
        theme.styleTextArea(area);
        JScrollPane areaScroll = new JScrollPane(area);
        theme.styleScrollPane(areaScroll, theme.canvasBg(), false);
        content.add(areaScroll, BorderLayout.CENTER);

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

    // ------------------------------------------------------------ file I/O &
    // window close

    boolean confirmDiscardIfDirty() {
        for (DocumentTab tab : new ArrayList<>(docTabs)) {
            if (tab.dirty) {
                switchToTab(tab);
                if (!confirmDiscardTab(tab)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean confirmDiscardTab(DocumentTab tab) {
        if (!tab.dirty) {
            return true;
        }
        String name = tab.file != null ? tab.file.getName() : "Untitled";
        int choice = ThemedDialog.confirm(
                this,
                theme,
                "Unsaved Changes",
                "Save changes to \"" + name + "\" before continuing?",
                "Save",
                "Don't Save",
                "Cancel");
        if (choice == ThemedDialog.CANCEL) {
            return false;
        }
        if (choice == ThemedDialog.YES) {
            return saveFile();
        }
        return true;
    }

    private void openFile() {
        File dir = currentFile != null ? currentFile.getParentFile() : explorer.rootDirectory();
        File file = ThemedDialog.chooseFile(this, theme, ThemedDialog.FileMode.OPEN_FILE, dir, null);
        if (file != null) {
            openFileInTab(file);
        }
    }

    private void openFileFromExplorer(File file) {
        if (file == null || !file.isFile()) {
            return;
        }
        openFileInTab(file);
        canvas.requestFocusInWindow();
    }

    private void openFileInTab(File file) {
        for (DocumentTab tab : docTabs) {
            if (tab.file != null && tab.file.equals(file)) {
                switchToTab(tab);
                return;
            }
        }
        if (activeTab == null || !activeTab.isCleanEmptyUntitled()) {
            DocumentTab tab = new DocumentTab();
            docTabs.add(tab);
            switchToTab(tab);
        }
        loadFileFromDisk(file);
    }

    private void loadFileFromDisk(File file) {
        try {
            String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            currentFile = file;
            activeTab.file = file;
            SyntaxHighlighter.Language detected = SyntaxHighlighter.Language.fromFileName(file.getName());
            if (detected == SyntaxHighlighter.Language.PLAIN) {
                detected = SyntaxHighlighter.detectFromContent(content);
            }
            activeTab.language = detected;
            canvas.setLanguage(detected);
            languageLabel.setText(detected.displayName());
            load(content);
            refresh("Opened " + file.getName());
        } catch (Exception e) {
            showError("Cannot read the file: " + e.getMessage());
        }
    }

    private boolean saveFile() {
        if (currentFile == null) {
            return saveFileAs();
        }
        return writeToFile(currentFile);
    }

    private boolean saveFileAs() {
        File dir = currentFile != null ? currentFile.getParentFile() : explorer.rootDirectory();
        File file = ThemedDialog.chooseFile(this, theme, ThemedDialog.FileMode.SAVE_FILE, dir, currentFile);
        if (file == null) {
            return false;
        }
        boolean ok = writeToFile(file);
        if (ok) {
            explorer.refresh();
        }
        return ok;
    }

    private boolean writeToFile(File file) {
        try {
            Files.write(file.toPath(), session.editor().getText().getBytes(StandardCharsets.UTF_8));
            currentFile = file;
            SyntaxHighlighter.Language detected = SyntaxHighlighter.Language.fromFileName(file.getName());
            if (detected != SyntaxHighlighter.Language.PLAIN) {
                canvas.setLanguage(detected);
                languageLabel.setText(detected.displayName());
            }
            dirty = false;
            updateWindowTitle();
            refresh("Saved " + file.getName());
            return true;
        } catch (Exception e) {
            showError("Cannot write the file: " + e.getMessage());
            return false;
        }
    }

    private void requestExit() {
        if (!confirmDiscardIfDirty()) {
            return;
        }
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) {
            w.dispose();
        }
    }

    // ------------------------------------------------------------ Find Bar

    private void openFindBar() {
        findBar.setVisible(true);
        String sel = canvas.selectedText();
        if (!sel.isEmpty() && !sel.contains("\n")) {
            findField.setText(sel);
        } else if (!lastPattern.isEmpty() && findField.getText().isEmpty()) {
            findField.setText(lastPattern);
        }
        findField.selectAll();
        findField.requestFocusInWindow();
        onFindTextChanged();
    }

    private void closeFindBar() {
        findBar.setVisible(false);
        canvas.clearMatch();
        canvas.setSearchPattern("");
        canvas.requestFocusInWindow();
    }

    private void onFindTextChanged() {
        lastPattern = findField.getText();
        canvas.setSearchPattern(lastPattern);
        updateFindCount();
    }

    private void updateFindCount() {
        if (lastPattern.isEmpty()) {
            findCountLabel.setText("");
            canvas.clearMatch();
            return;
        }
        int total = countOccurrences(lastPattern);
        findCountLabel.setForeground(total == 0 ? theme.error() : theme.softText());
        findCountLabel.setText(total == 0 ? "No matches" : total == 1 ? "1 match" : total + " matches");
    }

    private int countOccurrences(String pattern) {
        Editor ed = session.editor();
        int count = 0;
        int n = ed.lineCount();
        for (int i = 0; i < n; i++) {
            String line = ed.lineText(i);
            int idx = 0;
            while ((idx = line.indexOf(pattern, idx)) >= 0) {
                count++;
                idx += Math.max(1, pattern.length());
            }
        }
        return count;
    }

    private void findNext() {
        if (lastPattern.isEmpty()) {
            openFindBar();
            return;
        }
        act("Find", () -> session.move(() -> {
            Editor ed = session.editor();
            if (ed.find(lastPattern)) {
                canvas.setMatch(ed.cursorLine(), ed.cursorColumn(), lastPattern.length());
            } else {
                canvas.clearMatch();
                throw new IllegalStateException("\"" + lastPattern + "\" not found");
            }
        }));
    }

    private void findPrev() {
        if (lastPattern.isEmpty()) {
            openFindBar();
            return;
        }
        act("Find previous", () -> session.move(() -> {
            Editor ed = session.editor();
            int curLine = ed.cursorLine();
            int curCol = ed.cursorColumn();
            int n = ed.lineCount();
            for (int offset = 0; offset <= n; offset++) {
                int lineIdx = (curLine - offset + n) % n;
                String line = ed.lineText(lineIdx);
                int limit = (offset == 0) ? Math.min(curCol, line.length()) : line.length();
                int found = (offset == n)
                        ? line.lastIndexOf(lastPattern)
                        : (limit >= lastPattern.length() ? line.lastIndexOf(lastPattern, limit - 1) : -1);
                if (found >= 0) {
                    ed.moveTo(lineIdx, found);
                    canvas.setMatch(lineIdx, found, lastPattern.length());
                    return;
                }
            }
            canvas.clearMatch();
            throw new IllegalStateException("\"" + lastPattern + "\" not found");
        }));
    }

    // ------------------------------------------------------------ VS Code editing
    // actions

    private void insertNewLineWithAutoIndent() {
        Editor ed = session.editor();
        String line = ed.lineText(ed.cursorLine());
        int col = ed.cursorColumn();
        int indent = 0;
        while (indent < col && indent < line.length() && line.charAt(indent) == ' ') {
            indent++;
        }
        session.newLine();
        for (int i = 0; i < indent; i++) {
            session.type(' ');
        }
    }

    private void selectWordAtCursor() {
        Editor ed = session.editor();
        selectWordAt(ed.cursorLine(), ed.cursorColumn());
    }

    private void selectCurrentLine() {
        Editor ed = session.editor();
        int line = ed.cursorLine();
        if (line + 1 < ed.lineCount()) {
            canvas.setSelectionAnchor(line, 0);
            act("Select line", () -> session.move(() -> ed.moveTo(line + 1, 0)));
        } else {
            selectLineAt(line);
        }
    }

    private void goToLine() {
        Editor ed = session.editor();
        String input = ThemedDialog.prompt(this, theme, "Go to Line",
                "Line number (1 - " + ed.lineCount() + "):",
                String.valueOf(ed.cursorLine() + 1));
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        try {
            int line = Integer.parseInt(input.trim()) - 1;
            int target = Math.max(0, Math.min(ed.lineCount() - 1, line));
            canvas.clearSelection();
            preferredColumn = -1;
            act("Go to line " + (target + 1), () -> session.move(() -> ed.moveTo(target, 0)));
        } catch (NumberFormatException e) {
            showError("Invalid line number: " + input);
        }
    }

    private int[] selectedLineBounds() {
        int[] sel = canvas.selectionRange();
        if (sel == null) {
            int cur = session.editor().cursorLine();
            return new int[] { cur, cur };
        }
        int endLine = sel[2];
        if (endLine > sel[0] && sel[3] == 0) {
            endLine--;
        }
        return new int[] { sel[0], endLine };
    }

    private void deleteCurrentLines() {
        int[] bounds = selectedLineBounds();
        Editor ed = session.editor();
        edit("Delete line", () -> {
            canvas.clearSelection();
            for (int line = bounds[1]; line >= bounds[0]; line--) {
                int len = ed.lineLength(line);
                if (ed.lineCount() == 1) {
                    ed.moveTo(0, len);
                    for (int k = 0; k < len; k++)
                        session.backspace();
                } else if (line < ed.lineCount() - 1) {
                    ed.moveTo(line, len);
                    session.delete();
                    ed.moveTo(line, len);
                    for (int k = 0; k < len; k++)
                        session.backspace();
                } else {
                    ed.moveTo(line, len);
                    for (int k = 0; k < len; k++)
                        session.backspace();
                    session.backspace();
                }
            }
        });
    }

    private void insertLineBelow() {
        Editor ed = session.editor();
        edit("Insert line below", () -> {
            canvas.clearSelection();
            ed.moveTo(ed.cursorLine(), ed.lineLength(ed.cursorLine()));
            insertNewLineWithAutoIndent();
        });
    }

    private void insertLineAbove() {
        Editor ed = session.editor();
        edit("Insert line above", () -> {
            canvas.clearSelection();
            int line = ed.cursorLine();
            String text = ed.lineText(line);
            int indent = 0;
            while (indent < text.length() && text.charAt(indent) == ' ')
                indent++;
            ed.moveTo(line, 0);
            session.newLine();
            ed.moveTo(line, 0);
            for (int i = 0; i < indent; i++)
                session.type(' ');
        });
    }

    private void moveSelectedLines(int dir) {
        int[] bounds = selectedLineBounds();
        Editor ed = session.editor();
        int start = bounds[0], end = bounds[1];
        if (dir < 0 && start == 0)
            return;
        if (dir > 0 && end >= ed.lineCount() - 1)
            return;

        edit(dir < 0 ? "Move line up" : "Move line down", () -> {
            canvas.clearSelection();
            if (dir < 0) {
                String above = ed.lineText(start - 1);
                ed.moveTo(start - 1, above.length());
                session.delete();
                ed.moveTo(start - 1, above.length());
                for (int k = 0; k < above.length(); k++)
                    session.backspace();
                ed.moveTo(end - 1, ed.lineLength(end - 1));
                session.newLine();
                for (char c : above.toCharArray())
                    session.type(c);
                ed.moveTo(start - 1, 0);
            } else {
                String below = ed.lineText(end + 1);
                ed.moveTo(end + 1, below.length());
                for (int k = 0; k < below.length(); k++)
                    session.backspace();
                session.backspace();
                ed.moveTo(start, 0);
                session.newLine();
                ed.moveTo(start, 0);
                for (char c : below.toCharArray())
                    session.type(c);
                ed.moveTo(start + 1, 0);
            }
        });
    }

    private void duplicateCurrentLines(int dir) {
        int[] bounds = selectedLineBounds();
        Editor ed = session.editor();
        edit("Duplicate line", () -> {
            canvas.clearSelection();
            StringBuilder block = new StringBuilder();
            for (int l = bounds[0]; l <= bounds[1]; l++) {
                if (l > bounds[0])
                    block.append('\n');
                block.append(ed.lineText(l));
            }
            if (dir > 0) {
                ed.moveTo(bounds[1], ed.lineLength(bounds[1]));
                session.newLine();
                for (char c : block.toString().toCharArray())
                    session.type(c);
            } else {
                ed.moveTo(bounds[0], 0);
                for (char c : block.toString().toCharArray())
                    session.type(c);
                session.newLine();
                ed.moveTo(bounds[0], 0);
            }
        });
    }

    private void indentLines(boolean indent) {
        int[] bounds = selectedLineBounds();
        Editor ed = session.editor();
        edit(indent ? "Indent" : "Unindent", () -> {
            for (int line = bounds[0]; line <= bounds[1]; line++) {
                String text = ed.lineText(line);
                if (indent) {
                    ed.moveTo(line, 0);
                    for (int k = 0; k < 4; k++)
                        session.type(' ');
                } else {
                    int spaces = 0;
                    while (spaces < 4 && spaces < text.length() && text.charAt(spaces) == ' ') {
                        spaces++;
                    }
                    if (spaces > 0) {
                        ed.moveTo(line, spaces);
                        for (int k = 0; k < spaces; k++)
                            session.backspace();
                    }
                }
            }
        });
    }

    private void toggleLineComment() {
        String prefix = canvas.language() == SyntaxHighlighter.Language.PYTHON ? "# " : "// ";
        int[] bounds = selectedLineBounds();
        Editor ed = session.editor();
        boolean allCommented = true;
        for (int line = bounds[0]; line <= bounds[1]; line++) {
            String trimmed = ed.lineText(line).trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith(prefix.trim())) {
                allCommented = false;
                break;
            }
        }
        final boolean uncomment = allCommented;
        edit("Toggle comment", () -> {
            for (int line = bounds[0]; line <= bounds[1]; line++) {
                String text = ed.lineText(line);
                int firstNonSpace = 0;
                while (firstNonSpace < text.length() && text.charAt(firstNonSpace) == ' ') {
                    firstNonSpace++;
                }
                if (uncomment) {
                    if (text.startsWith(prefix, firstNonSpace)) {
                        ed.moveTo(line, firstNonSpace + prefix.length());
                        for (int k = 0; k < prefix.length(); k++)
                            session.backspace();
                    } else if (text.startsWith(prefix.trim(), firstNonSpace)) {
                        int len = prefix.trim().length();
                        ed.moveTo(line, firstNonSpace + len);
                        for (int k = 0; k < len; k++)
                            session.backspace();
                    }
                } else if (!text.trim().isEmpty() || bounds[0] == bounds[1]) {
                    ed.moveTo(line, firstNonSpace);
                    for (char c : prefix.toCharArray())
                        session.type(c);
                }
            }
        });
    }

    // ------------------------------------------------------------ View & Bookmarks

    FileExplorerPanel explorer() {
        return explorer;
    }

    boolean isExplorerVisible() {
        return explorerVisible;
    }

    void setExplorerVisible(boolean visible) {
        if (this.explorerVisible != visible) {
            toggleExplorer();
        }
    }

    int explorerDividerLocation() {
        return explorerVisible ? outerSplit.getDividerLocation() : lastExplorerLocation;
    }

    void setExplorerDividerLocation(int x) {
        if (x > 100) {
            lastExplorerLocation = x;
            if (explorerVisible) {
                outerSplit.setDividerLocation(x);
            }
        }
    }

    private void focusOrOpenExplorer() {
        if (!explorerVisible) {
            toggleExplorer();
            SwingUtilities.invokeLater(explorer::focusTree);
        } else if (!explorer.hasTreeFocus()) {
            explorer.focusTree();
        } else {
            canvas.requestFocusInWindow();
        }
    }

    private void toggleTerminal() {
        if (terminalVisible) {
            lastTerminalLocation = editorTerminalSplit.getDividerLocation();
            terminal.setVisible(false);
            editorTerminalSplit.setDividerSize(0);
            terminalVisible = false;
            canvas.requestFocusInWindow();
        } else {
            terminal.setWorkingDirectory(explorer.rootDirectory());
            terminal.setVisible(true);
            editorTerminalSplit.setDividerSize(6);
            int target = Math.max(180, editorPane.getHeight() - 400);
            editorTerminalSplit.setDividerLocation(
                    lastTerminalLocation > 100 && lastTerminalLocation < editorPane.getHeight() - 80
                            ? lastTerminalLocation
                            : target);
            terminalVisible = true;
            SwingUtilities.invokeLater(terminal::focusInput);
        }
        revalidate();
        repaint();
    }

    void stopTerminal() {
        terminal.stopShell();
    }

    private void toggleExplorer() {
        int rightWidth = sidebarVisible ? Math.max(180, split.getWidth() - split.getDividerLocation()) : 0;
        if (explorerVisible) {
            lastExplorerLocation = outerSplit.getDividerLocation();
            explorer.setVisible(false);
            outerSplit.setDividerSize(0);
            explorerVisible = false;
        } else {
            explorer.setVisible(true);
            outerSplit.setDividerSize(6);
            outerSplit.setDividerLocation(lastExplorerLocation);
            explorerVisible = true;
        }
        revalidate();
        repaint();
        if (sidebarVisible) {
            SwingUtilities.invokeLater(() -> {
                int target = Math.max(200, split.getWidth() - rightWidth);
                split.setDividerLocation(target);
            });
        }
    }

    private void toggleSidebar() {
        if (sidebarVisible) {
            lastDividerLocation = split.getDividerLocation();
            tabs.setVisible(false);
            split.setDividerSize(0);
            sidebarVisible = false;
        } else {
            tabs.setVisible(true);
            split.setDividerSize(6);
            split.setDividerLocation(lastDividerLocation);
            sidebarVisible = true;
        }
        revalidate();
        repaint();
    }

    private void zoom(int delta) {
        if (delta > 0)
            canvas.zoomIn();
        else if (delta < 0)
            canvas.zoomOut();
        else
            canvas.resetZoom();
        updateStatus();
    }

    private void askBookmark() {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Add Bookmark",
                JDialog.ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        theme.stylePanel(content);

        JLabel prompt = new JLabel("Bookmark name for line " + (session.editor().cursorLine() + 1) + ":");
        prompt.setFont(Theme.uiFont(Font.PLAIN, 14f));
        prompt.setForeground(theme.text());
        content.add(prompt, BorderLayout.NORTH);

        JTextField input = new JTextField(22);
        theme.styleTextField(input);
        content.add(input, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        theme.stylePanel(buttons);
        JButton cancel = new JButton("Cancel");
        JButton ok = new JButton("Add");
        theme.styleButton(cancel);
        theme.styleButton(ok);
        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> {
            String name = input.getText();
            dialog.dispose();
            act("Bookmark added", () -> {
                if (!session.editor().addBookmark(name)) {
                    throw new IllegalStateException("Bookmark requires a non-empty name and non-empty line");
                }
            });
        });
        input.addActionListener(e -> ok.doClick());
        buttons.add(cancel);
        buttons.add(ok);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        input.requestFocusInWindow();
        dialog.setVisible(true);
    }

    private void jumpToSelected() {
        int k = bookmarkList.getSelectedIndex();
        if (k < 0 || k >= bookmarkNames.length) {
            return;
        }
        String name = bookmarkNames[k];
        canvas.clearSelection();
        act("Go to bookmark", () -> session.move(() -> {
            if (!session.editor().goToBookmark(name)) {
                throw new IllegalStateException("bookmark \"" + name + "\" is lost");
            }
        }));
    }

    private void removeSelected() {
        int k = bookmarkList.getSelectedIndex();
        if (k < 0 || k >= bookmarkNames.length) {
            return;
        }
        String name = bookmarkNames[k];
        act("Removed bookmark", () -> session.editor().removeBookmark(name));
    }

    // ------------------------------------------------------------ running actions
    // safely

    private void edit(String what, Runnable action) {
        preferredColumn = -1;
        canvas.clearMatch();
        dirty = true;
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
        if (activeTab != null) {
            activeTab.file = currentFile;
            activeTab.dirty = dirty;
            activeTab.language = canvas.language();
        }
        rebuildDocTabBar();
        canvas.textChanged();
        historyPanel.modelChanged();
        wordPanel.refresh();
        updateStatus();
        updateBookmarks();
        updateWindowTitle();
        if (findBar.isVisible()) {
            updateFindCount();
        }
        String err = session.lastError();
        if (err != null && !err.isEmpty()) {
            showError("History: " + err);
        } else if (!session.words().lastError().isEmpty()) {
            showError("Words: " + session.words().lastError());
        } else {
            isErrorMessage = false;
            message.setForeground(theme.softText());
            message.setText(what);
        }
    }

    private void showError(String text) {
        isErrorMessage = true;
        message.setForeground(theme.error());
        message.setText(text);
    }

    private void updateWindowTitle() {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof JFrame) {
            String name = currentFile != null ? currentFile.getName() : "Untitled";
            String prefix = dirty ? "\u25CF " : "";
            ((JFrame) w).setTitle(prefix + name + " - " + APP_TITLE);
        }
    }

    private void updateStatus() {
        Editor ed = session.editor();
        int selChars = canvas.selectedCharCount();
        String posText = "Ln " + (ed.cursorLine() + 1) + ", Col " + (ed.cursorColumn() + 1);
        if (selChars > 0) {
            posText += " (" + selChars + " sel)";
        }
        position.setText(posText);
        stats.setText(
                ed.lineCount() + " lines \u00B7 " + ed.wordCount() + " words \u00B7 " + ed.charCount() + " chars");
        zoomLabel.setText(canvas.zoomPercent() + "%");

        History h = session.history();
        String hs, info;
        boolean canUndo = false, canRedo = false;
        try {
            if (h == null) {
                throw new IllegalStateException(session.lastError());
            }
            Version c = h.current();
            canUndo = h.canUndo();
            canRedo = h.canRedo();
            hs = "v" + c.id() + " (depth " + h.depth(c) + ") \u00B7 " + h.size() + "/" + h.limit();
            info = "Current: v" + c.id() + "  " + (c.edit() == null ? "first version" : c.edit().describe())
                    + (canRedo ? "   |   redo possible" : "");
        } catch (RuntimeException e) {
            hs = "v?";
            info = "<html><font color='" + theme.errorHex() + "'>"
                    + (e instanceof IllegalStateException ? e.getMessage() : describe(e))
                    + "</font></html>";
        }
        undoButton.setEnabled(canUndo);
        redoButton.setEnabled(canRedo);
        historyStats.setText(hs);
        historyInfo.setText(info);
    }

    private void updateBookmarks() {
        bookmarkModel.clear();
        Editor ed = session.editor();
        bookmarkNames = ed.bookmarkNames();
        for (String name : bookmarkNames) {
            bookmarkModel.addElement(name);
        }
    }

    private final class BookmarkRenderer extends JPanel implements ListCellRenderer<String> {
        private static final long serialVersionUID = 1L;
        private final JLabel nameLabel = new JLabel();
        private final JLabel lineLabel = new JLabel();

        BookmarkRenderer() {
            super(new BorderLayout(8, 0));
            setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            nameLabel.setFont(Theme.uiFont(Font.PLAIN, 15f));
            lineLabel.setFont(Theme.monoFont(Font.PLAIN, 14.5f));
            add(nameLabel, BorderLayout.CENTER);
            add(lineLabel, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value, int index,
                boolean isSelected, boolean cellHasFocus) {
            setBackground(isSelected ? theme.selectionBg() : theme.listBg());
            nameLabel.setForeground(isSelected ? theme.selectionFg() : theme.text());
            int line = session.editor().bookmarkLine(value);
            nameLabel.setText("\u25C6  " + value);
            if (line >= 0) {
                lineLabel.setText("Ln " + (line + 1));
                lineLabel.setForeground(isSelected ? theme.selectionFg() : theme.softText());
            } else {
                lineLabel.setText("lost");
                lineLabel.setForeground(theme.error());
            }
            return this;
        }
    }

    public String statusMessage() {
        return message.getText();
    }

    public String statusText() {
        return position.getText() + " | " + stats.getText() + " | " + historyStats.getText();
    }
}
