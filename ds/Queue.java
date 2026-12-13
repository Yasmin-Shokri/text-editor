package ds;

public interface Queue<T> {
    /** Adds a value to the back of the queue. */
    void enqueue(T value);

    /**
     * Removes and returns the front value.
     *
     * @throws java.util.NoSuchElementException if the queue is empty
     */
    T dequeue();

    /**
     * Returns the front value without removing it.
     *
     * @throws java.util.NoSuchElementException if the queue is empty
     */
    T front();

    /** Returns true if the queue has no values. */
    boolean isEmpty();

    /** Returns the number of values in the queue. */
    int size();
}
