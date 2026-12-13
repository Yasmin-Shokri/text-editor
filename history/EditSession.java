package history;

import editor.Editor;
import editor.TextEditor;
import stats.WordTracker;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Given code (do not change): connects the window, the editor and your
 * VersionHistory.
 *
 * - Typing is grouped: one version per word (a space ends the word), or until
 * the cursor
 * moves or another kind of change is made. Backspace and Delete runs are
 * grouped the same way.
 * - Enter, and deleting a line break, are always versions of their own.
 * - Moving the cursor never makes a version.
 * - For checking, the text of every version is remembered when it is recorded
 * (verify()).
 *
 * Every change of the text is also passed to WordTracker, which keeps the word
 * statistics.
 *
 * If VersionHistory throws (for example "not implemented yet"), the editor
 * keeps working
 * without a history and the error is reported through lastError().
 */
public class EditSession {
    private enum Run {
        NONE, TYPE, BACK, FORWARD
    }

    private final Editor editor = new TextEditor();
    private final WordTracker words = new WordTracker(editor);
    private History history;
    private int limit = 200;
    private String lastError = "";
    private final Map<Integer, String> snapshots = new HashMap<>(); // version id -> text

    private Run run = Run.NONE; // the change being grouped, not recorded yet
    private int runLine, runColumn;
    private final StringBuilder runText = new StringBuilder();

    public EditSession() {
        newHistory();
    }

    public Editor editor() {
        return editor;
    }

    /** The link between the editor and the word statistics. */
    public WordTracker words() {
        return words;
    }

    /** The history, or null if VersionHistory could not be created. */
    public History history() {
        return history;
    }

    /**
     * Message of the last exception thrown by VersionHistory ("" if none since the
     * last call).
     */
    public String lastError() {
        return lastError;
    }

    // ------------------------------------------------------------ editing

    public void type(char c) {
        if (c == '\n') {
            newLine();
            return;
        }
        int line = editor.cursorLine(), col = editor.cursorColumn();
        boolean extend = run == Run.TYPE && line == runLine && col == runColumn + runText.length();
        if (!extend) {
            commit();
            run = Run.TYPE;
            runLine = line;
            runColumn = col;
        }
        editor.insertChar(c);
        words.lineEdited(c);
        runText.append(c);
        if (c == ' ') {
            commit(); // a word is finished
        }
    }

    public void newLine() {
        commit();
        words.finishWord();
        int line = editor.cursorLine(), col = editor.cursorColumn();
        editor.newLine();
        words.lineSplit(line);
        record(Edit.insert(line, col, "\n"));
    }

    public void backspace() {
        int line = editor.cursorLine(), col = editor.cursorColumn();
        if (col > 0) {
            char gone = editor.lineText(line).charAt(col - 1);
            boolean extend = run == Run.BACK && line == runLine && col == runColumn;
            if (!extend) {
                commit();
                run = Run.BACK;
                runLine = line;
            }
            editor.backspace();
            words.lineEdited((char) 0);
            runColumn = col - 1;
            runText.insert(0, gone);
        } else if (line > 0) {
            commit();
            words.finishWord();
            int prevLength = editor.lineLength(line - 1);
            editor.backspace();
            words.linesJoined(line - 1);
            record(Edit.delete(line - 1, prevLength, "\n"));
        }
    }

    public void delete() {
        int line = editor.cursorLine(), col = editor.cursorColumn();
        if (col < editor.lineLength(line)) {
            char gone = editor.lineText(line).charAt(col);
            boolean extend = run == Run.FORWARD && line == runLine && col == runColumn;
            if (!extend) {
                commit();
                run = Run.FORWARD;
                runLine = line;
                runColumn = col;
            }
            editor.delete();
            words.lineEdited((char) 0);
            runText.append(gone);
        } else if (line < editor.lineCount() - 1) {
            commit();
            words.finishWord();
            editor.delete();
            words.linesJoined(line);
            record(Edit.delete(line, col, "\n"));
        }
    }

    /** Any cursor movement: finishes the current group first. */
    public void move(Runnable movement) {
        commit();
        words.finishWord();
        movement.run();
    }

    /** Records the grouped change, if any, as one version. */
    public void commit() {
        if (run != Run.NONE && runText.length() > 0) {
            String text = runText.toString();
            Edit e = (run == Run.TYPE) ? Edit.insert(runLine, runColumn, text) : Edit.delete(runLine, runColumn, text);
            run = Run.NONE;
            runText.setLength(0);
            record(e);
        }
        run = Run.NONE;
        runText.setLength(0);
    }

    private void record(Edit e) {
        if (history == null)
            return;
        call(() -> {
            Version v = history.record(e);
            snapshots.put(v.id(), editor.getText());
        });
    }

    // ------------------------------------------------------------ history commands

    public void undo() {
        commit();
        words.finishWord();
        if (history != null)
            call(() -> history.undo(editor));
        words.resync();
    }

    public void redo() {
        commit();
        words.finishWord();
        if (history != null)
            call(() -> history.redo(editor));
        words.resync();
    }

    public void goTo(Version v) {
        commit();
        words.finishWord();
        if (history != null)
            call(() -> history.goTo(v, editor));
        words.resync();
    }

    public void setLimit(int k) {
        limit = k;
        if (history != null)
            call(() -> history.setLimit(k));
    }

    public int limitSetting() {
        return limit;
    }

    /**
     * Replaces the text and starts a new history whose first version is this text.
     */
    public void load(String text) {
        run = Run.NONE;
        runText.setLength(0);
        editor.setText(text);
        words.reset();
        newHistory();
    }

    private void newHistory() {
        snapshots.clear();
        lastError = "";
        try {
            history = new VersionHistory();
        } catch (RuntimeException e) {
            history = null;
            lastError = "new VersionHistory() failed: " + describe(e);
            return;
        }
        call(() -> {
            history.setLimit(limit);
            snapshots.put(history.first().id(), editor.getText());
        });
    }

    /**
     * Runs a call into VersionHistory; an exception is kept in lastError() instead
     * of thrown.
     */
    private void call(Runnable r) {
        lastError = "";
        try {
            r.run();
        } catch (RuntimeException e) {
            lastError = describe(e);
        }
    }

    /** Short description of an exception, pointing at the student's code. */
    public static String describe(RuntimeException e) {
        String where = "";
        for (StackTraceElement s : e.getStackTrace()) {
            String c = s.getClassName();
            if (c.startsWith("history.VersionHistory") || c.startsWith("ds.") || c.startsWith("editor.")) {
                where = c.substring(c.lastIndexOf('.') + 1) + "." + s.getMethodName() + "()";
                break;
            }
        }
        if (e instanceof UnsupportedOperationException) {
            return "not implemented yet: " + where;
        }
        return e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " (" + e.getMessage() + ")")
                + (where.isEmpty() ? "" : " in " + where);
    }

    // ------------------------------------------------------------ checking

    /**
     * Checks the history through the History interface only, and visits every kept
     * version
     * to compare the document with the text remembered when that version was
     * recorded.
     * Returns a report; the first line says OK or how many problems were found.
     */
    public String verify() {
        commit();
        words.finishWord();
        StringBuilder problems = new StringBuilder();
        int count = 0;
        if (history == null) {
            return "No history: " + lastError;
        }
        try {
            Version start = history.current();
            // 1. structure
            Map<Version, Boolean> seen = new IdentityHashMap<>();
            int lastId = 0, timeCount = 0;
            for (Version v : history.byTime()) {
                timeCount++;
                if (v.id() <= lastId)
                    count += note(problems, "byTime() is not in increasing id order at v" + v.id());
                lastId = v.id();
                seen.put(v, Boolean.TRUE);
            }
            if (timeCount != history.size())
                count += note(problems, "byTime() has " + timeCount + " versions but size() is " + history.size());
            if (history.size() > history.limit())
                count += note(problems, "size() " + history.size() + " is more than limit() " + history.limit());
            if (history.base(history.first()) != null)
                count += note(problems, "first() has a base");
            if (history.first().edit() != null)
                count += note(problems, "first().edit() is not null");
            int reached = 0;
            java.util.ArrayDeque<Version> todo = new java.util.ArrayDeque<>();
            todo.push(history.first());
            while (!todo.isEmpty()) {
                Version v = todo.pop();
                reached++;
                if (!seen.containsKey(v))
                    count += note(problems, "v" + v.id() + " is reachable from first() but not in byTime()");
                int n = 0;
                for (Version b : history.branches(v)) {
                    n++;
                    if (history.base(b) != v)
                        count += note(problems,
                                "v" + b.id() + " is a branch of v" + v.id() + " but its base is not v" + v.id());
                    if (history.depth(b) != history.depth(v) + 1)
                        count += note(problems, "depth(v" + b.id() + ") is not depth(v" + v.id() + ") + 1");
                    if (b.edit() == null)
                        count += note(problems, "v" + b.id() + " has no edit");
                    todo.push(b);
                }
                if (n != history.branchCount(v))
                    count += note(problems,
                            "branchCount(v" + v.id() + ") is " + history.branchCount(v) + " but branches() gives " + n);
            }
            if (reached != history.size())
                count += note(problems,
                        reached + " versions are reachable from first() but size() is " + history.size());
            // 2. contents of every version
            for (Version v : history.byTime()) {
                history.goTo(v, editor);
                String expected = snapshots.get(v.id());
                if (history.current() != v)
                    count += note(problems, "after goTo(v" + v.id() + "), current() is v" + history.current().id());
                if (expected != null && !expected.equals(editor.getText())) {
                    count += note(problems,
                            "goTo(v" + v.id() + ") gives a different text than when v" + v.id() + " was recorded");
                }
            }
            history.goTo(start, editor);
            if (snapshots.get(start.id()) != null && !snapshots.get(start.id()).equals(editor.getText())) {
                count += note(problems, "returning to v" + start.id() + " does not give its text back");
            }
        } catch (RuntimeException e) {
            count += note(problems, "exception: " + describe(e));
        }
        words.resync();
        return (count == 0 ? "OK: every check passed" : count + " problem(s) found") + "\n" + problems;
    }

    private static int note(StringBuilder sb, String text) {
        sb.append("- ").append(text).append('\n');
        return 1;
    }

    /** The text recorded for a version (for tests), or null. */
    public String snapshot(int id) {
        return snapshots.get(id);
    }
}
