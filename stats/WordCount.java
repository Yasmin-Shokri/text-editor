package stats;

/**
 * Given code (do not change): one row of the word list - a word and how many
 * times it is used.
 */
public final class WordCount {
    private final String word;
    private final int count;

    public WordCount(String word, int count) {
        this.word = word;
        this.count = count;
    }

    public String word() {
        return word;
    }

    public int count() {
        return count;
    }

    @Override
    public String toString() {
        return word + ":" + count;
    }
}
