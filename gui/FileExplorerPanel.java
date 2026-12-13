package gui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeWillExpandListener;
import javax.swing.plaf.basic.BasicTreeUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeCellRenderer;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.File;
import java.util.Arrays;
import java.util.function.Consumer;

/**
 * VS Code-style left sidebar file explorer with lazy directory loading,
 * custom Tokyo Night tree UI, file icons, and file/folder management.
 */
class FileExplorerPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private Theme theme = Theme.DARK;
    private File rootDir;
    private final Consumer<File> onOpenFile;
    private final JPanel headerPanel = new JPanel(new BorderLayout(4, 0));
    private final JLabel titleLabel = new JLabel("EXPLORER");
    private final JLabel folderLabel = new JLabel("");
    private final JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
    private final JButton openFolderBtn = new JButton();
    private final JButton newFileBtn = new JButton();
    private final JButton refreshBtn = new JButton();
    private final DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode();
    private final DefaultTreeModel treeModel = new DefaultTreeModel(rootNode);
    private final JTree tree = new JTree(treeModel);
    private final JScrollPane scroll = new JScrollPane(tree);
    private final JPopupMenu contextMenu = new JPopupMenu();
    private JMenuItem openCtxItem;
    private JMenuItem renameCtxItem;
    private int hoverRow = -1;

    FileExplorerPanel(File initialDir, Consumer<File> onOpenFile) {
        super(new BorderLayout(0, 0));
        this.onOpenFile = onOpenFile;
        setPreferredSize(new Dimension(290, 400));
        setMinimumSize(new Dimension(190, 200));

        openFolderBtn.setToolTipText("Open Folder...");
        openFolderBtn.setFocusable(false);
        openFolderBtn.addActionListener(e -> chooseFolder());

        newFileBtn.setToolTipText("New File...");
        newFileBtn.setFocusable(false);
        newFileBtn.addActionListener(e -> createNewFile());

        refreshBtn.setToolTipText("Refresh Explorer (F5)");
        refreshBtn.setFocusable(false);
        refreshBtn.addActionListener(e -> refresh());

        headerButtons.add(newFileBtn);
        headerButtons.add(openFolderBtn);
        headerButtons.add(refreshBtn);

        JPanel titleStack = new JPanel(new BorderLayout(0, 2));
        titleStack.setOpaque(false);
        titleStack.add(titleLabel, BorderLayout.NORTH);
        titleStack.add(folderLabel, BorderLayout.SOUTH);

        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 8, 8));
        headerPanel.add(titleStack, BorderLayout.CENTER);
        headerPanel.add(headerButtons, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        tree.setUI(new ThemedTreeUI());
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setRowHeight(30);
        tree.setBorder(BorderFactory.createEmptyBorder(4, 0, 8, 0));
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(new ExplorerCellRenderer());
        tree.addTreeWillExpandListener(new TreeWillExpandListener() {
            @Override
            public void treeWillExpand(TreeExpansionEvent event) {
                Object last = event.getPath().getLastPathComponent();
                if (last instanceof DefaultMutableTreeNode) {
                    loadChildren((DefaultMutableTreeNode) last);
                }
            }

            @Override
            public void treeWillCollapse(TreeExpansionEvent event) {
                // no-op
            }
        });

        tree.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int r = tree.getRowForLocation(e.getX(), e.getY());
                if (r != hoverRow) {
                    hoverRow = r;
                    tree.repaint();
                }
            }
        });

        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverRow != -1) {
                    hoverRow = -1;
                    tree.repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                int row = tree.getRowForLocation(e.getX(), e.getY());
                TreePath path = row >= 0 ? tree.getPathForRow(row) : null;
                if (path != null) {
                    tree.setSelectionPath(path);
                } else {
                    tree.clearSelection();
                }
                if (SwingUtilities.isRightMouseButton(e)) {
                    File sel = path != null ? selectedFile() : null;
                    openCtxItem.setVisible(sel != null && sel.isFile());
                    renameCtxItem.setVisible(sel != null && !sel.equals(rootDir));
                    contextMenu.show(tree, e.getX(), e.getY());
                    return;
                }
                if (e.getClickCount() == 2 && path != null) {
                    openSelected();
                }
            }
        });

        tree.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    TreePath path = tree.getSelectionPath();
                    File f = selectedFile();
                    if (f != null && f.isDirectory() && path != null) {
                        if (tree.isExpanded(path)) {
                            tree.collapsePath(path);
                        } else {
                            tree.expandPath(path);
                        }
                    } else {
                        openSelected();
                    }
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_F5) {
                    refresh();
                    e.consume();
                }
            }
        });

        initContextMenu();
        add(scroll, BorderLayout.CENTER);
        setRootDirectory(initialDir != null ? initialDir : new File("."));
        applyTheme();
    }

    private void initContextMenu() {
        openCtxItem = ctxItem("Open", this::openSelected);
        renameCtxItem = ctxItem("Rename...", this::renameSelected);
        contextMenu.add(openCtxItem);
        contextMenu.addSeparator();
        contextMenu.add(ctxItem("New File...", this::createNewFile));
        contextMenu.add(ctxItem("New Folder...", this::createNewFolder));
        contextMenu.add(renameCtxItem);
        contextMenu.addSeparator();
        contextMenu.add(ctxItem("Refresh", this::refresh));
        contextMenu.add(ctxItem("Open Folder...", this::chooseFolder));
    }

    private JMenuItem ctxItem(String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        return item;
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        applyTheme();
    }

    private void applyTheme() {
        theme.stylePanel(this);
        theme.stylePanel(headerPanel);
        theme.stylePanel(headerButtons);
        titleLabel.setFont(Theme.uiFont(Font.BOLD, 12.5f));
        titleLabel.setForeground(theme.softText());
        folderLabel.setFont(Theme.uiFont(Font.BOLD, 15f));
        folderLabel.setForeground(theme.text());

        theme.styleFlatButton(openFolderBtn);
        theme.styleFlatButton(newFileBtn);
        theme.styleFlatButton(refreshBtn);
        openFolderBtn.setIcon(theme.icon(Theme.IconType.OPEN, 16));
        newFileBtn.setIcon(theme.icon(Theme.IconType.NEW_FILE, 16));
        refreshBtn.setIcon(theme.icon(Theme.IconType.REDO, 16));

        tree.setOpaque(true);
        tree.setBackground(theme.panelBg());
        tree.setForeground(theme.text());
        tree.setFont(Theme.uiFont(Font.PLAIN, 15f));
        theme.styleScrollPane(scroll, theme.panelBg(), false);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, theme.border()));
        theme.stylePopupMenu(contextMenu);
        tree.repaint();
        repaint();
    }

    void focusTree() {
        if (tree.getSelectionCount() == 0 && tree.getRowCount() > 0) {
            tree.setSelectionRow(0);
        }
        tree.requestFocusInWindow();
    }

    boolean hasTreeFocus() {
        return tree.isFocusOwner();
    }

    File rootDirectory() {
        return rootDir;
    }

    void setRootDirectory(File dir) {
        try {
            this.rootDir = dir.getCanonicalFile();
        } catch (Exception e) {
            this.rootDir = dir.getAbsoluteFile();
        }
        folderLabel.setText(this.rootDir.getName().isEmpty() ? this.rootDir.getAbsolutePath() : this.rootDir.getName());
        folderLabel.setToolTipText(this.rootDir.getAbsolutePath());
        refresh();
    }

    void refresh() {
        rootNode.removeAllChildren();
        if (rootDir != null && rootDir.isDirectory()) {
            rootNode.setUserObject(new FileNode(rootDir));
            loadChildren(rootNode);
        }
        treeModel.reload();
    }

    private void loadChildren(DefaultMutableTreeNode parent) {
        Object obj = parent.getUserObject();
        if (!(obj instanceof FileNode)) {
            return;
        }
        FileNode node = (FileNode) obj;
        if (!node.file.isDirectory()) {
            return;
        }
        parent.removeAllChildren();
        File[] files = node.file.listFiles();
        if (files == null) {
            return;
        }
        Arrays.sort(files, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) {
                return a.isDirectory() ? -1 : 1;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        for (File f : files) {
            String name = f.getName();
            if (name.equals(".git") || name.equals("out") || name.equals(".DS_Store")) {
                continue;
            }
            DefaultMutableTreeNode child = new DefaultMutableTreeNode(new FileNode(f));
            if (f.isDirectory()) {
                child.add(new DefaultMutableTreeNode("Loading..."));
            }
            parent.add(child);
        }
        treeModel.nodeStructureChanged(parent);
    }

    private File selectedDirectory() {
        TreePath path = tree.getSelectionPath();
        if (path != null) {
            Object obj = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
            if (obj instanceof FileNode) {
                File f = ((FileNode) obj).file;
                return f.isDirectory() ? f : f.getParentFile();
            }
        }
        return rootDir;
    }

    private File selectedFile() {
        TreePath path = tree.getSelectionPath();
        if (path != null) {
            Object obj = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
            if (obj instanceof FileNode) {
                return ((FileNode) obj).file;
            }
        }
        return null;
    }

    private void openSelected() {
        File f = selectedFile();
        if (f != null && f.isFile()) {
            onOpenFile.accept(f);
        }
    }

    void chooseFolder() {
        File chosen = ThemedDialog.chooseFile(this, theme, ThemedDialog.FileMode.OPEN_FOLDER, rootDir, null);
        if (chosen != null && chosen.isDirectory()) {
            setRootDirectory(chosen);
        }
    }

    private void createNewFile() {
        File dir = selectedDirectory();
        if (dir == null)
            return;
        String name = ThemedDialog.prompt(this, theme, "New File", "File name in " + dir.getName() + ":", "");
        if (name == null || name.trim().isEmpty())
            return;
        File target = new File(dir, name.trim());
        try {
            if (!target.exists() && target.createNewFile()) {
                refresh();
                onOpenFile.accept(target);
            }
        } catch (Exception ignored) {
            // ignore
        }
    }

    private void createNewFolder() {
        File dir = selectedDirectory();
        if (dir == null)
            return;
        String name = ThemedDialog.prompt(this, theme, "New Folder", "Folder name in " + dir.getName() + ":", "");
        if (name == null || name.trim().isEmpty())
            return;
        File target = new File(dir, name.trim());
        if (!target.exists() && target.mkdirs()) {
            refresh();
        }
    }

    private void renameSelected() {
        File f = selectedFile();
        if (f == null || f.equals(rootDir))
            return;
        String name = ThemedDialog.prompt(this, theme, "Rename", "New name:", f.getName());
        if (name == null || name.trim().isEmpty() || name.trim().equals(f.getName()))
            return;
        File target = new File(f.getParentFile(), name.trim());
        if (f.renameTo(target)) {
            refresh();
        }
    }

    private static final class FileNode {
        final File file;

        FileNode(File file) {
            this.file = file;
        }

        @Override
        public String toString() {
            return file.getName();
        }
    }

    private final class ThemedTreeUI extends BasicTreeUI {
        @Override
        protected void installDefaults() {
            super.installDefaults();
            setLeftChildIndent(10);
            setRightChildIndent(10);
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            g.setColor(theme.panelBg());
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
            super.paint(g, c);
        }

        @Override
        protected void paintRow(Graphics g, Rectangle clipBounds, Insets insets, Rectangle bounds,
                TreePath path, int row, boolean isExpanded, boolean hasBeenExpanded, boolean isLeaf) {
            boolean selected = tree.isRowSelected(row);
            if (selected || row == hoverRow) {
                g.setColor(selected ? theme.selectionBg() : theme.controlHoverBg());
                g.fillRect(0, bounds.y, tree.getWidth(), bounds.height);
            }
            super.paintRow(g, clipBounds, insets, bounds, path, row, isExpanded, hasBeenExpanded, isLeaf);
            if (!isLeaf) {
                drawChevron(g, bounds, isExpanded);
            }
        }

        @Override
        protected void paintExpandControl(Graphics g, Rectangle clipBounds, Insets insets, Rectangle bounds,
                TreePath path, int row, boolean isExpanded, boolean hasBeenExpanded, boolean isLeaf) {
            if (!isLeaf) {
                drawChevron(g, bounds, isExpanded);
            }
        }

        private void drawChevron(Graphics g, Rectangle bounds, boolean isExpanded) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(theme.softText());
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = bounds.x - 10;
            int cy = bounds.y + bounds.height / 2;
            if (isExpanded) {
                g2.drawPolyline(new int[] { cx - 4, cx, cx + 4 }, new int[] { cy - 2, cy + 2, cy - 2 }, 3);
            } else {
                g2.drawPolyline(new int[] { cx - 2, cx + 2, cx - 2 }, new int[] { cy - 4, cy, cy + 4 }, 3);
            }
            g2.dispose();
        }

        @Override
        protected void paintHorizontalLine(Graphics g, JComponent c, int y, int left, int right) {
            // clean VS Code look without dotted tree lines
        }

        @Override
        protected void paintVerticalLine(Graphics g, JComponent c, int x, int top, int bottom) {
            // clean VS Code look without dotted tree lines
        }
    }

    private final class ExplorerCellRenderer extends JPanel implements TreeCellRenderer {
        private static final long serialVersionUID = 1L;
        private final JLabel label = new JLabel();

        ExplorerCellRenderer() {
            super(new BorderLayout());
            setOpaque(false);
            label.setOpaque(false);
            label.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 8));
            add(label, BorderLayout.CENTER);
        }

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel,
                boolean expanded, boolean leaf, int row, boolean hasFocus) {
            label.setFont(Theme.uiFont(Font.PLAIN, 15f));
            label.setForeground(sel ? theme.selectionFg() : theme.text());
            if (value instanceof DefaultMutableTreeNode) {
                Object obj = ((DefaultMutableTreeNode) value).getUserObject();
                if (obj instanceof FileNode) {
                    File f = ((FileNode) obj).file;
                    label.setText(f.getName());
                    label.setIcon(new FileIcon(f, expanded));
                    label.setIconTextGap(7);
                } else {
                    label.setText(String.valueOf(obj));
                    label.setIcon(null);
                }
            }
            return this;
        }
    }

    private final class FileIcon implements Icon {
        private final File file;
        private final boolean expanded;

        FileIcon(File file, boolean expanded) {
            this.file = file;
            this.expanded = expanded;
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            if (file.isDirectory()) {
                g.setColor(theme.treeAccent());
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawRoundRect(1, 3, 13, 10, 2, 2);
                g.drawLine(2, 5, 6, 5);
                g.drawLine(6, 5, 8, 3);
                if (expanded) {
                    g.setColor(new Color(theme.treeAccent().getRed(), theme.treeAccent().getGreen(),
                            theme.treeAccent().getBlue(), 65));
                    g.fillRoundRect(2, 5, 11, 7, 2, 2);
                }
            } else {
                SyntaxHighlighter.Language lang = SyntaxHighlighter.Language.fromFileName(file.getName());
                Color badge = theme.softText();
                switch (lang) {
                    case JAVA:
                        badge = theme.synNumber();
                        break;
                    case PYTHON:
                        badge = theme.synFunction();
                        break;
                    case C_CPP:
                        badge = theme.synType();
                        break;
                    case JS_TS:
                        badge = theme.synAnnotation();
                        break;
                    case JSON:
                        badge = theme.synString();
                        break;
                    case MARKUP:
                        badge = theme.synKeyword();
                        break;
                    default:
                        break;
                }
                g.setColor(badge);
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawRoundRect(3, 1, 10, 13, 2, 2);
                g.drawLine(6, 5, 10, 5);
                g.drawLine(6, 8, 10, 8);
                g.drawLine(6, 11, 8, 11);
            }
            g.dispose();
        }
    }
}
