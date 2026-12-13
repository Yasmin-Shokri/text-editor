package ds;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Positional list on a doubly linked list with two sentinel nodes (header and
 * trailer).
 * Every node knows the list it belongs to (owner). A removed node has owner ==
 * null.
 */
public class LinkedPositionalList<E> implements PositionalList<E> {
    /** One node of the list. The node itself is the Position given to the user. */
    private static class Node<E> implements Position<E> {
        private E element;
        private Node<E> prev;
        private Node<E> next;
        private LinkedPositionalList<E> owner; // null after the node is removed

        public Node(E element, Node<E> prev, Node<E> next, LinkedPositionalList<E> owner) {
            this.element = element;
            this.prev = prev;
            this.next = next;
            this.owner = owner;
        }

        @Override
        public E getElement() {
            if (owner == null) {
                throw new IllegalStateException("this position is no longer valid");
            }
            return element;
        }
    }

    private final Node<E> header; // sentinel before the first element
    private final Node<E> trailer; // sentinel after the last element
    private int size;
    private int modCount; // part E: +1 on every add, remove, split and append

    public LinkedPositionalList() {
        header = new Node<>(null, null, null, this);
        trailer = new Node<>(null, header, null, this);
        header.next = trailer;
        size = 0;
    }

    // ------------------------------------------------------------ helpers

    /**
     * Returns the node of p if p is a valid position of this list.
     *
     * @throws IllegalArgumentException if p was removed, is a sentinel, is null
     *                                  or belongs to another list
     */
    private Node<E> validate(Position<E> p) {
        if (p == null || !(p instanceof Node<E>)) {
            throw new IllegalArgumentException("Invalid position.");
        }

        Node<E> node = (Node<E>) p;

        if (node.owner != this || node == header || node == trailer) {
            throw new IllegalArgumentException("Position no longer valid.");
        }

        return node;
    }

    private Position<E> position(Node<E> node) {
        return (node == header || node == trailer) ? null : node;
    }

    /** Creates a node for e between pred and succ and returns it. */
    private Position<E> addBetween(E e, Node<E> pred, Node<E> succ) {
        Node<E> newNode = new Node<>(e, pred, succ, this);

        pred.next = newNode;
        succ.prev = newNode;

        size++;
        modCount++;

        return newNode;
    }

    // ------------------------------------------------------------ queries

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public Position<E> first() {
        return position(header.next);
    }

    @Override
    public Position<E> last() {
        return position(trailer.prev);
    }

    @Override
    public Position<E> before(Position<E> p) {
        Node<E> node = validate(p);
        return position(node.prev);
    }

    @Override
    public Position<E> after(Position<E> p) {
        Node<E> node = validate(p);
        return position(node.next);
    }

    @Override
    public boolean contains(Position<E> p) {
        try {
            validate(p);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // ------------------------------------------------------------ updates

    @Override
    public Position<E> addFirst(E e) {
        return addBetween(e, header, header.next);
    }

    @Override
    public Position<E> addLast(E e) {
        return addBetween(e, trailer.prev, trailer);
    }

    @Override
    public Position<E> addBefore(Position<E> p, E e) {
        Node<E> node = validate(p);
        return addBetween(e, node.prev, node);
    }

    @Override
    public Position<E> addAfter(Position<E> p, E e) {
        Node<E> node = validate(p);
        return addBetween(e, node, node.next);
    }

    @Override
    public E set(Position<E> p, E e) {
        Node<E> node = validate(p);
        E oldElement = node.element;
        node.element = e;
        return oldElement;
    }

    @Override
    public E remove(Position<E> p) {
        Node<E> node = validate(p);

        Node<E> pred = node.prev;
        Node<E> succ = node.next;

        pred.next = succ;
        succ.prev = pred;

        size--;
        modCount++;

        E removedElement = node.element;

        node.element = null;
        node.prev = null;
        node.next = null;
        node.owner = null;

        return removedElement;
    }

    @Override
    public PositionalList<E> splitAfter(Position<E> p) {
        Node<E> node = (p == null) ? header : validate(p);

        LinkedPositionalList<E> result = new LinkedPositionalList<>();

        Node<E> firstMoved = node.next;
        Node<E> lastMoved = trailer.prev;

        if (firstMoved == trailer) {
            return result;
        }

        node.next = trailer;
        trailer.prev = node;

        result.header.next = firstMoved;
        firstMoved.prev = result.header;

        lastMoved.next = result.trailer;
        result.trailer.prev = lastMoved;

        int movedSize = 0;
        Node<E> current = firstMoved;

        while (current != result.trailer) {
            current.owner = result;
            movedSize++;
            current = current.next;
        }

        this.size -= movedSize;
        result.size = movedSize;

        this.modCount++;
        result.modCount++;

        return result;
    }

    @Override
    public void appendAll(PositionalList<E> other) {
        if (other == null) {
            throw new IllegalArgumentException("List cannot be null");
        }

        LinkedPositionalList<E> otherList = (LinkedPositionalList<E>) other;
        if (otherList == this || otherList.isEmpty()) {
            return;
        }

        Node<E> firstOther = otherList.header.next;
        Node<E> lastOther = otherList.trailer.prev;

        Node<E> lastThis = this.trailer.prev;

        lastThis.next = firstOther;
        firstOther.prev = lastThis;

        lastOther.next = this.trailer;
        this.trailer.prev = lastOther;

        Node<E> current = firstOther;
        while (current != this.trailer) {
            current.owner = this;
            current = current.next;
        }

        this.size += otherList.size;

        otherList.header.next = otherList.trailer;
        otherList.trailer.prev = otherList.header;

        otherList.size = 0;

        this.modCount++;
        otherList.modCount++;
    }

    // ------------------------------------------------------------ iteration

    @Override
    public Iterator<E> iterator() {
        return new ElementIterator();
    }

    public Iterable<Position<E>> positions() {
        return () -> new PositionIterator();
    }

    /**
     * Walks the positions from first to last; remove() removes the last one
     * returned.
     */
    private class PositionIterator implements Iterator<Position<E>> {
        private Node<E> cursor = header.next; // node that next() will return
        private Node<E> recent = null; // node returned by the last next()
        private int expectedModCount = modCount;

        /** Part E (optional): fail-fast check. */
        private void checkForChanges() {
            if (expectedModCount != modCount) {
                throw new ConcurrentModificationException();
            }
        }

        @Override
        public boolean hasNext() {
            return cursor != trailer;
        }

        @Override
        public Position<E> next() {
            checkForChanges();
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            recent = cursor;
            cursor = cursor.next;
            return recent;
        }

        @Override
        public void remove() {
            checkForChanges();
            if (recent == null) {
                throw new IllegalStateException();
            }
            LinkedPositionalList.this.remove(position(recent));
            recent = null;
            expectedModCount = modCount;
        }
    }

    /** Same walk as PositionIterator, but returns the elements. */
    private class ElementIterator implements Iterator<E> {
        private final Iterator<Position<E>> walk = new PositionIterator();

        @Override
        public boolean hasNext() {
            return walk.hasNext();
        }

        @Override
        public E next() {
            return walk.next().getElement();
        }

        @Override
        public void remove() {
            walk.remove();
        }
    }
}
