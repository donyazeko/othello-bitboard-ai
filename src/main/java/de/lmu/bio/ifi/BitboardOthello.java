package de.lmu.bio.ifi;

public class BitboardOthello {

    private long player1; // Schwarz / X (Bit = 1)
    private long player2; // Weiß / O   (Bit = 1)
    private boolean playerOneTurn;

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

        // Maske um Überlappungen an den Rändern (Links/Rechts) zu verhindern
        long notA = 0xfefefefefefefefeL; // Blendet Spalte A aus
        long notH = 0x7f7f7f7f7f7f7f7fL; // Blendet Spalte H aus

        // 8 Richtungen prüfen (Shift-Weiten: 1=Rechts/Links, 8=Unten/Oben, 7/9=Diagonalen)
        int[] shifts = {1, 7, 8, 9};
        long[] masks = {notH, notA, 0xffffffffffffffffL, notH};

        // Rechts/Links/Oben/Unten/Diagonalen durchgehen
        for (int i = 0; i < 4; i++) {
            int dir = shifts[i];
            long mask = masks[i];

            // Positive Richtung (z.B. nach rechts / unten)
            long candidates = (p << dir) & mask & o;
            while (candidates != 0) {
                long next = (candidates << dir) & mask & o;
                legalMoves |= (candidates << dir) & mask & empty;
                candidates = next;
            }

            // Negative Richtung (z.B. nach links / oben)
            candidates = (p >>> dir) & mask & o;
            while (candidates != 0) {
                long next = (candidates >>> dir) & mask & o;
                legalMoves |= (candidates >>> dir) & mask & empty;
                candidates = next;
            }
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