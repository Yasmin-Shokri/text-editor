package ds;

import java.util.Iterator;

/**
 * General tree ADT (Goodrich, chapter 8). Do not change this file.
 * Methods that take a Position throw IllegalArgumentException if it is not a
 * valid position
 * of THIS tree (removed, from another tree, or null).
 */
public interface Tree<E> extends Iterable<E> {
    /** The root, or null if the tree is empty. */
    Position<E> root();

    /** The parent of p, or null if p is the root. */
    Position<E> parent(Position<E> p);

    /** The children of p, in order (the first child added comes first). */
    Iterable<Position<E>> children(Position<E> p);

    /** Number of children of p. */
    int numChildren(Position<E> p);

    /** True if p has at least one child. */
    boolean isInternal(Position<E> p);

    /** True if p has no children (a leaf). */
    boolean isExternal(Position<E> p);

    /** True if p is the root. */
    boolean isRoot(Position<E> p);

    /** Number of positions in the tree. */
    int size();

    /** True if the tree has no positions. */
    boolean isEmpty();

    /** Number of ancestors of p, not counting p: depth(root) == 0. */
    int depth(Position<E> p);

    /**
     * Height of the subtree rooted at p: 0 for a leaf, otherwise 1 + the largest
     * height of a child.
     */
    int height(Position<E> p);

    /** The elements in preorder. */
    @Override
    Iterator<E> iterator();

    /**
     * All positions in preorder: a position before its children, children in order.
     */
    Iterable<Position<E>> positions();

    /** All positions in postorder: a position after all its children. */
    Iterable<Position<E>> postorder();

    /**
     * All positions in breadth-first order: level by level, each level from left to
     * right.
     */
    Iterable<Position<E>> breadthFirst();
}
