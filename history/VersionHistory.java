package history;

import ds.DynamicArray;
import ds.LinkedTree;
import ds.Position;
import editor.Editor;

import java.util.Comparator;
import java.util.Iterator;

/**
 * Version history of a document (see the History interface for the exact
 * rules).
 * The versions must be kept in your ds.LinkedTree. You may also use
 * DynamicArray and
 * LinkedPositionalList; java.util collections are not allowed in this class.
 */
public class VersionHistory implements History {
    private class EditVersion implements Version {
        private int id;
        private Edit edit;
        private Position<EditVersion> pos;
        private EditVersion redoChild;
        private int depth;

        public EditVersion(int id, Edit edit) {
            this.id = id;
            this.edit = edit;
        }

        @Override
        public int id() {
            return this.id;
        }

        @Override
        public Edit edit() {
            return this.edit;
        }

        public void setEdit(Edit edit) {
            this.edit = edit;
        }

        public Position<EditVersion> pos() {
            return this.pos;
        }

        public void setPos(Position<EditVersion> p) {
            this.pos = p;
        }

        public EditVersion redoChild() {
            return this.redoChild;
        }

        public void setRedoChild(EditVersion v) {
            this.redoChild = v;
        }

        public int depth() {
            return this.depth;
        }

        public void setDepth(int d) {
            this.depth = d;
        }
    }

    private LinkedTree<EditVersion> tree;
    private EditVersion current;
    private int nextId = 0;
    private int limit = 1000;
    private int rootDepth = 0;

    public VersionHistory() {
        this.tree = new LinkedTree<>();
        EditVersion root = new EditVersion(++this.nextId, null);
        root.setPos(this.tree.addRoot(root));
        this.current = root;
    }

    // ------------------------------------------------------------ looking at the
    // history

    private EditVersion validate(Version v) {
        if (v == null || !(v instanceof EditVersion)) {
            throw new IllegalArgumentException("invalid version");
        }

        EditVersion edit = (EditVersion) v;

        if (edit.pos() == null || !this.tree.contains(edit.pos())) {
            throw new IllegalArgumentException("not a version of this history");
        }

        return edit;
    }

    @Override
    public Version first() {
        return this.tree.root().getElement();
    }

    @Override
    public Version current() {
        return this.current;
    }

    @Override
    public Version base(Version v) {
        EditVersion edit = this.validate(v);

        if (this.tree.isRoot(edit.pos())) {
            return null;
        }

        return this.tree.parent(edit.pos()).getElement();
    }

    @Override
    public Iterable<Version> branches(Version v) {
        final Position<EditVersion> p = this.validate(v).pos();
        return () -> {
            Iterator<Position<EditVersion>> it = this.tree.children(p).iterator();
            return new Iterator<Version>() {
                @Override
                public boolean hasNext() {
                    return it.hasNext();
                }

                @Override
                public Version next() {
                    return it.next().getElement();
                }
            };
        };
    }

    @Override
    public int branchCount(Version v) {
        return this.tree.numChildren(this.validate(v).pos());
    }

    @Override
    public Iterable<Version> byTime() {
        DynamicArray<Version> versions = new DynamicArray<>();
        for (Version v : this.tree) {
            versions.addLast(v);
        }
        versions.sort(Comparator.comparingInt(v -> v.id()));
        return versions;
    }

    @Override
    public int size() {
        return this.tree.size();
    }

    @Override
    public int depth(Version v) {
        return this.validate(v).depth() - this.rootDepth;
    }

    @Override
    public Version commonBase(Version a, Version b) {
        EditVersion ea = this.validate(a);
        EditVersion eb = this.validate(b);
        int da = ea.depth();
        int db = eb.depth();
        Position<EditVersion> pa = ea.pos();
        Position<EditVersion> pb = eb.pos();

        while (da > db) {
            pa = this.tree.parent(pa);
            da--;
        }

        while (db > da) {
            pb = this.tree.parent(pb);
            db--;
        }

        while (pa != pb) {
            pa = this.tree.parent(pa);
            pb = this.tree.parent(pb);
        }

        return pa.getElement();
    }

    // ------------------------------------------------------------ changing the
    // history

    @Override
    public Version record(Edit e) {
        EditVersion newVersion = new EditVersion(++nextId, e);
        newVersion.setPos(this.tree.addChild(this.current.pos(), newVersion));
        newVersion.setDepth(this.current.depth() + 1);
        this.current.setRedoChild(newVersion);
        this.current = newVersion;
        this.setLimit(this.limit);
        return newVersion;
    }

    @Override
    public boolean canUndo() {
        return !this.tree.isRoot(this.current.pos());
    }

    @Override
    public boolean canRedo() {
        return this.branchCount((this.current)) > 0;
    }

    @Override
    public void undo(Editor editor) {
        if (!this.canUndo()) {
            return;
        }

        EditVersion base = this.tree.parent(this.current.pos()).getElement();
        this.current.edit().revert(editor);
        base.setRedoChild(this.current);
        this.current = base;
    }

    @Override
    public void redo(Editor editor) {
        if (!this.canRedo()) {
            return;
        }

        EditVersion next = this.current.redoChild();
        next.edit().apply(editor);
        this.current = next;
    }

    @Override
    public void goTo(Version target, Editor editor) {
        Version base = this.commonBase(target, this.current);

        while (this.current != base) {
            this.undo(editor);
        }

        Position<EditVersion> p = this.validate(target).pos();
        while (p.getElement() != base) {
            Position<EditVersion> parent = this.tree.parent(p);
            parent.getElement().setRedoChild(p.getElement());
            p = parent;
        }

        while (this.current != target) {
            this.redo(editor);
        }
    }

    @Override
    public int limit() {
        return this.limit;
    }

    @Override
    public void setLimit(int k) {
        if (k < 2) {
            throw new IllegalArgumentException("k cannot be less than 2");
        }
        this.limit = k;

        while (this.tree.size() > k) {
            EditVersion removable = this.oldestRemovable();

            if (this.tree.isRoot(removable.pos())) {
                this.tree.children(removable.pos()).iterator().next().getElement().setEdit(null);
                this.rootDepth++;
            } else {
                EditVersion parent = this.tree.parent(removable.pos()).getElement();
                if (parent.redoChild() == removable) {
                    EditVersion last = null;
                    for (Position<EditVersion> child : this.tree.children(parent.pos())) {
                        if (child.getElement() != removable) {
                            last = child.getElement();
                        }
                    }
                    parent.setRedoChild(last);
                }
            }

            this.tree.remove(removable.pos());
            removable.setEdit(null);
            removable.setPos(null);
        }
    }

    private EditVersion oldestRemovable() {
        Position<EditVersion> root = this.tree.root();
        if (this.tree.numChildren(root) == 1 && root.getElement() != this.current) {
            return root.getElement();
        }

        EditVersion oldest = null;
        for (Position<EditVersion> p : this.tree.positions()) {
            EditVersion v = p.getElement();
            if (v != this.current && this.tree.isExternal(p) && (oldest == null || v.id() < oldest.id())) {
                oldest = v;
            }
        }
        return oldest;
    }

    // ------------------------------------------------------------ optional part

    @Override
    public String describe() {
        StringBuilder sb = new StringBuilder();
        int prev = -1;

        for (Position<EditVersion> p : tree.positions()) {
            int d = tree.depth(p);
            if (prev != -1) {
                if (d == prev + 1) {
                    sb.append(" (");
                } else {
                    for (int k = prev; k > d; k--) {
                        sb.append(')');
                    }
                    sb.append(", ");
                }
            }
            sb.append(p.getElement().id());
            prev = d;
        }

        for (int k = prev; k > 0; k--) {
            sb.append(')');
        }

        return sb.toString();
    }
}
