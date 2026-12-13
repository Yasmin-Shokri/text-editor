package ds;

public interface Stack<T> {
    /** Adds a value to the top of the stack. */
    void push(T value);

    /**
     * Removes and returns the top value.
     *
     * @throws java.util.NoSuchElementException if the stack is empty
     */
    T pop();

    /**
     * Returns the top value without removing it.
     *
     * @throws java.util.NoSuchElementException if the stack is empty
     */
    T top();

    /** Returns true if the stack has no values. */
    boolean isEmpty();

    /** Returns the number of values in the stack. */
    int size();
}
