package editor;

import ds.DynamicArray;
import ds.LinkedPositionalList;
import ds.Position;
import ds.PositionalList;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Editor core.
 * - lines: a DynamicArray, one entry per line (fast jump to line i);
 * - a line: a PositionalList of characters (fast insert/delete at the cursor);
 * - cursor: the line index plus the position of the character just BEFORE the
 * cursor
 * (null when the cursor is at the start of the line);
 * - bookmark: the position of one character, so it follows the text when the
 * text changes.
 */
public class TextEditor implements Editor {
    /** A named bookmark on one character. */
    private static class Bookmark {
        final String name;
        Position<Character> pos;

        public Bookmark(String name, Position<Character> pos) {
            this.name = name;
            this.pos = pos;
        }
    }

    private DynamicArray<PositionalList<Character>> lines;
    private int curLine; // index of the cursor's line
    private Position<Character> left; // char before the cursor; null = line start
    private DynamicArray<Bookmark> bookmarks;

    public TextEditor() {
        lines = new DynamicArray<>();
        lines.addLast(new LinkedPositionalList<>());
        curLine = 0;
        left = null;
        bookmarks = new DynamicArray<>();
    }

    /** The cursor's line. */
    private PositionalList<Character> line() {
        return lines.get(curLine);
    }

    // ------------------------------------------------------------ reading the text

    @Override
    public int lineCount() {
        return lines.size();
    }

    @Override
    public int lineCapacity() {
        return lines.capacity();
    }

    @Override
    public String lineText(int i) {
        PositionalList<Character> line = lines.get(i);
        StringBuilder sb = new StringBuilder();
        for (Character c : line) {
            sb.append(c);
        }
        return sb.toString();
    }

    @Override
    public int lineLength(int i) {
        return lines.get(i).size();
    }

    @Override
    public int cursorLine() {
        return curLine;
    }

    @Override
    public int cursorColumn() {
        if (left == null) {
            return 0;
        }

        int column = 0;
        for (Position<Character> p : line().positions()) {
            column++;
            if (p == left) {
                return column;
            }
        }

        return -1;
    }

    // ------------------------------------------------------------ moving the
    // cursor

    @Override
    public void moveLeft() {
        if (left == null) {
            if (curLine == 0) {
                return;
            }

            curLine--;

            if (line().size() != 0) {
                left = line().last();
            }
        } else {
            left = line().before(left);
        }
    }

    @Override
    public void moveRight() {
        if (left == null) {
            if (line().size() == 0) {
                if (curLine < lines.size() - 1) {
                    curLine++;
                }
            } else {
                left = line().first();
            }
        } else if (left == line().last()) {
            if (curLine < lines.size() - 1) {
                curLine++;
                left = null;
            }
        } else {
            left = line().after(left);
        }
    }

    @Override
    public void moveUp() {
        if (curLine == 0) {
            return;
        }

        int column = cursorColumn();
        curLine--;
        placeAtColumn(column);
    }

    @Override
    public void moveDown() {
        if (curLine == lines.size() - 1) {
            return;
        }

        int column = cursorColumn();
        curLine++;
        placeAtColumn(column);
    }

    @Override
    public void moveHome() {
        left = null;
    }

    @Override
    public void moveEnd() {
        if (line().size() == 0) {
            left = null;
        } else {
            left = line().last();
        }
    }

    @Override
    public void moveTo(int line, int column) {
        curLine = Math.max(0, Math.min(line, lines.size() - 1));
        placeAtColumn(column);
    }

    /**
     * Puts the cursor at column col of this line (at its end if the line is
     * shorter).
     */
    private void placeAtColumn(int column) {
        column = Math.max(0, Math.min(column, line().size()));

        if (column == 0) {
            left = null;
            return;
        }

        left = line().last();
        for (int i = line().size() - 1; i >= column; i--) {
            left = line().before(left);
        }
    }

    // ------------------------------------------------------------ editing

    @Override
    public void insertChar(char c) {
        if (c == '\n') {
            newLine();
        } else if (left == null) {
            left = line().addFirst(c);
        } else {
            left = line().addAfter(left, c);
        }
    }

    @Override
    public void newLine() {
        PositionalList<Character> newLine = new LinkedPositionalList<>();
        if (left == null) {
            newLine.appendAll(line());
            curLine++;
            lines.add(curLine, newLine);
        } else {
            newLine.appendAll(line().splitAfter(left));
            curLine++;
            lines.add(curLine, newLine);
            left = null;
        }
    }

    @Override
    public void backspace() {
        if (left == null) {
            if (curLine == 0) {
                return;
            }

            curLine--;

            if (line().size() != 0) {
                left = line().last();
            }

            line().appendAll(lines.get(curLine + 1));
            lines.remove(curLine + 1);
        } else {
            Position<Character> prev = line().before(left);
            line().remove(left);
            left = prev;
        }
    }

    @Override
    public void delete() {
        if (left == line().last()) {
            if (curLine == lines.size() - 1) {
                return;
            }
            line().appendAll(lines.get(curLine + 1));
            lines.remove(curLine + 1);
        } else {
            if (left == null) {
                line().remove(line().first());
            } else {
                line().remove(line().after(left));
            }
        }
    }

    // ------------------------------------------------------------ bookmarks

    /** Index of the bookmark with this name in the bookmarks array, or -1. */
    private int findBookmark(String name) {
        if (name == null) {
            return -1;
        }
        int index = 0;
        for (Bookmark bookmark : bookmarks) {
            if (bookmark.name.equals(name.trim())) {
                return index;
            }
            index++;
        }
        return -1;
    }

    /**
     * Index of the line that holds position p, or -1 if p is in no line (deleted).
     */
    private int lineOf(Position<Character> p) {
        int index = 0;
        for (PositionalList<Character> line : lines) {
            if (line.contains(p)) {
                return index;
            }
            index++;
        }
        return -1;
    }

    @Override
    public boolean addBookmark(String name) {
        if (name == null || name.trim().length() == 0 || line().size() == 0) {
            return false;
        }

        Position<Character> pos;
        if (left == null) {
            pos = line().first();
        } else if (left == line().last()) {
            pos = left;
        } else {
            pos = line().after(left);
        }

        int index = findBookmark(name.trim());
        if (index != -1) {
            bookmarks.get(index).pos = pos;
        } else {
            bookmarks.addLast(new Bookmark(name.trim(), pos));
        }
        return true;
    }

    @Override
    public boolean removeBookmark(String name) {
        int index = findBookmark(name);
        if (index == -1) {
            return false;
        }
        bookmarks.remove(index);
        return true;
    }

    @Override
    public boolean goToBookmark(String name) {
        int index = findBookmark(name);
        if (index == -1) {
            return false;
        }

        Position<Character> pos = bookmarks.get(index).pos;
        int line = lineOf(pos);
        if (line == -1) {
            return false;
        }

        curLine = line;
        left = line().before(pos);
        return true;
    }

    @Override
    public String[] bookmarkNames() {
        String[] names = new String[bookmarks.size()];
        int i = 0;
        for (Bookmark bookmark : bookmarks) {
            names[i++] = bookmark.name;
        }
        return names;
    }

    @Override
    public int bookmarkLine(String name) {
        int index = findBookmark(name);
        if (index == -1) {
            return -1;
        }

        int lineIndex = lineOf(bookmarks.get(index).pos);
        if (lineIndex == -1) {
            return -1;
        }

        return lineIndex;
    }

    // ------------------------------------------------------------ search and
    // statistics

    @Override
    public boolean find(String pattern) {
        if (pattern == null || pattern.length() == 0) {
            return false;
        }

        int startLine = curLine;
        int startColumn = cursorColumn();

        for (int i = startLine; i < lines.size(); i++) {
            PositionalList<Character> currentLine = lines.get(i);
            Iterator<Position<Character>> iterator = currentLine.positions().iterator();

            int column = 0;
            while (iterator.hasNext()) {
                Position<Character> position = iterator.next();

                if ((i > startLine || column > startColumn)
                        && matchesAt(currentLine, position, pattern)) {
                    curLine = i;
                    left = currentLine.before(position);
                    return true;
                }

                column++;
            }
        }

        for (int i = 0; i <= startLine; i++) {
            PositionalList<Character> currentLine = lines.get(i);
            Iterator<Position<Character>> iterator = currentLine.positions().iterator();

            int column = 0;
            while (iterator.hasNext()) {
                Position<Character> position = iterator.next();

                if ((i < startLine || column <= startColumn)
                        && matchesAt(currentLine, position, pattern)) {
                    curLine = i;
                    left = currentLine.before(position);
                    return true;
                }

                column++;
            }
        }

        return false;
    }

    /**
     * True if pattern appears in line starting at position start.
     */
    private boolean matchesAt(PositionalList<Character> line, Position<Character> start, String pattern) {
        Position<Character> p = start;
        for (int i = 0; i < pattern.length(); i++) {
            if (p == null) {
                return false;
            }
            if (p.getElement() != pattern.charAt(i)) {
                return false;
            }
            if (p == line.last()) {
                p = null;
            } else {
                p = line.after(p);
            }
        }
        return true;
    }

    @Override
    public int charCount() {
        int count = 0;
        for (PositionalList<Character> line : lines) {
            count += line.size();
        }
        return count;
    }

    @Override
    public int wordCount() {
        int count = 0;
        boolean inWord = false;

        Iterator<Character> iterator = iterator();
        while (iterator.hasNext()) {
            char c = iterator.next();
            if (Character.isWhitespace(c)) {
                inWord = false;
            } else if (!inWord) {
                count++;
                inWord = true;
            }
        }

        return count;
    }

    // ------------------------------------------------------------ whole text

    @Override
    public String getText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            for (Character character : lines.get(i)) {
                sb.append(character);
            }
        }
        return sb.toString();
    }

    @Override
    public void setText(String text) {
        while (bookmarks.size() > 0) {
            bookmarks.remove(bookmarks.size() - 1);
        }

        curLine = 0;
        left = null;

        while (lines.size() > 0) {
            lines.remove(lines.size() - 1);
        }

        PositionalList<Character> line = new LinkedPositionalList<>();
        lines.addLast(line);

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (c == '\n') {
                line = new LinkedPositionalList<>();
                lines.addLast(line);
            } else if (c == '\r') {
                continue;
            } else {
                line.addLast(c);
            }
        }
    }

    @Override
    public Iterator<Character> iterator() {
        return new TextIterator();
    }

    /**
     * Walks line by line; returns '\n' when it passes from one line to the next.
     */
    private class TextIterator implements Iterator<Character> {
        private int lineIndex = 0; // line being read
        private Iterator<Character> inLine = lines.get(0).iterator(); // walk in that line

        @Override
        public boolean hasNext() {
            return inLine.hasNext() || lineIndex < lines.size() - 1;
        }

        @Override
        public Character next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            if (inLine.hasNext()) {
                return inLine.next();
            }

            lineIndex++;
            inLine = lines.get(lineIndex).iterator();

            return '\n';
        }
    }
}
