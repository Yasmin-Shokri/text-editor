package history;

import editor.Editor;

/**
 * Version history of one document. Do not change this file.
 *
 * Every change of the document makes a new version "from" the current version
 * (its base).
 * Undo goes back to the base; after an undo, a new change does NOT delete the
 * versions that
 * were undone: it simply makes another version from the same base. So one
 * version can be the
 * base of several versions ("branches"). Nothing is lost until the limit on the
 * number of
 * versions is reached.
 *
 * Methods that take a Version throw IllegalArgumentException if it is not a
 * version that is
 * currently kept in THIS history (removed, from another history, or null).
 */
public interface History {
    // ------------------------------------------------------------ looking at the
    // history

    /** The oldest version still kept. It has no base. */
    Version first();

    /** The version the document is in now. */
    Version current();

    /** The version v was made from, or null if v is first(). */
    Version base(Version v);

    /** The versions made directly from v, oldest first. */
    Iterable<Version> branches(Version v);

    /** Number of versions made directly from v. */
    int branchCount(Version v);

    /** All kept versions, oldest first (that is, by increasing id). */
    Iterable<Version> byTime();

    /** Number of kept versions. */
    int size();

    /**
     * Number of steps from first() to v by following base(...) backwards:
     * depth(first()) == 0.
     */
    int depth(Version v);

    /**
     * The latest version that a and b were both made from (a version counts as made
     * from itself).
     */
    Version commonBase(Version a, Version b);

    // ------------------------------------------------------------ changing the
    // history

    /**
     * Records a change that has ALREADY been applied to the document: a new version
     * is made
     * from current() with this edit, becomes current, and is returned. Its id is
     * one more than
     * the largest id ever given in this history. May remove old versions (see
     * setLimit).
     */
    Version record(Edit e);

    /** True if current() has a base. */
    boolean canUndo();

    /** True if at least one version was made from current(). */
    boolean canRedo();

    /**
     * Reverts current().edit() in the editor and moves to the base. Does nothing if
     * !canUndo().
     */
    void undo(Editor editor);

    /**
     * Applies the edit of one branch of current() and moves to it. The branch is
     * the one we
     * most recently came back from or went through; if there is none, the newest
     * branch.
     * Does nothing if !canRedo().
     */
    void redo(Editor editor);

    /**
     * Brings the document to version target: undo steps up to commonBase(current(),
     * target),
     * then redo steps down to target. Afterwards redo() from each version on the
     * way down
     * leads back towards target.
     */
    void goTo(Version target, Editor editor);

    /** Maximum number of kept versions (1000 for a new history). */
    int limit();

    /**
     * Sets the maximum number of kept versions (k >= 2, otherwise
     * IllegalArgumentException).
     * Whenever there are more versions than the limit, the OLDEST REMOVABLE version
     * is removed,
     * until the limit is met. A version is removable if it is not current() and
     * either
     * - no version was made from it, or
     * - it is first() and exactly one version was made from it (that version
     * becomes first()
     * and its edit() becomes null).
     */
    void setLimit(int k);

    // ------------------------------------------------------------ optional part

    /**
     * The whole history as text: the id of a version, followed, if it has branches,
     * by the
     * branches in parentheses separated by ", ". Example: "1 (2 (3, 4), 5)".
     */
    String describe();
}
