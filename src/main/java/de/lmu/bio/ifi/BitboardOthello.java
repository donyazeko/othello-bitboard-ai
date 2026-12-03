package de.lmu.bio.ifi;


public final class BitboardOthello {

    // Start position: D4 = white (player 2) E4 = black (player 1)  D5 = black  E5 = white.
    private static final int D4 = 27, E4 = 28, D5 = 35, E5 = 36;

    private long player1 = (1L << E4) | (1L << D5);
    private long player2 = (1L << D4) | (1L << E5);

    public long discs(boolean playerOne) {
        return playerOne ? player1 : player2;
    }

    public long legalMoves(boolean playerOne) {
        return Bitboards.legalMoves(discs(playerOne), discs(!playerOne));
    }

    public int emptyCount() {
        return Bitboards.SQUARES - Long.bitCount(player1 | player2);
    }


    public boolean play(boolean playerOne, int x, int y) {
        if (x < 0 || x >= Bitboards.BOARD_SIZE || y < 0 || y >= Bitboards.BOARD_SIZE) {
            return false;
        }
        long bit = 1L << squareOf(x, y);
        long mine = discs(playerOne);
        long theirs = discs(!playerOne);
        if (((mine | theirs) & bit) != 0) {
            return false;
        }
        long flipped = Bitboards.flips(mine, theirs, x,y );
        if (flipped == 0) {
            return false;
        }
        mine |= bit | flipped;
        theirs &= ~flipped;
        player1 = playerOne ? mine : theirs;
        player2 = playerOne ? theirs : mine;
        return true;
    }

    public static int squareOf(int x, int y) {
        return y * Bitboards.BOARD_SIZE + x;
    }

    public static int xOf(int square) {
        return square % Bitboards.BOARD_SIZE;
    }

    public static int yOf(int square) {
        return square / Bitboards.BOARD_SIZE;
    }
}
