package de.lmu.bio.ifi;

public final class Bitboards {

    public static final int BOARD_SIZE = 8;
    public static final int SQUARES = 64;

    // the four corners  0 7  56  63
    public static final long CORNERS = (1L << 0) | (1L << 7) | (1L << 56) | (1L << 63);

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, -1, 1, -1, 1};

    public static long bitAt(int x, int y) {
        return 1L << (y * BOARD_SIZE + x);
    }

    public static boolean isOnBoard(int x, int y) {
        return x >= 0 && x < BOARD_SIZE && y >= 0 && y < BOARD_SIZE;
    }


    public static long flips(long mine, long theirs, int startX, int startY) {
        long moveBit = bitAt(startX, startY);
        if (((mine | theirs) & moveBit) != 0) {
            return 0L; // Feld is not emtpy
        }

        long allFlipped = 0L;
        for (int dir = 0; dir < 8; dir++) {
            int x = startX + DX[dir];
            int y = startY + DY[dir];
            long line = 0L;

            while (isOnBoard(x, y) && (theirs & bitAt(x, y)) != 0) {
                line |= bitAt(x, y);
                x += DX[dir];
                y += DY[dir];
            }

            if (isOnBoard(x, y) && (mine & bitAt(x, y)) != 0) {
                allFlipped |= line;
            }
        }
        return allFlipped;
    }


    public static long legalMoves(long mine, long theirs) {
        long occupied = mine | theirs;
        long moves = 0L;
        for (int y = 0; y < BOARD_SIZE; y++) {
            for (int x = 0; x < BOARD_SIZE; x++) {
                if ((occupied & bitAt(x, y)) == 0 && flips(mine, theirs, x, y) != 0) {
                    moves |= bitAt(x, y);
                }
            }
        }
        return moves;
    }
}