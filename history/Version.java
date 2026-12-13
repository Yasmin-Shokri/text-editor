package history;

/**
 * One saved version of the document. Do not change this file.
 * A Version object is like a Position: it stays the same object while the
 * history changes,
 * and becomes invalid when the version is removed from the history.
 */
public interface Version {
    /**
     * Number of the version: 1 for the first version, then 2, 3, ... in the order
     * they were made.
     */
    int id();

    /**
     * The edit that turned the base version into this version,
     * or null for the first version of the history.
     */
    Edit edit();
}
