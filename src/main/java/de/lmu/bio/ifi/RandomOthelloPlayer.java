package de.lmu.bio.ifi;

import szte.mi.Move;
import szte.mi.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RandomOthelloPlayer implements Player {

    private BitboardOthello board;
    private boolean isPlayerOne; // true = Spieler 1 (Schwarz / order 0), false = Spieler 2 (Weiß / order 1)
    private Random random;

    @Override
    public void init(int order, long t, Random rnd) {
        this.isPlayerOne = (order == 0);
        this.random = (rnd != null) ? rnd : new Random();
        this.board = new BitboardOthello(); // Erstellt das Standard-Startbrett
    }

    @Override
    public Move nextMove(Move prevMove, long tOpponent, long t) {
        // 1. Gegnerischen Zug verarbeiten (NUR wenn der Gegner NICHT gepasst hat)
        if (prevMove != null) {
            board.makeMove(prevMove.x, prevMove.y);
        }

        // 2. Gültige Bitmaske für die EIGENE Farbe abfragen
        long legalMovesMask = board.getPossibleMovesBitmask(this.isPlayerOne);

        // 3. Wenn keine Züge möglich sind -> Reglementär PASSEN (null zurückgeben)
        if (legalMovesMask == 0L) {
            return null;
        }

        // 4. Bitmaske in Zug-Liste umwandeln
        List<Move> legalMoves = extractMoves(legalMovesMask);

        // 5. Zufälligen (aber garantierten!) legalen Zug auswählen
        Move chosenMove = legalMoves.get(random.nextInt(legalMoves.size()));

        // 6. Eigenen Zug auf dem internen Bitboard ausführen & dem Server/GUI zurückgeben
        board.makeMove(chosenMove.x, chosenMove.y);
        return chosenMove;
    }

    private List<Move> extractMoves(long mask) {
        List<Move> moves = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            if ((mask & (1L << i)) != 0) {
                int x = i % 8;
                int y = i / 8;
                moves.add(new Move(x, y));
            }
        }
        return moves;
    }
}