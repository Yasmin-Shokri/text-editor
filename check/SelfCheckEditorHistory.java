package check;

import ds.LinkedTree;
import ds.Position;
import ds.Tree;
import editor.Editor;
import editor.TextEditor;
import history.Edit;
import history.History;
import history.Version;
import history.VersionHistory;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Self-check for the assignment. Run it (Run > "Self Check") and read the
 * report.
 * [PASS] the test passed
 * [FAIL] the test failed; the reason is printed
 * Part H is optional: its failures are reported as [ -- ] and do not count.
 */
public class SelfCheckEditorHistory {

    private interface Test {
        void run() throws Exception;
    }

    private static final String[] TITLES = {
            "Part A  general tree", "Part C  recording", "Part D  undo and redo",
            "Part E  going to any version", "Part F  the limit", "Part H  optional (extra)" };
    private static final int[] passed = new int[6];
    private static final int[] total = new int[6];
    private static int part;

    public static void main(String[] args) {
        partTree();
        partRecording();
        partUndoRedo();
        partGoTo();
        partLimit();
        partOptional();
        System.out.println();
        System.out.println("================ summary ================");
        for (int k = 0; k < TITLES.length; k++) {
            System.out.printf("%-32s %2d / %2d%n", TITLES[k], passed[k], total[k]);
        }
    }

    // ================================================================ a small test
    // bench

    /**
     * An editor and a history; every edit is applied, recorded and its text
     * remembered.
     */
    private static class Bench {
        final Editor ed = new TextEditor();
        final History h = new VersionHistory();
        final Map<Version, String> text = new IdentityHashMap<>();

        Bench() {
            text.put(h.first(), ed.getText());
        }

        Bench(String start) {
            ed.setText(start);
            text.put(h.first(), ed.getText());
        }

        Version apply(Edit e) {
            e.apply(ed);
            Version v = h.record(e);
            text.put(v, ed.getText());
            return v;
        }

        /** Types s at the end of the document. */
        Version add(String s) {
            int last = ed.lineCount() - 1;
            return apply(Edit.insert(last, ed.lineLength(last), s));
        }

        String now() {
            return ed.getText();
        }

        void sameText(Version v, String when) {
            eq(text.get(v), now(), "text " + when + " (expected the text of v" + v.id() + ")");
        }
    }

    private static String ids(Iterable<Version> vs) {
        StringBuilder sb = new StringBuilder("[");
        for (Version v : vs)
            sb.append(sb.length() == 1 ? "" : ", ").append(v.id());
        return sb.append("]").toString();
    }

    // ================================================================ Part A:
    // general tree

    /**
     * The sample tree (a table of contents):
     * Book
     * +-- Lists (+-- Arrays, +-- Linked)
     * +-- Trees (+-- General (+-- ADT), +-- Binary, +-- Traversals)
     * +-- Graphs
     */
    private static Map<String, Position<String>> sample(LinkedTree<String> t) {
        Map<String, Position<String>> at = new java.util.HashMap<>();
        at.put("Book", t.addRoot("Book"));
        for (String s : new String[] { "Lists", "Trees", "Graphs" })
            at.put(s, t.addChild(at.get("Book"), s));
        at.put("Arrays", t.addChild(at.get("Lists"), "Arrays"));
        at.put("Linked", t.addChild(at.get("Lists"), "Linked"));
        for (String s : new String[] { "General", "Binary", "Traversals" })
            at.put(s, t.addChild(at.get("Trees"), s));
        at.put("ADT", t.addChild(at.get("General"), "ADT"));
        return at;
    }

    private static String names(Iterable<Position<String>> ps) {
        StringBuilder sb = new StringBuilder();
        for (Position<String> p : ps)
            sb.append(sb.length() == 0 ? "" : " ").append(p.getElement());
        return sb.toString();
    }

    private static void partTree() {
        header(0);
        test("an empty tree, and addRoot", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            check(t.isEmpty() && t.size() == 0 && t.root() == null, "a new tree must be empty with root() == null");
            Position<String> r = t.addRoot("R");
            check(t.root() == r && t.isRoot(r) && t.parent(r) == null, "root(), isRoot(), parent(root)");
            eq(1, t.size(), "size()");
            throwsEx(IllegalStateException.class, () -> t.addRoot("again"), "addRoot on a tree that has a root");
        });
        test("parent, children in order, numChildren, internal/external", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            Map<String, Position<String>> at = sample(t);
            eq(10, t.size(), "size()");
            eq("Lists Trees Graphs", names(t.children(at.get("Book"))), "children(Book)");
            eq("General Binary Traversals", names(t.children(at.get("Trees"))), "children(Trees)");
            eq(3, t.numChildren(at.get("Trees")), "numChildren(Trees)");
            check(t.parent(at.get("ADT")) == at.get("General"), "parent(ADT)");
            check(t.isInternal(at.get("Lists")) && t.isExternal(at.get("Graphs")),
                    "isInternal(Lists), isExternal(Graphs)");
            check(!t.isRoot(at.get("Trees")), "isRoot(Trees) must be false");
            eq("", names(t.children(at.get("Graphs"))), "children of a leaf");
        });
        test("depth and height", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            Map<String, Position<String>> at = sample(t);
            eq(0, t.depth(at.get("Book")), "depth(Book)");
            eq(3, t.depth(at.get("ADT")), "depth(ADT)");
            eq(3, t.height(at.get("Book")), "height(Book)");
            eq(2, t.height(at.get("Trees")), "height(Trees)");
            eq(0, t.height(at.get("Graphs")), "height of a leaf");
        });
        test("preorder: positions() and iterator()", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            sample(t);
            eq("Book Lists Arrays Linked Trees General ADT Binary Traversals Graphs", names(t.positions()),
                    "positions()");
            StringBuilder sb = new StringBuilder();
            for (String s : t)
                sb.append(sb.length() == 0 ? "" : " ").append(s);
            eq("Book Lists Arrays Linked Trees General ADT Binary Traversals Graphs", sb.toString(),
                    "for-each over the tree");
            eq("", names(new LinkedTree<String>().positions()), "positions() of an empty tree");
        });
        test("postorder", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            sample(t);
            eq("Arrays Linked Lists ADT General Binary Traversals Trees Graphs Book", names(t.postorder()),
                    "postorder()");
        });
        test("breadth-first", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            sample(t);
            eq("Book Lists Trees Graphs Arrays Linked General Binary Traversals ADT", names(t.breadthFirst()),
                    "breadthFirst()");
        });
        test("set returns the old element", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            Map<String, Position<String>> at = sample(t);
            eq("Graphs", t.set(at.get("Graphs"), "Graphs!"), "set() return value");
            eq("Graphs!", at.get("Graphs").getElement(), "element after set()");
        });
        test("remove: a leaf, a position with one child, the root", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            Map<String, Position<String>> at = sample(t);
            eq("Graphs", t.remove(at.get("Graphs")), "remove(leaf) return value");
            eq("Lists Trees", names(t.children(at.get("Book"))), "children(Book) after removing a leaf");
            t.remove(at.get("General")); // ADT takes General's place
            eq("ADT Binary Traversals", names(t.children(at.get("Trees"))),
                    "the child takes the removed position's place");
            check(t.parent(at.get("ADT")) == at.get("Trees"), "parent of the moved child");
            eq(2, t.depth(at.get("ADT")), "depth of the moved child");
            throwsEx(IllegalArgumentException.class, () -> t.remove(at.get("Trees")),
                    "remove(position with 3 children)");
            eq(8, t.size(), "size()");
            LinkedTree<String> chain = new LinkedTree<>();
            Position<String> a = chain.addRoot("a");
            Position<String> b = chain.addChild(a, "b");
            chain.addChild(b, "c");
            chain.remove(a);
            check(chain.root() == b && chain.parent(b) == null,
                    "after removing a root with one child, the child is the root");
            eq("b c", names(chain.positions()), "positions() after removing the root");
            chain.remove(chain.root());
            chain.remove(chain.root());
            check(chain.isEmpty() && chain.root() == null, "removing the last position empties the tree");
        });
        test("removed positions and positions of other trees are rejected", () -> {
            LinkedTree<String> t = new LinkedTree<>();
            Map<String, Position<String>> at = sample(t);
            Position<String> g = at.get("Graphs");
            t.remove(g);
            check(!t.contains(g), "contains(removed) must be false");
            throwsEx(IllegalStateException.class, g::getElement, "getElement() of a removed position");
            throwsEx(IllegalArgumentException.class, () -> t.parent(g), "parent(removed)");
            throwsEx(IllegalArgumentException.class, () -> t.addChild(g, "x"), "addChild(removed, ...)");
            LinkedTree<String> other = new LinkedTree<>();
            Position<String> o = other.addRoot("other");
            check(!t.contains(o), "contains(position of another tree) must be false");
            throwsEx(IllegalArgumentException.class, () -> t.children(o), "children(position of another tree)");
            throwsEx(IllegalArgumentException.class, () -> t.depth(null), "depth(null)");
        });
        test("a tree 100 000 levels deep (no recursion)", () -> {
            LinkedTree<Integer> t = new LinkedTree<>();
            Position<Integer> p = t.addRoot(0);
            Position<Integer> top = p;
            for (int i = 1; i < 100000; i++)
                p = t.addChild(p, i);
            t.addChild(top, -1); // a second child of the root
            eq(99999, t.depth(p), "depth of the deepest position");
            eq(99999, t.height(top), "height(root)");
            int n = 0, last = -2;
            for (Position<Integer> q : t.positions()) {
                n++;
                last = q.getElement();
            }
            eq(100001, n, "number of positions in preorder");
            eq(-1, last, "last position in preorder");
            n = 0;
            for (Position<Integer> q : t.postorder()) {
                n++;
                last = q.getElement();
            }
            eq(100001, n, "number of positions in postorder");
            eq(0, last, "last position in postorder (the root)");
            n = 0;
            for (Position<Integer> q : t.breadthFirst())
                n++;
            eq(100001, n, "number of positions in breadth-first order");
        });
    }

    // ================================================================ Part C:
    // recording

    private static void partRecording() {
        header(1);
        test("VersionHistory keeps its versions in a LinkedTree", () -> {
            boolean found = false;
            for (java.lang.reflect.Field f : VersionHistory.class.getDeclaredFields()) {
                if (Tree.class.isAssignableFrom(f.getType()))
                    found = true;
            }
            check(found, "VersionHistory must have a field whose type is LinkedTree (or Tree)");
            new VersionHistory().first();
        });
        test("a new history has exactly one version", () -> {
            History h = new VersionHistory();
            Version f = h.first();
            eq(1, h.size(), "size()");
            check(h.current() == f, "current() must be first()");
            check(h.base(f) == null, "base(first()) must be null");
            check(f.edit() == null, "first().edit() must be null");
            eq(1, f.id(), "first().id()");
            eq(0, h.depth(f), "depth(first())");
            eq(0, h.branchCount(f), "branchCount(first())");
            check(!h.canUndo() && !h.canRedo(), "canUndo()/canRedo() must be false");
            eq("[1]", ids(h.byTime()), "byTime()");
            eq(1000, h.limit(), "limit()");
        });
        test("record makes a new current version from the current one", () -> {
            Bench b = new Bench();
            Version v2 = b.add("hello ");
            Version v3 = b.add("world");
            History h = b.h;
            eq(2, v2.id(), "id of the 2nd version");
            eq(3, v3.id(), "id of the 3rd version");
            check(h.current() == v3, "current() after two records");
            check(h.base(v3) == v2 && h.base(v2) == h.first(), "base() chain");
            eq(2, h.depth(v3), "depth(v3)");
            eq("[2]", ids(h.branches(h.first())), "branches(first())");
            eq("[1, 2, 3]", ids(h.byTime()), "byTime()");
            eq(3, h.size(), "size()");
            check(v3.edit() != null && v3.edit().text().equals("world"), "edit() must return the recorded edit");
            check(h.canUndo() && !h.canRedo(), "canUndo() true, canRedo() false");
        });
        test("versions of another history, and null, are rejected", () -> {
            History h1 = new VersionHistory();
            History h2 = new VersionHistory();
            throwsEx(IllegalArgumentException.class, () -> h1.base(h2.first()), "base(version of another history)");
            throwsEx(IllegalArgumentException.class, () -> h1.base(null), "base(null)");
            throwsEx(IllegalArgumentException.class, () -> h1.branches(h2.first()),
                    "branches(version of another history)");
            throwsEx(IllegalArgumentException.class, () -> h1.depth(null), "depth(null)");
        });
        test("byTime() keeps the order of creation", () -> {
            Bench b = new Bench();
            b.add("a");
            b.add("b");
            b.h.undo(b.ed);
            b.add("c");
            b.h.undo(b.ed);
            b.h.undo(b.ed);
            b.add("d");
            eq("[1, 2, 3, 4, 5]", ids(b.h.byTime()), "byTime()");
            eq(5, b.h.size(), "size()");
        });
    }

    // ================================================================ Part C: undo
    // and redo

    private static void partUndoRedo() {
        header(2);
        test("undo reverts the text and moves to the base", () -> {
            Bench b = new Bench("x");
            Version v2 = b.add("yz");
            Version v3 = b.apply(Edit.delete(0, 0, "x"));
            b.h.undo(b.ed);
            check(b.h.current() == v2, "current() after undo");
            b.sameText(v2, "after one undo");
            b.h.undo(b.ed);
            check(b.h.current() == b.h.first(), "current() after two undos");
            b.sameText(b.h.first(), "after two undos");
            b.h.undo(b.ed);
            check(b.h.current() == b.h.first(), "undo at the first version must do nothing");
            b.h.redo(b.ed);
            b.h.redo(b.ed);
            check(b.h.current() == v3, "current() after two redos");
            b.sameText(v3, "after two redos");
            b.h.redo(b.ed);
            check(b.h.current() == v3, "redo with no branch must do nothing");
        });
        test("a change after undo makes a new branch (nothing is lost)", () -> {
            Bench b = new Bench();
            Version v2 = b.add("cat");
            b.h.undo(b.ed);
            Version v3 = b.add("dog");
            eq("[2, 3]", ids(b.h.branches(b.h.first())), "branches(first())");
            eq(2, b.h.branchCount(b.h.first()), "branchCount(first())");
            eq(3, v3.id(), "id of the new branch");
            check(b.h.base(v2) == b.h.first() && b.h.base(v3) == b.h.first(), "both branches have the same base");
            b.sameText(v3, "on the new branch");
        });
        test("redo follows the branch we came back from", () -> {
            Bench b = new Bench();
            Version v2 = b.add("cat");
            b.h.undo(b.ed);
            Version v3 = b.add("dog");
            b.h.undo(b.ed);
            b.h.redo(b.ed);
            check(b.h.current() == v3, "redo after coming back from v3 must go to v3");
            b.h.goTo(v2, b.ed);
            b.h.undo(b.ed);
            b.h.redo(b.ed);
            check(b.h.current() == v2, "redo after coming back from v2 must go to v2");
            b.sameText(v2, "after redo");
        });
        test("a long run of undo and redo restores every text", () -> {
            Bench b = new Bench("start");
            List<Version> made = new ArrayList<>();
            made.add(b.h.first());
            for (int i = 0; i < 12; i++) {
                if (i % 4 == 3)
                    made.add(b.apply(Edit.delete(0, 0, b.ed.lineText(0).substring(0, 1))));
                else if (i % 4 == 1)
                    made.add(b.add("\nline" + i));
                else
                    made.add(b.add(" w" + i));
            }
            for (int i = made.size() - 2; i >= 0; i--) {
                b.h.undo(b.ed);
                b.sameText(made.get(i), "after undo back to v" + made.get(i).id());
            }
            for (int i = 1; i < made.size(); i++) {
                b.h.redo(b.ed);
                b.sameText(made.get(i), "after redo to v" + made.get(i).id());
            }
        });
    }

    // ================================================================ Part D:
    // going to any version

    private static void partGoTo() {
        header(3);
        test("commonBase in different shapes", () -> {
            Bench b = new Bench();
            Version v2 = b.add("a");
            Version v3 = b.add("b");
            Version v4 = b.add("c");
            b.h.goTo(v2, b.ed);
            Version v5 = b.add("d");
            b.h.goTo(b.h.first(), b.ed);
            Version v6 = b.add("e");
            History h = b.h;
            check(h.commonBase(v4, v4) == v4, "commonBase(v, v) must be v");
            check(h.commonBase(v2, v4) == v2 && h.commonBase(v4, v2) == v2,
                    "commonBase of a version and an older one on its way");
            check(h.commonBase(v4, v5) == v2 && h.commonBase(v5, v4) == v2, "commonBase(v4, v5) must be v2");
            check(h.commonBase(v3, v6) == h.first(), "commonBase(v3, v6) must be first()");
            check(h.commonBase(h.first(), v5) == h.first(), "commonBase(first(), v5)");
        });
        test("goTo loads the text of any version", () -> {
            Bench b = new Bench("base\n");
            Version v2 = b.add("one ");
            Version v3 = b.add("two ");
            b.h.goTo(v2, b.ed);
            Version v4 = b.add("deux ");
            b.h.goTo(b.h.first(), b.ed);
            Version v5 = b.apply(Edit.delete(0, 0, "base"));
            for (Version v : new Version[] { v3, v5, v4, v2, b.h.first(), v3, v3 }) {
                b.h.goTo(v, b.ed);
                check(b.h.current() == v, "current() after goTo(v" + v.id() + ")");
                b.sameText(v, "after goTo(v" + v.id() + ")");
            }
            eq(5, b.h.size(), "goTo must not change size()");
        });
        test("after goTo, redo leads back along the same way", () -> {
            Bench b = new Bench();
            b.add("a");
            Version v3 = b.add("b");
            b.h.undo(b.ed);
            b.h.undo(b.ed);
            Version v4 = b.add("x");
            Version v5 = b.add("y");
            b.h.goTo(v3, b.ed);
            b.h.goTo(b.h.first(), b.ed);
            b.h.redo(b.ed);
            b.h.redo(b.ed);
            check(b.h.current() == v3,
                    "two redos after goTo(v3), goTo(first) must reach v3, not v" + b.h.current().id());
            b.h.goTo(v5, b.ed);
            b.h.goTo(b.h.first(), b.ed);
            b.h.redo(b.ed);
            check(b.h.current() == v4, "redo must follow the way to v5");
        });
        test("goTo of a version of another history is rejected", () -> {
            Bench b = new Bench();
            b.add("a");
            Version before = b.h.current();
            History other = new VersionHistory();
            throwsEx(IllegalArgumentException.class, () -> b.h.goTo(other.first(), b.ed),
                    "goTo(version of another history)");
            check(b.h.current() == before, "a rejected goTo must not move current()");
            b.sameText(before, "after a rejected goTo");
        });
        test("random walk: record, undo, redo and goTo (300 steps)", () -> {
            randomWalk(11, 300, 0);
        });
    }

    /** Random edits and moves; the text must always be the text of current(). */
    private static void randomWalk(long seed, int steps, int limit) {
        Random rnd = new Random(seed);
        Bench b = new Bench("seed text\nsecond line");
        if (limit > 0)
            b.h.setLimit(limit);
        for (int s = 0; s < steps; s++) {
            int op = rnd.nextInt(10);
            if (op < 5) {
                int line = rnd.nextInt(b.ed.lineCount());
                int len = b.ed.lineLength(line);
                int col = rnd.nextInt(len + 1);
                if (rnd.nextBoolean() || len == 0) {
                    String t = rnd.nextInt(6) == 0 ? "\n" : "w" + s + " ";
                    b.apply(Edit.insert(line, col, t));
                } else {
                    int n = 1 + rnd.nextInt(Math.min(3, len - Math.min(col, len - 1)));
                    if (col + n > len)
                        col = len - n;
                    b.apply(Edit.delete(line, col, b.ed.lineText(line).substring(col, col + n)));
                }
            } else if (op < 7) {
                b.h.undo(b.ed);
            } else if (op < 8) {
                b.h.redo(b.ed);
            } else {
                List<Version> all = new ArrayList<>();
                for (Version v : b.h.byTime())
                    all.add(v);
                b.h.goTo(all.get(rnd.nextInt(all.size())), b.ed);
            }
            b.sameText(b.h.current(), "at step " + s);
            if (limit > 0)
                check(b.h.size() <= limit, "size() " + b.h.size() + " is more than the limit at step " + s);
        }
        // every kept version must still be reachable with the right text
        for (Version v : b.h.byTime()) {
            b.h.goTo(v, b.ed);
            b.sameText(v, "after goTo(v" + v.id() + ") at the end");
            for (Version x : b.h.branches(v)) {
                check(b.h.base(x) == v, "v" + x.id() + " is a branch of v" + v.id() + " but its base differs");
                eq(b.h.depth(v) + 1, b.h.depth(x), "depth(v" + x.id() + ")");
            }
        }
    }

    // ================================================================ Part E: the
    // limit

    private static void partLimit() {
        header(4);
        test("setLimit checks its argument and keeps everything under the limit", () -> {
            Bench b = new Bench();
            throwsEx(IllegalArgumentException.class, () -> b.h.setLimit(1), "setLimit(1)");
            b.add("a");
            b.h.setLimit(5);
            eq(5, b.h.limit(), "limit()");
            eq(2, b.h.size(), "setLimit above size() must not remove anything");
        });
        test("a straight history drops its oldest versions", () -> {
            Bench b = new Bench();
            Version v1 = b.h.first();
            b.h.setLimit(3);
            Version v2 = b.add("a");
            b.add("b");
            Version v4 = b.add("c");
            Version v5 = b.add("d");
            Version v6 = b.add("e");
            eq(3, b.h.size(), "size()");
            check(b.h.first() == v4, "first() must be v4, not v" + b.h.first().id());
            check(v4.edit() == null, "the new first version must have edit() == null");
            check(b.h.base(v4) == null, "base(new first) must be null");
            eq(2, b.h.depth(v6), "depth(v6) after the old versions were removed");
            eq("[4, 5, 6]", ids(b.h.byTime()), "byTime()");
            throwsEx(IllegalArgumentException.class, () -> b.h.base(v1), "base(removed version)");
            throwsEx(IllegalArgumentException.class, () -> b.h.goTo(v2, b.ed), "goTo(removed version)");
            b.h.goTo(v4, b.ed);
            b.sameText(v4, "after goTo(new first)");
            b.h.undo(b.ed);
            check(b.h.current() == v4, "undo at the new first version must do nothing");
            b.h.goTo(v5, b.ed);
            b.sameText(v5, "after goTo(v5)");
        });
        test("the oldest removable version goes first", () -> {
            Bench b = new Bench();
            b.add("a"); // v2
            b.h.undo(b.ed);
            b.add("b"); // v3
            b.h.undo(b.ed);
            Version v4 = b.add("c"); // v4, current
            b.h.setLimit(3);
            eq("[1, 3, 4]", ids(b.h.byTime()), "byTime() after setLimit(3)");
            eq("[3, 4]", ids(b.h.branches(b.h.first())), "branches(first())");
            b.h.setLimit(2);
            eq("[1, 4]", ids(b.h.byTime()), "byTime() after setLimit(2)");
            check(b.h.current() == v4, "current() must not change");
        });
        test("the current version is never removed", () -> {
            Bench b = new Bench();
            Version v2 = b.add("a");
            b.h.undo(b.ed);
            b.add("b"); // v3
            b.h.goTo(v2, b.ed);
            b.h.setLimit(2);
            eq("[1, 2]", ids(b.h.byTime()), "byTime() after setLimit(2)");
            check(b.h.current() == v2, "current() must still be v2");
            b.sameText(v2, "after setLimit");
        });
        test("redo falls back to the newest branch when its branch was removed", () -> {
            Bench b = new Bench();
            Version v2 = b.add("a");
            b.h.undo(b.ed);
            b.add("b"); // v3
            b.h.undo(b.ed);
            Version v4 = b.add("c");
            b.h.goTo(v2, b.ed);
            b.h.undo(b.ed); // redo would go to v2 ...
            b.h.setLimit(3); // ... but v2 is removed now
            eq("[1, 3, 4]", ids(b.h.byTime()), "byTime()");
            b.h.redo(b.ed);
            check(b.h.current() == v4, "redo must go to the newest branch v4, not v" + b.h.current().id());
            b.sameText(v4, "after redo");
        });
        test("random walk with limit 7 (500 steps)", () -> {
            randomWalk(23, 500, 7);
        });
    }

    // ================================================================ Part F:
    // optional

    private static void partOptional() {
        header(5);
        test("describe() writes the history with parentheses", () -> {
            Bench b = new Bench();
            eq("1", b.h.describe(), "describe() of a new history");
            b.add("a"); // v2
            b.add("b"); // v3
            b.h.undo(b.ed);
            b.add("c"); // v4
            b.h.goTo(b.h.first(), b.ed);
            b.add("d"); // v5
            eq("1 (2 (3, 4), 5)", b.h.describe(), "describe()");
        });
        test("depth() in constant time, also after old versions are removed", () -> {
            Bench b = new Bench();
            b.h.setLimit(70000);
            for (int i = 0; i < 60000; i++)
                b.h.record(Edit.insert(0, 0, "x"));
            b.h.setLimit(30000);
            long start = System.nanoTime();
            long sum = 0;
            for (int i = 0; i < 60000; i++)
                sum += b.h.depth(b.h.current());
            double seconds = (System.nanoTime() - start) / 1e9;
            eq(29999L * 60000L, sum, "depth(current()) after removing old versions, summed");
            check(seconds < 1.0, String.format("60000 calls of depth() took %.1f s (more than 1 s)", seconds));
        });
    }

    // ================================================================ helpers

    private static void header(int p) {
        part = p;
        System.out.println();
        System.out.println("---- " + TITLES[p] + " ----");
    }

    private static void test(String name, Test t) {
        total[part]++;
        boolean optional = part == 5;
        try {
            t.run();
            passed[part]++;
            System.out.println("[PASS] " + name);
        } catch (UnsupportedOperationException e) {
            System.out.println("[TODO] " + name + "  -> not implemented: " + where(e));
        } catch (AssertionError e) {
            System.out.println((optional ? "[ -- ] " : "[FAIL] ") + name + "  -> " + e.getMessage());
        } catch (Throwable e) {
            System.out.println((optional ? "[ -- ] " : "[FAIL] ") + name + "  -> "
                    + e.getClass().getSimpleName() + ": " + e.getMessage() + "  at " + where(e));
        }
    }

    private static String where(Throwable e) {
        for (StackTraceElement s : e.getStackTrace()) {
            String c = s.getClassName();
            if (c.startsWith("history.VersionHistory") || c.startsWith("ds.LinkedTree")) {
                String simple = c.substring(c.lastIndexOf('.') + 1);
                return simple + "." + s.getMethodName() + "() line " + s.getLineNumber();
            }
        }
        return "?";
    }

    private static void check(boolean ok, String message) {
        if (!ok)
            throw new AssertionError(message);
    }

    private static void eq(Object expected, Object actual, String what) {
        boolean same = (expected == null) ? actual == null : expected.equals(actual);
        if (!same)
            throw new AssertionError(what + ": expected <" + expected + "> but got <" + actual + ">");
    }

    private static void throwsEx(Class<? extends Throwable> type, Runnable r, String what) {
        try {
            r.run();
        } catch (UnsupportedOperationException e) {
            throw e;
        } catch (Throwable e) {
            if (type.isInstance(e))
                return;
            throw new AssertionError(
                    what + ": expected " + type.getSimpleName() + " but got " + e.getClass().getSimpleName());
        }
        throw new AssertionError(what + ": expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
