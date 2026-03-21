package game2048;

import java.util.Formatter;
import java.util.Observable;

/**
 * The state of a game of 2048.
 *
 * @author yui morii
 */
public class Model extends Observable {
    /** Current contents of the board. */
    private Board board;
    /** Current score. */
    private int score;
    /** Maximum score so far. Updated when game ends. */
    private int maxScore;
    /** True iff game is ended. */
    private boolean gameOver;

    /*
     * Coordinate System: column C, row R of the board (where row 0,
     * column 0 is the lower-left corner of the board) will correspond
     * to board.tile(c, r). Be careful! It works like (x, y) coordinates.
     */

    /** Largest piece value. */
    public static final int MAX_PIECE = 2048;

    /**
     * A new 2048 game on a board of size SIZE with no pieces
     * and score 0.
     */
    public Model(int size) {
        board = new Board(size);
        score = maxScore = 0;
        gameOver = false;
    }

    /**
     * A new 2048 game where RAWVALUES contain the values of the tiles
     * (0 if null). VALUES is indexed by (row, col) with (0, 0) corresponding
     * to the bottom-left corner. Used for testing purposes.
     */
    public Model(int[][] rawValues, int score, int maxScore, boolean gameOver) {
        int size = rawValues.length;
        board = new Board(rawValues, score);
        this.score = score;
        this.maxScore = maxScore;
        this.gameOver = gameOver;
    }

    /**
     * Return the current Tile at (COL, ROW), where 0 <= ROW < size(),
     * 0 <= COL < size(). Returns null if there is no tile there.
     * Used for testing. Should be deprecated and removed.
     */
    public Tile tile(int col, int row) {
        return board.tile(col, row);
    }

    /**
     * Return the number of squares on one side of the board.
     * Used for testing. Should be deprecated and removed.
     */
    public int size() {
        return board.size();
    }

    /**
     * Return true iff the game is over (there are no moves, or
     * there is a tile with value 2048 on the board).
     */
    public boolean gameOver() {
        checkGameOver();
        if (gameOver) {
            maxScore = Math.max(score, maxScore);
        }
        return gameOver;
    }

    /** Return the current score. */
    public int score() {
        return score;
    }

    /** Return the current maximum game score (updated at end of game). */
    public int maxScore() {
        return maxScore;
    }

    /** Clear the board to empty and reset the score. */
    public void clear() {
        score = 0;
        gameOver = false;
        board.clear();
        setChanged();
    }

    /**
     * Add TILE to the board. There must be no Tile currently at the
     * same position.
     */
    public void addTile(Tile tile) {
        board.addTile(tile);
        checkGameOver();
        setChanged();
    }

    /**
     * Tilt the board toward SIDE. Return true iff this changes the board.
     * 1. If two Tile objects are adjacent in the direction of motion and have
     * the same value, they are merged into one Tile of twice the original
     * value and that new value is added to the score instance variable
     * 2. A tile that is the result of a merge will not merge again on that
     * tilt. So each move, every tile will only ever be part of at most one
     * merge (perhaps zero).
     * 3. When three adjacent tiles in the direction of motion have the same
     * value, then the leading two tiles in the direction of motion merge,
     * and the trailing tile does not.
     */
    public boolean tilt(Side side) {
        boolean changed = false;

        // Before performing a tilt operation, set the board's perspective
        // so that SIDE is treated as north.
        board.setViewingPerspective(side);

        /*
         *
         * | | <- row 3 (top)
         * | 4| <- row 2
         * | | <- row 1
         * | 2| <- row 0 (bottom)
         * 1. Loop through all columns.
         * 2. For each column, scan rows from top to bottom, starting at size() - 1.
         *    Reasons for this order:
         *    - Process higher tiles first.
         *    - Avoid moving the same tile multiple times.
         *    - Preserve the correct merge behavior.
         * 3. For each non-empty tile, currentTile:
         *    a. Initialize the destination row: targetRow = row.
         *    b. Scan upward from r = row + 1 to board.size() - 1.
         *       - Case 1: the square above is empty -> update targetRow and continue.
         *       - Case 2: the square above has the same value -> set targetRow and stop.
         *       - Case 3: the square above has a different value -> stop because it blocks movement.
         *    c. If targetRow != row, perform the move.
         *       - board.move() returns true if a merge happens.
         *       - board.move() returns false if it is only a move.
         *    d. If a merge happens, add the merged tile value to the score.
         * Key point for Rule 2:
         *    - A tile that has already merged cannot merge again during the same tilt.
         *    - Scanning from top to bottom ensures each tile is handled at most once.
         */

        // Outer loop: iterate through every column on the board.
        for (int col = 0; col < board.size(); col++) {

            /*
             * Create a set for the current column to record which rows
             * have already participated in a merge.
             * This set is column-specific because the merge rule is enforced
             * independently within each column during a single tilt.
             */
            java.util.Set<Integer> mergedThisColumn = new java.util.HashSet<>();

            // Inner loop: scan the current column from top to bottom
            // to preserve the correct processing order.
            for (int row = board.size() - 1; row >= 0; row--) {

                // Get the tile at the current position.
                Tile currentTile = board.tile(col, row);

                // Skip empty positions.
                if (currentTile == null) {
                    continue;
                }

                /*
                 * Find the target position for the current tile.
                 * The target can be:
                 * 1. The farthest reachable empty square.
                 * 2. A square with the same value that allows a merge.
                 * 3. The original square if no movement is possible.
                 */
                int targetRow = row;

                /*
                 * Scan all positions above the current tile.
                 * The loop runs from row + 1 to board.size() - 1.
                 */
                for (int r = row + 1; r < board.size(); r++) {

                    // Get the tile at the square above.
                    Tile aboveTile = board.tile(col, r);

                    /*
                     * Case 1: the square above is empty.
                     * Meaning: the current tile can move into that position.
                     * Action: update targetRow and continue scanning upward.
                     */
                    if (aboveTile == null) {
                        targetRow = r;
                    }

                    /*
                     * Case 2: the square above contains a tile with the same value.
                     * Meaning: the current tile may merge with that tile.
                     * Action: set targetRow and stop scanning.
                     */
                    else if (aboveTile.value() == currentTile.value()) {
                        /*
                         * Key Rule 2 check:
                         * The merge is allowed only if the tile above has not already
                         * been part of a merge during this tilt.
                         */
                        if (!mergedThisColumn.contains(r)) {
                            // Merge is allowed.
                            targetRow = r;
                            break;
                        } else {
                            // The tile above is already a merge result and cannot merge again.
                            break;
                        }
                    }

                    /*
                     * Case 3: the square above contains a different value.
                     * Meaning: movement is blocked.
                     * Action: stop scanning.
                     */
                    else {
                        break;
                    }
                }

                /*
                 * If targetRow != row, the tile found a new destination.
                 */
                if (targetRow != row) {

                    /*
                     * Perform the move.
                     * board.move() returns:
                     * - true if a merge occurs
                     * - false if the tile only moves
                     */
                    boolean isMerge = board.move(col, targetRow, currentTile);

                    // Record that the board changed.
                    changed = true;

                    /*
                     * If a merge happened, add the merged tile value to the score.
                     */
                    if (isMerge) {
                        Tile mergedTile = board.tile(col, targetRow);
                        score += mergedTile.value();

                        // Mark this row as already merged in the current column.
                        mergedThisColumn.add(targetRow);
                    }
                }
            }
        }

        // Restore the default viewing perspective.
        board.setViewingPerspective(Side.NORTH);

        // Check whether the game is over.
        checkGameOver();

        /*
         * If the board changed:
         * 1. Notify observers.
         * 2. Return true.
         * Otherwise, return false.
         */
        if (changed) {
            setChanged();
            return true;
        }

        return false;
    }

    /**
     * Checks if the game is over and sets the gameOver variable
     * appropriately.
     */
    private void checkGameOver() {
        gameOver = checkGameOver(board);
    }

    /** Determine whether game is over. */
    private static boolean checkGameOver(Board b) {
        return maxTileExists(b) || !atLeastOneMoveExists(b);
    }

    /**
     * Returns true if at least one space on the Board is empty.
     * Empty spaces are stored as null.
     */
    public static boolean emptySpaceExists(Board b) {
        /*
         * Return true if there is at least one empty space on the board.
         * Empty spaces are stored as null.
         */
        for (int col = 0; col < b.size(); col++) {
            for (int row = 0; row < b.size(); row++) {
                if (b.tile(col, row) == null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns true if any tile is equal to the maximum valid value.
     * Maximum valid value is given by MAX_PIECE. Note that
     * given a Tile object t, we get its value with t.value().
     */
    public static boolean maxTileExists(Board b) {
        /*
         * Returns true if any tile is equal to the maximum valid value.
         * Since Board implements Iterable, we can use the for-each syntax sugar.
         * We do not rely on nulls being absent, so we still keep the null check.
         */
        for (Tile t : b) {
            if (t != null && t.value() == MAX_PIECE) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns true if there are any valid moves on the board.
     * There are two ways that there can be valid moves:
     * 1. There is at least one empty space on the board.
     * 2. There are two adjacent tiles with the same value.
     */
    public static boolean atLeastOneMoveExists(Board b) {

        /* Step 1: If there is space, a move is definitely possible. */
        if (emptySpaceExists(b)) {
            return true;
        }

        /* Step 2: No spaces remain, so check for adjacent equal tiles. */
        int size = b.size();

        for (int col = 0; col < size; col++) {
            for (int row = 0; row < size; row++) {

                Tile t = b.tile(col, row);

                /* t should not be null here, but keep the check for safety. */
                if (t == null) {
                    continue; // Avoid NullPointerException.
                }

                /* Check the tile on the right to avoid duplicate left-side checks. */
                if (col < size - 1) {
                    Tile right = b.tile(col + 1, row);
                    if (right != null && right.value() == t.value()) {
                        return true;
                    }
                }

                /* Check the tile above to avoid redundant downward checks. */
                if (row < size - 1) {
                    Tile up = b.tile(col, row + 1);
                    if (up != null && up.value() == t.value()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    /* Returns the model as a string, used for debugging. */
    public String toString() {
        Formatter out = new Formatter();
        out.format("%n[%n");
        for (int row = size() - 1; row >= 0; row -= 1) {
            for (int col = 0; col < size(); col += 1) {
                if (tile(col, row) == null) {
                    out.format("|    ");
                } else {
                    out.format("|%4d", tile(col, row).value());
                }
            }
            out.format("|%n");
        }
        String over = gameOver() ? "over" : "not over";
        out.format("] %d (max: %d) (game is %s) %n", score(), maxScore(), over);
        return out.toString();
    }

    @Override
    /* Returns whether two models are equal. */
    public boolean equals(Object o) {
        if (o == null) {
            return false;
        } else if (getClass() != o.getClass()) {
            return false;
        } else {
            return toString().equals(o.toString());
        }
    }

    @Override
    /* Returns hash code of Model's string. */
    public int hashCode() {
        return toString().hashCode();
    }
}
