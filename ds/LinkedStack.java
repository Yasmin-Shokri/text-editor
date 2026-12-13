package ds;

import java.util.NoSuchElementException;

public class LinkedStack<T> implements Stack<T> {
    private static class Node<T> {
        private final T value;
        private final Node<T> next;

        private Node(T value, Node<T> next) {
            this.value = value;
            this.next = next;
        }
    }

    private Node<T> head;
    private int size;

    public LinkedStack() {
        head = null;
        size = 0;
    }

    @Override
    public void push(T value) {
        head = new Node<>(value, head);
        size++;
    }

    @Override
    public T pop() {
        if (isEmpty()) {
            throw new NoSuchElementException("Stack is empty.");
        }
        T value = head.value;
        head = head.next;
        size--;
        return value;
    }

    @Override
    public T top() {
        if (isEmpty()) {
            throw new NoSuchElementException("Stack is empty.");
        }
        return head.value;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public int size() {
        return size;
    }
}
