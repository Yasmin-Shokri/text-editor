package history;

import editor.Editor;

/**
 * One change of the document: text inserted at, or deleted from, (line,
 * column).
 * The text may contain '\n'. Given code: do not change this file.
 *
 * apply(editor) does the change,
 * revert(editor) undoes it, so apply then revert leaves the document as it was.
 */
public final class Edit {
    public enum Kind {
        INSERT, DELETE
    }

    private final Kind kind;
    private final int line;
    private final int column;
    private final String text;

    private Edit(Kind kind, int line, int column, String text) {
        if (text == null || text.isEmpty()) {
            throw new IllegalArgumentException("an edit needs some text");
        }
        this.kind = kind;
        this.line = line;
        this.column = column;
        this.text = text;
    }

    /** Text inserted at (line, column). */
    public static Edit insert(int line, int column, String text) {
        return new Edit(Kind.INSERT, line, column, text);
    }

    /**
     * Text deleted from (line, column): the characters that were right after that
     * place.
     */
    public static Edit delete(int line, int column, String text) {
        return new Edit(Kind.DELETE, line, column, text);
    }

    public Kind kind() {
        return kind;
    }

    public int line() {
        return line;
    }

    public int column() {
        return column;
    }

    public String text() {
        return text;
    }

    /** Makes this change in the editor. */
    public void apply(Editor editor) {
        if (kind == Kind.INSERT) {
            put(editor);
        } else {
            remove(editor);
        }
    }

    /** Undoes this change in the editor. */
    public void revert(Editor editor) {
        if (kind == Kind.INSERT) {
            remove(editor);
        } else {
            put(editor);
        }
    }

    private void put(Editor editor) {
        editor.moveTo(line, column);
        for (int k = 0; k < text.length(); k++) {
            editor.insertChar(text.charAt(k));
        }
    }

    private void remove(Editor editor) {
        editor.moveTo(line, column);
        for (int k = 0; k < text.length(); k++) {
            editor.delete();
        }
    }

    /** Short description, for example: insert "hello " at 3:5 */
    public String describe() {
        String shown = text.replace("\n", "↵");
        if (shown.length() > 18) {
            shown = shown.substring(0, 17) + "…";
        }
        return (kind == Kind.INSERT ? "insert" : "delete") + " \"" + shown + "\" at "
                + (line + 1) + ":" + (column + 1);
    }

    @Override
    public String toString() {
        return describe();
    }
}
