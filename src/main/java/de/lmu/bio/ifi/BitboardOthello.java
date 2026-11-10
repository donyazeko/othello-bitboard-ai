package de.lmu.bio.ifi;

public class BitboardOthello {

    private static final long NOT_A = 0xfefefefefefefefeL;
    private static final long NOT_H = 0x7f7f7f7f7f7f7f7fL;
    private static final int[]  SH = { 1, -1, 8, -8, 9, -9, 7, -7 };
    private static final long[] MK = { NOT_A, NOT_H, -1L, -1L, NOT_A, NOT_H, NOT_H, NOT_A };

    private long player1;
    private long player2;
    private boolean playerOneTurn;

    public long getPlayer1Board() { return player1; }
    public long getPlayer2Board() { return player2; }
    public boolean isPlayerOneTurn() { return playerOneTurn; }

    public void setBoards(long p1, long p2, boolean p1Turn) {
        this.player1 = p1;
        this.player2 = p2;
        this.playerOneTurn = p1Turn;
    }

    public BitboardOthello() {
        this.player1 = (1L << 28) | (1L << 35);
        this.player2 = (1L << 27) | (1L << 36);
        this.playerOneTurn = true;
    }

    public BitboardOthello copy() {
        BitboardOthello c = new BitboardOthello();
        c.setBoards(player1, player2, playerOneTurn);
        return c;
    }

    public static int toIndex(int x, int y) { return y * 8 + x; }

    private static long shift(long b, int s) { return s > 0 ? b << s : b >>> (-s); }

    public long getPossibleMovesBitmask(boolean isPlayerOne) {
        long p = isPlayerOne ? player1 : player2;
        long o = isPlayerOne ? player2 : player1;
        long empty = ~(p | o);
        long moves = 0L;
        for (int d = 0; d < 8; d++) {
            long c = shift(p, SH[d]) & MK[d] & o;
            while (c != 0) {
                moves |= shift(c, SH[d]) & MK[d] & empty;
                c = shift(c, SH[d]) & MK[d] & o;
            }
        }
        return moves;
    }

    private static long flips(long p, long o, long move) {
        long flipped = 0L;
        for (int d = 0; d < 8; d++) {
            long m = shift(move, SH[d]) & MK[d];
            long f = 0L;
            while (m != 0 && (m & o) != 0) {
                f |= m;
                m = shift(m, SH[d]) & MK[d];
            }
            if ((m & p) != 0) flipped |= f;
        }
        return flipped;
    }

    /** Checked move for the side whose turn it is. */
    public boolean makeMove(int x, int y) {
        if (x < 0 || x > 7 || y < 0 || y > 7) return false;
        long bit = 1L << toIndex(x, y);
        if (((player1 | player2) & bit) != 0) return false;
        long p = playerOneTurn ? player1 : player2;
        long o = playerOneTurn ? player2 : player1;
        if (flips(p, o, bit) == 0) return false;
        play(bit);
        return true;
    }

    /** Unchecked move (caller guarantees legality). Used inside the search. */
    public void play(long moveBit) {
        long p = playerOneTurn ? player1 : player2;
        long o = playerOneTurn ? player2 : player1;
        long f = flips(p, o, moveBit);
        p |= moveBit | f;
        o &= ~f;
        if (playerOneTurn) { player1 = p; player2 = o; }
        else               { player2 = p; player1 = o; }
        playerOneTurn = !playerOneTurn;
    }

    public void pass() { playerOneTurn = !playerOneTurn; }

    public int countStones(boolean isPlayerOne) {
        return Long.bitCount(isPlayerOne ? player1 : player2);
    }
}