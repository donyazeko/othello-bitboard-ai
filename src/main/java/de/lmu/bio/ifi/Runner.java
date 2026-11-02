package de.lmu.bio.ifi;

import szte.mi.Move;
import java.util.List;

public class Runner {

    public static void main(String[] args) {
        OthelloGame game = new OthelloGame();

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

            // 1.Mögliche Züge VOR dem Ausführen ausgeben
            List<Move> possible = game.getPossibleMoves(currentPlayerOne);
            System.out.print("possible moves for " + (currentPlayerOne ? "Player 1 (X)" : "Player 2 (O)") + ": ");
            if (possible != null) {
                for (Move m : possible) {
                    System.out.print("(" + m.x + "/" + m.y + ") ");
                }
                System.out.println();
            }


            // 2. Zug ausführen
            boolean success = game.makeMove(currentPlayerOne, x, y);
            System.out.println("move: (" + x + "/" + y + ") was played: " + success);

            // 3. Spielfeld nach dem Zug ausgeben
            System.out.println(game.toString());

            // 4. Spieler wechseln
            currentPlayerOne = !currentPlayerOne;
        }

        System.out.println("Spielstatus am Ende: " + game.gameStatus());
    }
}

