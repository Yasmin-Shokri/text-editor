package gui;

import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Draws a hierarchy given by a Model: root(), children(t), label(t). The first
 * child of an item
 * continues in the same column; every other child starts a new column to the
 * right.
 * Only the Model is used, so it shows exactly what the student's classes
 * report.
 */
class TreeDrawing<T> extends JComponent implements Scrollable {
    private static final long serialVersionUID = 1L;

    /** What to draw. Any method may throw (for example "not implemented yet"). */
    interface Model<T> {
        /** Null if there is nothing to draw. */
        T root();

        Iterable<T> children(T t);

        String label(T t);

        String tooltip(T t);

        /** Drawn filled. */
        boolean isCurrent(T t);

        /** Drawn in the accent colour, with the line that leads to it. */
        boolean isMarked(T t);

        /** A message to show instead of the drawing, or null. */
        String unavailable();
    }

    static final int ROW = 34, R = 12, LEFT = 24, TOP = 22, BOX_H = 22;
    static final Color BG = new Color(0xFBFBF8);
    static final Color EDGE = new Color(0xB8C0CC);
    static final Color CIRCLE = new Color(0x5B6574);
    static final Color ACCENT = new Color(0x1F5FD6);
    static final Color FIRST = new Color(0x2E7D4F);

    private final Model<T> model;
    private final boolean circles; // true: small circles; false: boxes with text
    private Theme theme = Theme.LIGHT;
    private final Map<T, int[]> place = new IdentityHashMap<>(); // item -> {column, row}
    private final Map<T, T> parentOf = new IdentityHashMap<>();
    private final List<T> order = new ArrayList<>();
    private int columns, rows, col = 38, boxW = 0;
    private String error;

    TreeDrawing(Model<T> model, boolean circles, Consumer<T> onClick) {
        this.model = model;
        this.circles = circles;
        setOpaque(true);
        setBackground(theme.canvasBg());
        setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                T t = itemAt(e.getX(), e.getY());
                if (t != null)
                    onClick.accept(t);
            }
        });
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        setBackground(theme.canvasBg());
        repaint();
    }

    /** Recomputes the layout and scrolls to the current item. */
    void modelChanged() {
        place.clear();
        parentOf.clear();
        order.clear();
        columns = 1;
        rows = 1;
        error = null;
        T scrollTo = null;
        try {
            error = model.unavailable();
            if (error == null) {
                computeLayout();
                for (T t : order)
                    if (model.isCurrent(t))
                        scrollTo = t;
            }
        } catch (RuntimeException e) {
            error = EditorView.describe(e);
            place.clear();
            order.clear();
        }
        setPreferredSize(new Dimension(LEFT * 2 + columns * col, TOP * 2 + rows * ROW));
        revalidate();
        if (scrollTo != null) {
            int[] p = place.get(scrollTo);
            if (circles)
                scrollRectToVisible(new Rectangle(x(p) - 3 * col, y(p) - 3 * ROW, 6 * col, 5 * ROW));
            else
                scrollRectToVisible(new Rectangle(x(p) - boxW / 2, y(p) - ROW, boxW, 2 * ROW));
        }
        repaint();
    }

    /**
     * Visits every item with an explicit stack (the hierarchy can be thousands of
     * levels deep).
     */
    private void computeLayout() {
        T root = model.root();
        if (root == null)
            return;
        FontMetrics fm = getFontMetrics(getFont());
        ArrayDeque<Object[]> stack = new ArrayDeque<>(); // {item, column or -1 for a new one, row}
        stack.push(new Object[] { root, 0, 0 });
        int maxCol = 0, widest = 0;
        while (!stack.isEmpty()) {
            Object[] top = stack.pop();
            @SuppressWarnings("unchecked")
            T t = (T) top[0];
            int c = (Integer) top[1], row = (Integer) top[2];
            if (c < 0)
                c = ++maxCol;
            if (place.containsKey(t))
                throw new IllegalStateException("an item is reached twice: " + model.label(t));
            place.put(t, new int[] { c, row });
            order.add(t);
            rows = Math.max(rows, row + 1);
            if (!circles)
                widest = Math.max(widest, fm.stringWidth(model.label(t)));
            List<T> kids = new ArrayList<>();
            for (T k : model.children(t))
                kids.add(k);
            for (int k = kids.size() - 1; k >= 0; k--) {
                parentOf.put(kids.get(k), t);
                stack.push(new Object[] { kids.get(k), k == 0 ? c : -1, row + 1 });
            }
            if (order.size() > 200000)
                throw new IllegalStateException("too many items to draw");
        }
        columns = maxCol + 1;
        boxW = circles ? 2 * R : widest + 16;
        col = circles ? 38 : boxW + 10;
    }

    private int x(int[] p) {
        return LEFT + p[0] * col + col / 2;
    }

    private int y(int[] p) {
        return TOP + p[1] * ROW + ROW / 2;
    }

    private T itemAt(int px, int py) {
        for (T t : order) {
            int[] p = place.get(t);
            int dx = Math.abs(px - x(p)), dy = Math.abs(py - y(p));
            if (circles ? dx * dx + dy * dy <= (R + 3) * (R + 3) : dx <= boxW / 2 && dy <= BOX_H / 2)
                return t;
        }
        return null;
    }

    /**
     * Centre of a drawn item, or null (used by tests that click on the drawing).
     */
    Point centerOf(T t) {
        int[] p = place.get(t);
        return p == null ? null : new Point(x(p), y(p));
    }

    int drawnItems() {
        return order.size();
    }

    String error() {
        return error;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        T t = itemAt(e.getX(), e.getY());
        if (t == null)
            return null;
        try {
            return model.tooltip(t);
        } catch (RuntimeException ex) {
            return EditorView.describe(ex);
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Rectangle clip = g.getClipBounds() != null ? g.getClipBounds() : new Rectangle(0, 0, getWidth(), getHeight());
        g.setColor(theme.canvasBg());
        g.fill(clip);
        if (error != null) {
            g.setColor(theme.error());
            g.setFont(getFont().deriveFont(Font.BOLD, 13f));
            g.drawString("Cannot draw:", 12, 24);
            drawWrapped(g, error, 12, 44, Math.max(200, getParent() == null ? 300 : getParent().getWidth() - 24));
            return;
        }
        if (order.isEmpty()) {
            g.setColor(theme.treeNode());
            g.drawString("(empty)", 12, 24);
            return;
        }
        Map<T, Boolean> marked = new IdentityHashMap<>(), current = new IdentityHashMap<>();
        try {
            for (T t : order) {
                if (model.isMarked(t))
                    marked.put(t, Boolean.TRUE);
                if (model.isCurrent(t))
                    current.put(t, Boolean.TRUE);
            }
        } catch (RuntimeException e) {
            // draw without highlights
        }
        int half = circles ? R : BOX_H / 2;
        for (T t : order) { // lines
            T parent = parentOf.get(t);
            if (parent == null)
                continue;
            int[] p = place.get(t), q = place.get(parent);
            boolean hot = marked.containsKey(t);
            g.setColor(hot ? theme.treeAccent() : theme.treeEdge());
            g.setStroke(new BasicStroke(hot ? 3f : 1.6f));
            if (p[0] == q[0]) {
                g.drawLine(x(q), y(q), x(p), y(p));
            } else { // a new column: across, then down
                int mid = y(q) + half + (ROW - 2 * half) / 2;
                g.drawLine(x(q), y(q), x(q), mid);
                g.drawLine(x(q), mid, x(p), mid);
                g.drawLine(x(p), mid, x(p), y(p));
            }
        }
        g.setStroke(new BasicStroke(1.6f));
        g.setFont(circles ? getFont().deriveFont(10.5f) : getFont());
        FontMetrics fm = g.getFontMetrics();
        for (T t : order) { // items
            int[] p = place.get(t);
            int cx = x(p), cy = y(p);
            boolean cur = current.containsKey(t), hot = marked.containsKey(t), first = t == order.get(0);
            String label;
            try {
                label = model.label(t);
            } catch (RuntimeException e) {
                label = "?";
            }
            g.setColor(cur ? theme.treeAccentFill() : theme.treeNodeFill());
            if (circles)
                g.fillOval(cx - R, cy - R, 2 * R, 2 * R);
            else
                g.fillRoundRect(cx - boxW / 2, cy - BOX_H / 2, boxW, BOX_H, 10, 10);
            g.setColor(cur || hot ? theme.treeAccent() : (first ? theme.treeFirst() : theme.treeNode()));
            if (circles)
                g.drawOval(cx - R, cy - R, 2 * R, 2 * R);
            else
                g.drawRoundRect(cx - boxW / 2, cy - BOX_H / 2, boxW, BOX_H, 10, 10);
            g.setColor(cur ? Color.WHITE : (hot ? theme.treeAccent() : theme.treeNode()));
            g.drawString(label, cx - fm.stringWidth(label) / 2, cy + fm.getAscent() / 2 - 2);
        }
    }

    private void drawWrapped(Graphics2D g, String text, int x, int y, int width) {
        FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (fm.stringWidth(line + word) > width && line.length() > 0) {
                g.drawString(line.toString(), x, y);
                y += fm.getHeight();
                line.setLength(0);
            }
            line.append(word).append(' ');
        }
        g.drawString(line.toString(), x, y);
    }

    // ------------------------------------------------------------ Scrollable

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(280, 420);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? ROW : col;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? r.height - ROW : r.width - col;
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
