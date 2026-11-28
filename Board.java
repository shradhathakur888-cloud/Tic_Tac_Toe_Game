package crosswire;

import java.util.Arrays;

/** Pure game model: a 3x3 grid, move validation, win and draw detection. */
final class Board {
    static final char EMPTY = ' ';
    private static final int[][] LINES = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}
    };

    private final char[] cells = new char[9];

    Board() { reset(); }

    void reset() { Arrays.fill(cells, EMPTY); }

    char get(int i) { return cells[i]; }

    boolean isFree(int i) { return i >= 0 && i < 9 && cells[i] == EMPTY; }

    boolean place(int i, char mark) {
        if (!isFree(i)) return false;
        cells[i] = mark;
        return true;
    }

    /** @return the three winning cell indexes, or null when nobody has won. */
    int[] winningLine() {
        for (int[] l : LINES) {
            char c = cells[l[0]];
            if (c != EMPTY && c == cells[l[1]] && c == cells[l[2]]) return l;
        }
        return null;
    }

    boolean isFull() {
        for (char c : cells) if (c == EMPTY) return false;
        return true;
    }
}
