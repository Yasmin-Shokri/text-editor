package stats;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

import ds.DynamicArray;

/**
 * YOUR CLASS: the words of the document and how many times each one is used.
 * The exact behaviour and the time target of every method are written in
 * WordStats.
 */
public class LiveWordStats implements WordStats {
    private class Entry {
        private String word;
        private int count;
        private int slot;
        private int origin;

        public Entry(String word) {
            this.word = word;
            this.count = 1;
            this.slot = 0;
            this.origin = 0;
        }

        public Entry(Entry entry) {
            this.word = entry.getWord();
            this.count = entry.getCount();
            this.slot = entry.getSlot();
            this.origin = entry.getOrigin();
        }

        public String getWord() {
            return this.word;
        }

        public void incrementCount() {
            this.count++;
        }

        public void decrementCount() {
            this.count--;
        }

        public int getCount() {
            return this.count;
        }

        public void setSlot(int slot) {
            this.slot = slot;
        }

        public int getSlot() {
            return this.slot;
        }

        public void setOrigin(int origin) {
            this.origin = origin;
        }

        public int getOrigin() {
            return this.origin;
        }
    }

    private class TrieNode {
        private TrieNode parent;
        private int indexInParent;
        private TrieNode[] children;
        private int childCount;
        private Entry entry;

        public TrieNode(TrieNode parent, int indexInParent) {
            this.parent = parent;
            this.indexInParent = indexInParent;
            this.children = new TrieNode[36];
            this.childCount = 0;
            this.entry = null;
        }

        public TrieNode getParent() {
            return this.parent;
        }

        public int getIndexInParent() {
            return this.indexInParent;
        }

        public void setChild(int index, TrieNode node) {
            this.children[index] = node;
        }

        public TrieNode getChild(int index) {
            return this.children[index];
        }

        public void incrementChildCount() {
            this.childCount++;
        }

        public void decrementChildCount() {
            this.childCount--;
        }

        public int getChildCount() {
            return this.childCount;
        }

        public void setEntry(String word) {
            this.entry = new Entry(word);
        }

        public Entry getEntry() {
            return this.entry;
        }
    }

    private class Heap extends DynamicArray<Entry> {
        public Entry getParent(Entry e) {
            return this.get((e.getSlot() - 1) / 2);
        }

        public Entry getLeft(Entry e) {
            int index = 2 * e.getSlot() + 1;
            if (index >= this.size()) {
                return null;
            }
            return this.get(index);
        }

        public Entry getRight(Entry e) {
            int index = 2 * e.getSlot() + 2;
            if (index >= this.size()) {
                return null;
            }
            return this.get(index);
        }

        public void swap(Entry e1, Entry e2) {
            this.set(e1.getSlot(), e2);
            this.set(e2.getSlot(), e1);

            int slotTemp = e1.getSlot();
            e1.setSlot(e2.getSlot());
            e2.setSlot(slotTemp);
        }

        public boolean isAlphaOrder(Entry e1, Entry e2) {
            if (e1.getWord().compareTo(e2.getWord()) < 0) {
                return true;
            }
            return false;
        }

        public void addEntry(Entry e) {
            this.addLast(e);
            e.setSlot(this.size() - 1);
            this.siftUp(e);
        }

        public void removeEntry(Entry e) {
            int slot = e.getSlot();
            int last = this.size() - 1;

            if (slot != last) {
                this.swap(this.get(slot), this.get(last));
            }

            this.remove(last);

            if (slot != last) {
                Entry moved = this.get(slot);
                this.siftUp(moved);
                this.siftDown(moved);
            }
        }

        public Entry getTarget(Entry e) {
            Entry left = this.getLeft(e);
            Entry right = this.getRight(e);

            if (left == null) {
                return null;
            }
            if (right == null) {
                return left;
            }

            if (left.getCount() == right.getCount()) {
                if (isAlphaOrder(left, right)) {
                    return left;
                } else {
                    return right;
                }
            }

            return (left.getCount() > right.getCount()) ? left : right;
        }

        public void siftUp(Entry e) {
            while (e.getSlot() > 0 && (e.getCount() > this.getParent(e).getCount() ||
                    (e.getCount() == this.getParent(e).getCount() &&
                            !isAlphaOrder(this.getParent(e), e)))) {
                this.swap(e, this.getParent(e));
            }
        }

        public void siftDown(Entry e) {
            Entry target = this.getTarget(e);

            while (target != null && (e.getCount() < target.getCount() ||
                    (e.getCount() == target.getCount() &&
                            !isAlphaOrder(e, target)))) {
                this.swap(e, target);
                target = this.getTarget(e);
            }
        }
    }

    private TrieNode root;
    private Heap heap;
    private int size;
    private int total;
    private int modCount;

    public LiveWordStats() {
        this.root = new TrieNode(null, 0);
        this.heap = new Heap();
        this.size = 0;
        this.total = 0;
        this.modCount = 0;
    }

    private void validate(String word) {
        if (word == null || word.isEmpty()) {
            throw new IllegalArgumentException("invalid word");
        }

        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9'))) {
                throw new IllegalArgumentException("invalid word");
            }
        }
    }

    private int indexOf(char c) {
        if (c >= '0' && c <= '9') {
            return c - '0';
        }
        return c - 'a' + 10;
    }

    @Override
    public void add(String word) {
        this.validate(word);

        TrieNode current = root;
        for (int i = 0; i < word.length(); i++) {
            int index = indexOf(word.charAt(i));

            if (current.getChild(index) == null) {
                TrieNode child = new TrieNode(current, index);
                current.setChild(index, child);
                current.incrementChildCount();
            }

            current = current.getChild(index);
        }

        if (current.getEntry() == null) {
            current.setEntry(word);
            this.heap.addEntry(current.getEntry());
            this.size++;
        } else {
            current.entry.incrementCount();
            this.heap.siftUp(current.getEntry());
        }

        this.total++;
        this.modCount++;
    }

    @Override
    public void remove(String word) {
        this.validate(word);

        TrieNode current = root;
        for (int i = 0; i < word.length(); i++) {
            int index = indexOf(word.charAt(i));

            current = current.getChild(index);
            if (current == null) {
                throw new NoSuchElementException();
            }
        }

        if (current.getEntry() == null) {
            throw new NoSuchElementException();
        }

        current.entry.decrementCount();
        if (current.entry.getCount() == 0) {
            this.heap.removeEntry(current.entry);
            current.entry = null;
            this.size--;

            while (current != root && current.getEntry() == null && current.getChildCount() == 0) {
                int index = current.getIndexInParent();
                current = current.getParent();
                current.setChild(index, null);
                current.decrementChildCount();
            }
        } else {
            this.heap.siftDown(current.entry);
        }

        this.total--;
        this.modCount++;
    }

    @Override
    public int count(String word) {
        this.validate(word);

        TrieNode current = root;
        for (int i = 0; i < word.length(); i++) {
            int index = indexOf(word.charAt(i));

            current = current.getChild(index);
            if (current == null) {
                return 0;
            }
        }

        if (current.getEntry() == null) {
            return 0;
        }

        return current.getEntry().getCount();
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public int total() {
        return this.total;
    }

    @Override
    public Iterator<WordCount> iterator() {
        return new OrderIterator();
    }

    // ------------------------------------------------------------ the list in
    // order

    /**
     * Gives the words in the order of the list, one row for each call of next().
     * It only reads the structure; it never changes it.
     */
    private class OrderIterator implements Iterator<WordCount> {
        private Heap frontier;
        private int expectedModCount;

        public OrderIterator() {
            this.frontier = new Heap();
            this.expectedModCount = modCount;

            if (!heap.isEmpty()) {
                this.push(heap.get(0));
            }
        }

        @Override
        public boolean hasNext() {
            return !this.frontier.isEmpty();
        }

        @Override
        public WordCount next() {
            if (this.expectedModCount != modCount) {
                throw new ConcurrentModificationException();
            }
            if (!this.hasNext()) {
                throw new NoSuchElementException();
            }

            Entry best = this.frontier.get(0);
            this.frontier.removeEntry(best);

            Entry origin = heap.get(best.getOrigin());
            Entry left = heap.getLeft(origin);
            Entry right = heap.getRight(origin);
            if (left != null) {
                this.push(left);
            }
            if (right != null) {
                this.push(right);
            }

            return new WordCount(best.getWord(), best.getCount());
        }

        private void push(Entry e) {
            Entry copy = new Entry(e);
            copy.setOrigin(e.getSlot());
            this.frontier.addEntry(copy);
        }
    }
}
