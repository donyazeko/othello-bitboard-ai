package de.lmu.bio.ifi;

import szte.mi.Move;
import java.util.List;

public class Runner {

    public static void main(String[] args) {
        OthelloGame game = new OthelloGame();
        BitboardOthello bitboardGame= new BitboardOthello();

        // gegebene Zugsequenz: (x/y)
        int[][] moves = {
                {5, 4},
                {5, 3},
                {4, 2},
                {5, 5},
                {2, 4},
                {2, 3},
                {1, 2}
        };

        boolean currentPlayerOne = true; //play1 X begins

        System.out.println("othello game start: ");
        System.out.println(game.toString());
        System.out.println();

        for (int[] move : moves) {
            int x = move[0];
            int y = move[1];

            // 1.moegliche Züge VOR dem Ausführen ausgeben
            List<Move> possible = game.getPossibleMoves(currentPlayerOne);
            System.out.print("possible moves for " + (currentPlayerOne ? "Player 1 (X)" : "Player 2 (O)") + ": ");
            if (possible != null) {
                for (Move m : possible) {
                    System.out.print("(" + m.x + "/" + m.y + ") ");
                }
                System.out.println();
            }


            // 2. Zug ausführen aUF BEIDEN MODELLE
            boolean success = game.makeMove(currentPlayerOne, x, y);
            boolean bitboardSuccess = bitboardGame.makeMove(x, y);
            System.out.println("move: (" + x + "/" + y + ") was played: " + success);

            // 3. Spielfeld nach dem Zug ausgeben
            System.out.println(game.toString());

            // 4. Bitboard-Vergleichsprüfung im Hintergrund
            int p1Array = countChar(game.toString(), 'X');
            int p2Array = countChar(game.toString(), 'O');
            int p1Bitboard = bitboardGame.countStones(true);
            int p2Bitboard = bitboardGame.countStones(false);

            if (p1Array != p1Bitboard || p2Array != p2Bitboard || success != bitboardSuccess) {
                System.err.println("⚠️ ACHTUNG: Abweichung im Bitboard bei Zug (" + x + "/" + y + ")!");
                System.err.printf("Array: X=%d O=%d | Bitboard: X=%d O=%d\n", p1Array, p2Array, p1Bitboard, p2Bitboard);
            } else {
                System.out.println("✓ Bitboard synchron (X: " + p1Bitboard + ", O: " + p2Bitboard + ")");
            }
            System.out.println();

            // 5. Spieler wechseln
            currentPlayerOne = !currentPlayerOne;
        }

        System.out.println("Spielstatus am Ende: " + game.gameStatus());
    }
    private static int countChar(String str, char target) {
        int count = 0;
        for (char c : str.toCharArray()) {
            if (c == target) count++;
        }
        return count;
    }
}

