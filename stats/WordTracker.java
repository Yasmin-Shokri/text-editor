package stats;

import editor.Editor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Given code (do not change): watches the editor and tells your WordStats which
 * words appeared
 * and which disappeared, with add(word) and remove(word) only.
 *
 * - A word that is being typed or changed is reported when the editing of that
 * word is
 * finished: a space or a punctuation mark is typed, Enter is pressed, or the
 * cursor moves
 * away. Until then the word list still shows the old state of that line.
 * - "old word -> new word" is reported as remove(old), add(new); a new word is
 * only add(new);
 * a deleted word is only remove(old). Splitting a word in two, or joining two
 * words, is
 * reported the same way: every word that disappeared is removed, every new one
 * is added.
 * - After Undo, Redo, or a click on another version, only the lines that are
 * different are
 * compared, so only the real differences are reported.
 *
 * If your class throws (for example "not implemented yet"), the editor keeps
 * working and the
 * error is shown in the Words tab.
 */
public class WordTracker {
    private static final String[] NONE = new String[0];

    private final Editor editor;
    private WordStats stats;
    private final List<String[]> counted = new ArrayList<>(); // per line: the words reported so far
    private int pendingLine = -1; // line with a change not reported yet
    private String lastError = "";
    private final StringBuilder lastCalls = new StringBuilder();
    private int lastCallCount;
    private boolean fresh; // the next call starts a new "last change"
    private long calls;

    public WordTracker(Editor editor) {
        this.editor = editor;
        reset();
    }

    /** Your structure, or null if new LiveWordStats() failed. */
    public WordStats stats() {
        return stats;
    }

    /** Message of the last exception thrown by LiveWordStats ("" if none). */
    public String lastError() {
        return lastError;
    }

    /**
     * The calls made for the last reported change, for example: remove("teh")
     * add("the").
     */
    public String lastCalls() {
        return lastCalls.toString();
    }

    /** Number of add/remove calls made so far. */
    public long callCount() {
        return calls;
    }

    /**
     * True while the line under the cursor has a change that is not reported yet.
     */
    public boolean pending() {
        return pendingLine >= 0;
    }

    /** The clean word at the cursor, or "". */
    public String wordAtCursor() {
        try {
            return Words.at(editor.lineText(editor.cursorLine()), editor.cursorColumn());
        } catch (RuntimeException e) {
            return "";
        }
    }

    // ------------------------------------------------------------ called by
    // EditSession

    /**
     * A new document: a new LiveWordStats, filled with all the words of the text.
     */
    public void reset() {
        lastError = "";
        counted.clear();
        pendingLine = -1;
        try {
            stats = new LiveWordStats();
        } catch (RuntimeException e) {
            stats = null;
            lastError = "new LiveWordStats() failed: " + describe(e);
        }
        begin();
        for (int i = 0; i < editor.lineCount(); i++) {
            counted.add(NONE);
            syncLine(i);
        }
    }

    /** A character was typed, or deleted, in the line of the cursor. */
    public void lineEdited(char typed) {
        int line = editor.cursorLine();
        pendingLine = line;
        boolean separator = typed != 0 && !Words.isWordChar(typed) && !Words.isJoiner(typed);
        boolean wordGone = typed == 0 && !Words.touches(editor.lineText(line), editor.cursorColumn());
        if (separator || wordGone) {
            finishWord();
        }
    }

    /** Line `line` was just split in two by Enter. */
    public void lineSplit(int line) {
        begin();
        pendingLine = -1;
        counted.add(line + 1, NONE);
        syncLines(line, line + 1);
    }

    /** Lines `line` and `line + 1` were just joined into one. */
    public void linesJoined(int line) {
        begin();
        pendingLine = -1;
        String[] a = counted.get(line), b = counted.remove(line + 1);
        String[] both = new String[a.length + b.length];
        System.arraycopy(a, 0, both, 0, a.length);
        System.arraycopy(b, 0, both, a.length, b.length);
        counted.set(line, both);
        syncLines(line, line);
    }

    /**
     * The editing of the current word is finished: report the change of that line,
     * if any.
     */
    public void finishWord() {
        if (pendingLine < 0)
            return;
        int line = pendingLine;
        pendingLine = -1;
        if (line < counted.size()) {
            begin();
            syncLine(line);
        }
    }

    /**
     * The text may have changed anywhere (Undo, Redo, another version): the equal
     * lines at the
     * top and at the bottom are skipped and the lines between them are compared.
     */
    public void resync() {
        pendingLine = -1;
        begin();
        int n = editor.lineCount(), old = counted.size();
        List<String[]> now = new ArrayList<>(n);
        for (int i = 0; i < n; i++)
            now.add(Words.of(editor.lineText(i)).toArray(NONE));
        int top = 0;
        while (top < n && top < old && java.util.Arrays.equals(now.get(top), counted.get(top)))
            top++;
        int bottom = 0;
        while (bottom < n - top && bottom < old - top
                && java.util.Arrays.equals(now.get(n - 1 - bottom), counted.get(old - 1 - bottom)))
            bottom++;
        List<String> gone = new ArrayList<>(), come = new ArrayList<>();
        for (int i = top; i < old - bottom; i++)
            for (String w : counted.get(i))
                gone.add(w);
        for (int i = top; i < n - bottom; i++)
            for (String w : now.get(i))
                come.add(w);
        report(gone, come);
        counted.clear();
        counted.addAll(now);
    }

    // ------------------------------------------------------------ comparing and
    // reporting

    private void syncLine(int line) {
        syncLines(line, line);
    }

    /** Compares the words reported for these lines with the words they have now. */
    private void syncLines(int from, int to) {
        List<String> gone = new ArrayList<>(), come = new ArrayList<>();
        for (int i = from; i <= to; i++) {
            String[] now = Words.of(editor.lineText(i)).toArray(NONE);
            for (String w : counted.get(i))
                gone.add(w);
            for (String w : now)
                come.add(w);
            counted.set(i, now);
        }
        report(gone, come);
    }

    /**
     * Calls remove() for every word that is only in gone and add() for every word
     * only in come.
     */
    private void report(List<String> gone, List<String> come) {
        Map<String, Integer> balance = new HashMap<>();
        for (String w : come)
            balance.merge(w, 1, Integer::sum);
        List<String> removes = new ArrayList<>();
        for (String w : gone) {
            Integer k = balance.get(w);
            if (k != null && k > 0)
                balance.put(w, k - 1);
            else
                removes.add(w);
        }
        for (String w : removes)
            call(false, w);
        for (String w : come) { // the words left in the balance are new
            int k = balance.getOrDefault(w, 0);
            if (k > 0) {
                balance.put(w, k - 1);
                call(true, w);
            }
        }
    }

    /**
     * A new change begins; lastCalls() keeps the previous one until this one makes
     * a call.
     */
    private void begin() {
        fresh = true;
    }

    private void call(boolean add, String word) {
        calls++;
        if (fresh) {
            fresh = false;
            lastCalls.setLength(0);
            lastCallCount = 0;
        }
        if (++lastCallCount <= 6) {
            lastCalls.append(lastCalls.length() == 0 ? "" : "  ").append(add ? "add" : "remove").append("(\"")
                    .append(word).append("\")");
        } else if (lastCallCount == 7) {
            lastCalls.append("  ...");
        }
        if (stats == null)
            return;
        try {
            if (add)
                stats.add(word);
            else
                stats.remove(word);
            if (lastError.startsWith("not implemented"))
                lastError = "";
        } catch (RuntimeException e) {
            lastError = describe(e);
        }
    }

    // ------------------------------------------------------------ checking

    /**
     * Counts the words of the whole text again in a simple way and compares the
     * result with
     * your structure: every count, size(), total() and the order of the whole list.
     * The first line of the report says OK or how many problems were found.
     */
    public String check() {
        finishWord();
        if (stats == null)
            return "No word statistics: " + lastError;
        StringBuilder problems = new StringBuilder();
        int found = 0;
        try {
            Map<String, Integer> expected = new HashMap<>();
            int all = 0;
            for (int i = 0; i < editor.lineCount(); i++) {
                for (String w : Words.of(editor.lineText(i))) {
                    expected.merge(w, 1, Integer::sum);
                    all++;
                }
            }
            if (stats.size() != expected.size())
                found += note(problems,
                        "size() is " + stats.size() + " but the text has " + expected.size() + " different words");
            if (stats.total() != all)
                found += note(problems, "total() is " + stats.total() + " but the text has " + all + " words");
            for (Map.Entry<String, Integer> e : expected.entrySet()) {
                int c = stats.count(e.getKey());
                if (c != e.getValue() && found < 12)
                    found += note(problems, "count(\"" + e.getKey() + "\") is " + c + " but the text has it "
                            + e.getValue() + " time(s)");
            }
            List<Map.Entry<String, Integer>> order = new ArrayList<>(expected.entrySet());
            order.sort((a, b) -> a.getValue().equals(b.getValue()) ? a.getKey().compareTo(b.getKey())
                    : b.getValue() - a.getValue());
            int row = 0;
            for (WordCount wc : stats) {
                if (row >= order.size()) {
                    found += note(problems, "the list has more than " + order.size() + " rows");
                    break;
                }
                Map.Entry<String, Integer> e = order.get(row);
                if (!e.getKey().equals(wc.word()) || e.getValue() != wc.count()) {
                    found += note(problems, "row " + (row + 1) + " of the list is " + wc + " but it must be "
                            + e.getKey() + ":" + e.getValue());
                    break;
                }
                row++;
            }
            if (found == 0 && row < order.size())
                found += note(problems, "the list stops after " + row + " rows; it must have " + order.size());
        } catch (RuntimeException e) {
            found += note(problems, "exception: " + describe(e));
        }
        return (found == 0 ? "OK: counts, size, total and the order of the list are right"
                : found + " problem(s) found") + "\n" + problems;
    }

    private static int note(StringBuilder sb, String text) {
        sb.append("- ").append(text).append('\n');
        return 1;
    }

    /** Short description of an exception, pointing at the student's code. */
    public static String describe(RuntimeException e) {
        String where = "";
        for (StackTraceElement s : e.getStackTrace()) {
            String c = s.getClassName();
            if (c.startsWith("stats.") && !c.startsWith("stats.WordTracker") && !c.startsWith("stats.Words")) {
                where = c.substring(c.lastIndexOf('.') + 1).replace('$', '.') + "." + s.getMethodName() + "()";
                break;
            }
        }
        if (e instanceof UnsupportedOperationException) {
            return "not implemented yet: " + where;
        }
        return e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " (" + e.getMessage() + ")")
                + (where.isEmpty() ? "" : " in " + where);
    }
}
