package ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * General tree on a linked structure (Goodrich 8.3.3).
 * <p>
 * Rules (checked by SelfCheck):
 * - addChild adds the new position as the LAST child of p; remove(p) is allowed
 * only if p has at most one child: that child takes p's place
 * (same place among p's siblings; if p was the root, the child becomes the
 * root);
 * otherwise IllegalArgumentException. A removed position is no longer valid.
 * - Time: root, parent, numChildren, isRoot, size, set, addRoot, addChild,
 * remove: O(1);
 * children(p): O(number of children); depth(p): O(depth);
 * height(p): O(size of the subtree); every traversal: O(n) in total.
 * - NO RECURSION in depth, height and the traversals: a tree may be 100 000
 * levels deep.
 * <p>
 * You may use DynamicArray and LinkedPositionalList; java.util collections are
 * not allowed.
 */
public class LinkedTree<E> implements Tree<E> {
    private static class Node<E> implements Position<E> {
        private E element;
        private Node<E> parent;
        private DynamicArray<Position<E>> children;
        private LinkedTree<E> owner;

        public Node(E element, Node<E> parent, LinkedTree<E> owner) {
            this.element = element;
            this.parent = parent;
            this.children = new DynamicArray<>();
            this.owner = owner;
        }

        @Override
        public E getElement() throws IllegalStateException {
            if (owner == null) {
                throw new IllegalStateException("this position is no longer valid");
            }
            return element;
        }
    }

    private Node<E> root;
    private int size;

    public LinkedTree() {
        size = 0;
    }

    // ------------------------------------------------------------ queries

    private Node<E> validate(Position<E> p) {
        if (p == null || !(p instanceof Node<E>)) {
            throw new IllegalArgumentException("invalid position");
        }

        Node<E> node = (Node<E>) p;

        if (node.owner != this) {
            throw new IllegalArgumentException("position is not in this list");
        }

        return node;
    }

    @Override
    public Position<E> root() {
        return root;
    }

    @Override
    public Position<E> parent(Position<E> p) {
        Node<E> node = validate(p);
        return node.parent;
    }

    @Override
    public Iterable<Position<E>> children(Position<E> p) {
        Node<E> node = validate(p);
        return () -> node.children.iterator();
    }

    @Override
    public int numChildren(Position<E> p) {
        Node<E> node = validate(p);
        return node.children.size();
    }

    @Override
    public boolean isInternal(Position<E> p) {
        return numChildren(p) > 0;
    }

    @Override
    public boolean isExternal(Position<E> p) {
        return numChildren(p) == 0;
    }

    @Override
    public boolean isRoot(Position<E> p) {
        Node<E> node = validate(p);
        return node.equals(root);
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * True if p is a valid position of this tree (never throws).
     */
    public boolean contains(Position<E> p) {
        try {
            validate(p);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public int depth(Position<E> p) {
        Node<E> node = validate(p);

        int depth = 0;
        while (node.parent != null) {
            node = node.parent;
            depth++;
        }

        return depth;
    }

    @Override
    public int height(Position<E> p) {
        Node<E> subtreeRoot = validate(p);
        if (isExternal(subtreeRoot)) {
            return 0;
        }

        LinkedQueue<Position<E>> queue = new LinkedQueue<>();
        queue.enqueue(subtreeRoot);

        int height = -1;
        while (!queue.isEmpty()) {
            for (int i = 0; i < queue.size(); i++) {
                Position<E> current = queue.dequeue();
                for (Position<E> c : children(current)) {
                    queue.enqueue(c);
                }
            }
            height++;
        }

        return height;
    }

    // ------------------------------------------------------------ updates

    /**
     * Adds the root of an empty tree. @throws IllegalStateException if it has a
     * root
     */
    public Position<E> addRoot(E e) {
        if (root != null) {
            throw new IllegalStateException();
        }
        root = new Node<>(e, null, this);
        size++;
        return root;
    }

    /**
     * Adds e as the last child of p and returns its position.
     */
    public Node<E> addChild(Position<E> p, E e) {
        Node<E> parent = validate(p);
        Node<E> child = new Node<>(e, parent, this);
        parent.children.addLast(child);
        size++;
        return child;
    }

    /**
     * Replaces the element at p and returns the old element.
     */
    public E set(Position<E> p, E e) {
        Node<E> node = validate(p);
        E oldEelement = node.element;
        node.element = e;
        return oldEelement;
    }

    /**
     * Removes p, which must have at most one child; that child takes p's place.
     *
     * @throws IllegalArgumentException if p has two or more children
     */
    public E remove(Position<E> p) {
        Node<E> node = validate(p);
        if (node.children.size() > 1) {
            throw new IllegalArgumentException("p has more than one child");
        }

        if (node.children.size() == 0) {
            if (node.equals(root)) {
                root = null;
            } else {
                for (int i = 0; i < node.parent.children.size(); i++) {
                    if (node.equals(node.parent.children.get(i))) {
                        node.owner = null;
                        node.parent.children.remove(i);
                        break;
                    }
                }
            }
        } else {
            Node<E> child = (Node<E>) node.children.get(0);
            if (node.equals(root)) {
                child.parent = null;
                root = child;
            } else {
                for (int i = 0; i < node.parent.children.size(); i++) {
                    if (node.equals(node.parent.children.get(i))) {
                        node.owner = null;
                        node.parent.children.set(i, child);
                        child.parent = node.parent;
                        break;
                    }
                }
            }
        }

        size--;
        return node.element;
    }

    // -------------------------------------------------------- traversals (no
    // recursion)

    @Override
    public Iterator<E> iterator() {
        return new PreorderElementIterator();
    }

    @Override
    public Iterable<Position<E>> positions() {
        return () -> new PreorderPositionIterator();
    }

    @Override
    public Iterable<Position<E>> postorder() {
        return () -> new PostorderPositionIterator();
    }

    @Override
    public Iterable<Position<E>> breadthFirst() {
        return () -> new BreadthFirstPositionIterator();
    }

    private class PreorderPositionIterator implements Iterator<Position<E>> {
        Stack<Position<E>> stack = new LinkedStack<>();

        public PreorderPositionIterator() {
            if (root != null) {
                stack.push(root);
            }
        }

        @Override
        public boolean hasNext() {
            return !stack.isEmpty();
        }

        @Override
        public Position<E> next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            Node<E> node = (Node<E>) stack.pop();
            for (int i = node.children.size() - 1; i >= 0; i--) {
                stack.push(node.children.get(i));
            }
            return node;
        }
    }

    private class PreorderElementIterator implements Iterator<E> {
        private final Iterator<Position<E>> walk = new PreorderPositionIterator();

        @Override
        public boolean hasNext() {
            return walk.hasNext();
        }

        @Override
        public E next() {
            return walk.next().getElement();
        }
    }

    private class PostorderPositionIterator implements Iterator<Position<E>> {
        Stack<Position<E>> stack1 = new LinkedStack<>();
        Stack<Position<E>> stack2 = new LinkedStack<>();

        public PostorderPositionIterator() {
            if (root != null) {
                stack1.push(root);

                while (!stack1.isEmpty()) {
                    Position<E> p = stack1.pop();
                    stack2.push(p);

                    for (Position<E> child : children(p)) {
                        stack1.push(child);
                    }
                }
            }
        }

        @Override
        public boolean hasNext() {
            return !stack2.isEmpty();
        }

        @Override
        public Position<E> next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            return stack2.pop();
        }
    }

    private class BreadthFirstPositionIterator implements Iterator<Position<E>> {
        LinkedQueue<Position<E>> queue = new LinkedQueue<>();

        public BreadthFirstPositionIterator() {
            if (root != null) {
                queue.enqueue(root);
            }
        }

        @Override
        public boolean hasNext() {
            return !queue.isEmpty();
        }

        @Override
        public Position<E> next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            Position<E> p = queue.dequeue();
            for (Position<E> child : children(p)) {
                queue.enqueue(child);
            }
            return p;
        }
    }
}
