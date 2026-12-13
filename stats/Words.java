package stats;

import java.util.ArrayList;
import java.util.List;

/**
 * Given code (do not change): finds the words of a line of text and cleans
 * them.
 *
 * - Letters a-z, A-Z and digits 0-9 are the characters of a word; capital
 * letters become small.
 * - An apostrophe (' or the curly one) and a hyphen (-) inside a word are
 * dropped and do not
 * end the word: "Don't" is the word dont, "well-known" is the word wellknown.
 * - Every other character (space, comma, full stop, bracket, ...) ends the
 * word.
 */
public final class Words {
    private Words() {
    }

    /** A character that is kept in a word. */
    public static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }

    /** A character that is dropped but does not end a word. */
    public static boolean isJoiner(char c) {
        return c == '\'' || c == '’' || c == '-';
    }

    private static boolean inWord(char c) {
        return isWordChar(c) || isJoiner(c);
    }

    /** The clean words of one line, from left to right. */
    public static List<String> of(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder w = new StringBuilder();
        for (int i = 0; i <= line.length(); i++) {
            char c = i < line.length() ? line.charAt(i) : ' ';
            if (isWordChar(c)) {
                w.append(Character.toLowerCase(c));
            } else if (!isJoiner(c) && w.length() > 0) {
                out.add(w.toString());
                w.setLength(0);
            }
        }
        return out;
    }

    /**
     * The clean word that touches the cursor, when the cursor is before column col
     * of the line
     * (the character on its left or on its right belongs to the word); "" if there
     * is none.
     */
    public static String at(String line, int col) {
        col = Math.max(0, Math.min(col, line.length()));
        boolean left = col > 0 && inWord(line.charAt(col - 1));
        boolean right = col < line.length() && inWord(line.charAt(col));
        if (!left && !right)
            return "";
        int from = col, to = col;
        while (from > 0 && inWord(line.charAt(from - 1)))
            from--;
        while (to < line.length() && inWord(line.charAt(to)))
            to++;
        List<String> w = of(line.substring(from, to));
        return w.isEmpty() ? "" : w.get(0);
    }

    /**
     * True if the cursor before column col touches a character of a word (or a
     * joiner).
     */
    public static boolean touches(String line, int col) {
        return (col > 0 && col <= line.length() && inWord(line.charAt(col - 1)))
                || (col >= 0 && col < line.length() && inWord(line.charAt(col)));
    }
}
