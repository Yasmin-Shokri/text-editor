package stats;

import java.util.Iterator;

/**
 * Given code (do not change): what the window needs to know about the words of
 * the document.
 *
 * A "word" here is always a clean word: one or more of the characters a-z and
 * 0-9, nothing else.
 * The window cleans the text before it calls these methods ("Don't" arrives as
 * "dont").
 * Every method that takes a word throws IllegalArgumentException for null, ""
 * or any other
 * character; nothing is changed in that case.
 *
 * In the time targets, n is the number of DIFFERENT words and L is the length
 * of the given word.
 */
public interface WordStats extends Iterable<WordCount> {
    /**
     * The document has one more occurrence of this word.
     * Target: O(L + log n).
     */
    void add(String word);

    /**
     * The document has one occurrence less of this word. A word whose count becomes
     * 0 is
     * forgotten completely (it is not listed any more and takes no memory).
     * Throws NoSuchElementException, and changes nothing, if count(word) is 0.
     * Target: O(L + log n).
     */
    void remove(String word);

    /**
     * How many times the word is used now; 0 for a word that is not in the
     * document.
     * This is called very often. Target: O(L) - the same time for 100 words and for
     * a million.
     */
    int count(String word);

    /** Number of different words. Target: O(1). */
    int size();

    /** Number of all occurrences: the sum of all counts. Target: O(1). */
    int total();

    /**
     * All the words, the most used first; words with the same count in alphabetical
     * order
     * (String.compareTo).
     *
     * The window makes a new iterator after every change and usually reads only the
     * first rows,
     * so the cost must follow the number of rows that are really read:
     * - iterator() itself: O(1);
     * - reading the first k rows: O(k log n) in total, for every k (k = n: the
     * whole list).
     * The iterator must not change the structure: counts, later calls and other
     * iterators give
     * the same answers as if it had never been used. remove() of the iterator is
     * not supported.
     * next() throws NoSuchElementException when there is no row left.
     *
     * Optional (part F): after add() or remove() changed the structure, an iterator
     * that was
     * made before the change throws ConcurrentModificationException from next().
     */
    @Override
    Iterator<WordCount> iterator();
}
