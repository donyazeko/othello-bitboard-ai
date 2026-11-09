package de.lmu.bio.ifi;

public class BitboardOthello {

    private long player1; // Schwarz / X (Bit = 1)
    private long player2; // Weiß / O   (Bit = 1)
    private boolean playerOneTurn;
    public long getPlayer1Board() { return this.player1; }
    public long getPlayer2Board() { return this.player2; }
    public boolean isPlayerOneTurn() { return this.playerOneTurn; }

    public void setBoards(long p1, long p2, boolean p1Turn) {
        this.player1 = p1;
        this.player2 = p2;
        this.playerOneTurn = p1Turn;
    }

    public BitboardOthello() {
        // Startaufstellung: D4(27)=O, E4(28)=X, D5(35)=X, E5(36)=O
        this.player1 = (1L << 28) | (1L << 35);
        this.player2 = (1L << 27) | (1L << 36);
        this.playerOneTurn = true;
    }

    public static int toIndex(int x, int y) {
        return y * 8 + x;
    }

    // 1. Berechnet eine Bitmaske aller gültigen Züge für den aktuellen Spieler
    public long getPossibleMovesBitmask(boolean isPlayerOne) {
        long p = isPlayerOne ? player1 : player2;
        long o = isPlayerOne ? player2 : player1;
        long empty = ~(player1 | player2);
        long legalMoves = 0L;

        long notA = 0xfefefefefefefefeL; // Verhindert Umbruch über den linken Rand
        long notH = 0x7f7f7f7f7f7f7f7fL; // Verhindert Umbruch über den rechten Rand

        // 1. Nach Rechts (Shift +1)
        long candidates = (p << 1) & notA & o;
        while (candidates != 0) {
            legalMoves |= (candidates << 1) & notA & empty;
            candidates = (candidates << 1) & notA & o;
        }

        // 2. Nach Links (Shift -1 / >>> 1)
        candidates = (p >>> 1) & notH & o;
        while (candidates != 0) {
            legalMoves |= (candidates >>> 1) & notH & empty;
            candidates = (candidates >>> 1) & notH & o;
        }

        // 3. Nach Unten (Shift +8)
        candidates = (p << 8) & o;
        while (candidates != 0) {
            legalMoves |= (candidates << 8) & empty;
            candidates = (candidates << 8) & o;
        }

        // 4. Nach Oben (Shift -8 / >>> 8)
        candidates = (p >>> 8) & o;
        while (candidates != 0) {
            legalMoves |= (candidates >>> 8) & empty;
            candidates = (candidates >>> 8) & o;
        }

        // 5. Diagonal Unten-Rechts (Shift +9)
        candidates = (p << 9) & notA & o;
        while (candidates != 0) {
            legalMoves |= (candidates << 9) & notA & empty;
            candidates = (candidates << 9) & notA & o;
        }

        // 6. Diagonal Oben-Links (Shift -9 / >>> 9)
        candidates = (p >>> 9) & notH & o;
        while (candidates != 0) {
            legalMoves |= (candidates >>> 9) & notH & empty;
            candidates = (candidates >>> 9) & notH & o;
        }

        // 7. Diagonal Unten-Links (Shift +7)
        candidates = (p << 7) & notH & o;
        while (candidates != 0) {
            legalMoves |= (candidates << 7) & notH & empty;
            candidates = (candidates << 7) & notH & o;
        }

        // 8. Diagonal Oben-Rechts (Shift -7 / >>> 7)
        candidates = (p >>> 7) & notA & o;
        while (candidates != 0) {
            legalMoves |= (candidates >>> 7) & notA & empty;
            candidates = (candidates >>> 7) & notA & o;
        }

        return legalMoves;
    }
    // 2. Zug ausführen & Steine flippen
    public boolean makeMove(int x, int y) {
        int bitIndex = toIndex(x, y);
        long moveBit = 1L << bitIndex;

        long legalMoves = getPossibleMovesBitmask(playerOneTurn);
        if ((legalMoves & moveBit) == 0) {
            return false; // Ungültiger Zug
        }

        long myBoard = playerOneTurn ? player1 : player2;
        long oppBoard = playerOneTurn ? player2 : player1;
        long flipped = 0L;

        // In alle 8 Richtungen flippen
        int[] dirShifts = {1, -1, 8, -8, 7, -7, 9, -9};
        for (int dir : dirShifts) {
            long currentFlipped = 0L;
            int step = 1;
            while (true) {
                int targetIndex = bitIndex + step * dir;
                if (targetIndex < 0 || targetIndex >= 64) break;

                // Rand-Checks für horizontale & diagonale Moves
                int currX = targetIndex % 8;
                int prevX = (targetIndex - dir) % 8;
                if (Math.abs(currX - prevX) > 1) break;

                long mask = 1L << targetIndex;
                if ((oppBoard & mask) != 0) {
                    currentFlipped |= mask;
                } else if ((myBoard & mask) != 0) {
                    flipped |= currentFlipped;
                    break;
                } else {
                    break; // Leeres Feld
                }
                step++;
            }
        }

        // Bitboards nach dem Flip aktualisieren
        myBoard |= moveBit | flipped;
        oppBoard &= ~flipped;

        if (playerOneTurn) {
            player1 = myBoard;
            player2 = oppBoard;
        } else {
            player2 = myBoard;
            player1 = oppBoard;
        }

        playerOneTurn = !playerOneTurn;
        return true;
    }

    public int countStones(boolean isPlayerOne) {
        return Long.bitCount(isPlayerOne ? player1 : player2);
    }
}