package gui;

import ds.LinkedTree;
import ds.Position;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * "Tree lab": tries the student's LinkedTree<String> before it is used for the
 * history.
 * Click an item to select it; the buttons call addRoot / addChild / set /
 * remove and the traversals.
 */
class TreeLab extends JPanel {
    private static final long serialVersionUID = 1L;

    static final String[][] SAMPLE = { // {item, parent} - a table of contents
            { "Data Structures", null },
            { "Lists", "Data Structures" }, { "Trees", "Data Structures" }, { "Graphs", "Data Structures" },
            { "Array list", "Lists" }, { "Positional list", "Lists" },
            { "General trees", "Trees" }, { "Binary trees", "Trees" }, { "Traversals", "Trees" },
            { "Tree ADT", "General trees" }, { "Preorder", "Traversals" }, { "Postorder", "Traversals" },
            { "Breadth-first", "Traversals" }, { "Euler tour", "Traversals" },
    };

    private LinkedTree<String> tree;
    private Position<String> selected;
    private Theme theme = Theme.LIGHT;
    private final TreeDrawing<Position<String>> drawing;
    private final JPanel buttonsPanel = new JPanel(new GridLayout(2, 4, 4, 4));
    private final List<JButton> buttons = new ArrayList<>();
    private final JScrollPane scroll;
    private final JPanel south = new JPanel(new BorderLayout(0, 4));
    private final JLabel info = new JLabel(" ");
    private final JTextArea result = new JTextArea(3, 30);
    private final JScrollPane resultScroll;
    private boolean infoError;

    TreeLab() {
        super(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        drawing = new TreeDrawing<>(new TreeDrawing.Model<Position<String>>() {
            @Override
            public Position<String> root() {
                return tree.root();
            }

            @Override
            public Iterable<Position<String>> children(Position<String> p) {
                return tree.children(p);
            }

            @Override
            public String label(Position<String> p) {
                return p.getElement();
            }

            @Override
            public String tooltip(Position<String> p) {
                return p.getElement() + "   (depth " + tree.depth(p) + ", height " + tree.height(p)
                        + ", " + tree.numChildren(p) + " children)";
            }

            @Override
            public boolean isCurrent(Position<String> p) {
                return p == selected;
            }

            @Override
            public boolean isMarked(Position<String> p) {
                return p == selected;
            }

            @Override
            public String unavailable() {
                return tree == null ? "new LinkedTree() failed" : null;
            }
        }, false, p -> {
            selected = p;
            refresh("Selected \"" + p.getElement() + "\"");
        });

        buttonsPanel.add(button("Sample", this::sample));
        buttonsPanel.add(button("Add...", this::addItem));
        buttonsPanel.add(button("Rename...", this::rename));
        buttonsPanel.add(button("Remove", this::remove));
        buttonsPanel.add(button("Preorder", this::preorder));
        buttonsPanel.add(button("Postorder", this::postorder));
        buttonsPanel.add(button("Breadth-first", this::breadthFirst));
        buttonsPanel.add(button("Clear", this::clear));
        add(buttonsPanel, BorderLayout.NORTH);

        scroll = new JScrollPane(drawing);
        add(scroll, BorderLayout.CENTER);

        info.setFont(Theme.uiFont(Font.PLAIN, 14.5f));
        south.add(info, BorderLayout.NORTH);
        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.setFont(Theme.monoFont(Font.PLAIN, 14.5f));
        resultScroll = new JScrollPane(result);
        south.add(resultScroll, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        applyTheme();
        clear();
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setFocusable(false);
        b.addActionListener(e -> run(text, action));
        buttons.add(b);
        return b;
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        applyTheme();
    }

    private void applyTheme() {
        theme.stylePanel(this);
        theme.stylePanel(buttonsPanel);
        for (JButton b : buttons)
            theme.styleButton(b);
        drawing.setTheme(theme);
        theme.styleScrollPane(scroll, theme.canvasBg(), false);
        theme.stylePanel(south);
        info.setForeground(infoError ? theme.error() : theme.statusText());
        theme.styleTextArea(result);
        theme.styleScrollPane(resultScroll, theme.controlBg(), false);
        repaint();
    }

    /**
     * Runs an action; an exception is shown in red instead of closing the program.
     */
    void run(String what, Runnable action) {
        try {
            action.run();
            refresh(what);
        } catch (RuntimeException e) {
            refresh(null);
            infoError = true;
            info.setForeground(theme.error());
            info.setText(what + ": " + EditorView.describe(e));
        }
    }

    void clear() {
        try {
            tree = new LinkedTree<>();
        } catch (RuntimeException e) {
            tree = null;
        }
        selected = null;
        result.setText("");
        refresh("Empty tree. Press Sample, or Add... to make a root.");
    }

    void sample() {
        clear();
        java.util.Map<String, Position<String>> at = new java.util.HashMap<>();
        for (String[] row : SAMPLE) {
            at.put(row[0], row[1] == null ? tree.addRoot(row[0]) : tree.addChild(at.get(row[1]), row[0]));
        }
    }

    /** Adds a root (empty tree) or a last child of the selected item. */
    private void addItem() {
        String name = JOptionPane.showInputDialog(this, tree.isEmpty() ? "Root:" : "New child of the selected item:");
        if (name == null || name.trim().isEmpty())
            return;
        add(name.trim());
    }

    void add(String name) {
        if (tree.isEmpty()) {
            selected = tree.addRoot(name);
        } else if (selected == null) {
            throw new IllegalStateException("select an item first (click on it)");
        } else {
            selected = tree.addChild(selected, name);
        }
    }

    private void rename() {
        if (selected == null)
            throw new IllegalStateException("select an item first (click on it)");
        String name = JOptionPane.showInputDialog(this, "New name:", selected.getElement());
        if (name != null && !name.trim().isEmpty())
            tree.set(selected, name.trim());
    }

    void remove() {
        if (selected == null)
            throw new IllegalStateException("select an item first (click on it)");
        String name = tree.remove(selected);
        selected = null;
        result.setText("remove() returned \"" + name + "\"");
    }

    void select(String name) {
        for (Position<String> p : tree.positions())
            if (p.getElement().equals(name))
                selected = p;
        refresh("Selected \"" + name + "\"");
    }

    void preorder() {
        list("positions()", tree.positions());
    }

    void postorder() {
        list("postorder()", tree.postorder());
    }

    void breadthFirst() {
        list("breadthFirst()", tree.breadthFirst());
    }

    void list(String method, Iterable<Position<String>> walk) {
        StringBuilder sb = new StringBuilder(method + ": ");
        int n = 0;
        for (Position<String> p : walk) {
            sb.append(n++ == 0 ? "" : ", ").append(p.getElement());
        }
        result.setText(sb.toString());
    }

    private void refresh(String what) {
        drawing.modelChanged();
        if (what == null)
            return;
        infoError = false;
        info.setForeground(theme.statusText());
        try {
            String s = "size " + tree.size();
            if (!tree.isEmpty())
                s += ",  height " + tree.height(tree.root());
            if (selected != null && tree.contains(selected)) {
                s += "   |   \"" + selected.getElement() + "\": depth " + tree.depth(selected)
                        + ", " + tree.numChildren(selected) + " children" + (tree.isRoot(selected) ? ", root" : "");
            }
            info.setText(s + "   |   " + what);
        } catch (RuntimeException e) {
            infoError = true;
            info.setForeground(theme.error());
            info.setText(EditorView.describe(e));
        }
    }

    TreeDrawing<Position<String>> drawing() {
        return drawing;
    }

    String resultText() {
        return result.getText();
    }

    String infoText() {
        return info.getText();
    }
}
