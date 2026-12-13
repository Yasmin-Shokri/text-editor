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
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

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
    private final TreeDrawing<Position<String>> drawing;
    private final JLabel info = new JLabel(" ");
    private final JTextArea result = new JTextArea(3, 30);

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

        JPanel buttons = new JPanel(new GridLayout(2, 4, 4, 4));
        buttons.add(button("Sample", this::sample));
        buttons.add(button("Add...", this::addItem));
        buttons.add(button("Rename...", this::rename));
        buttons.add(button("Remove", this::remove));
        buttons.add(button("Preorder", this::preorder));
        buttons.add(button("Postorder", this::postorder));
        buttons.add(button("Breadth-first", this::breadthFirst));
        buttons.add(button("Clear", this::clear));
        add(buttons, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(drawing);
        scroll.getViewport().setBackground(TreeDrawing.BG);
        add(scroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        info.setFont(info.getFont().deriveFont(Font.PLAIN, 12f));
        south.add(info, BorderLayout.NORTH);
        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        south.add(new JScrollPane(result), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        clear();
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setFocusable(false);
        b.addActionListener(e -> run(text, action));
        return b;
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
            info.setForeground(TextCanvas.ERROR);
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
        info.setForeground(new Color(0x3C4655));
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
            info.setForeground(TextCanvas.ERROR);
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
