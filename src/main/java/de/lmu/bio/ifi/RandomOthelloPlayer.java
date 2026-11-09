package de.lmu.bio.ifi;

import szte.mi.Move;
import szte.mi.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class RandomOthelloPlayer implements Player {

    private BitboardOthello board;
    private boolean isPlayerOne;
    private Random random;

    @Override
    public void init(int order, long t, Random rnd) {
        this.isPlayerOne = (order == 0);
        this.random = (rnd != null) ? rnd : new Random();
        this.board = new BitboardOthello();
    }

    @Override
    public Move nextMove(Move prevMove, long tOpponent, long t) {
        // 1. Zug des Gegners verarbeiten
        if (prevMove != null) {
            this.board.makeMove(prevMove.x, prevMove.y);
        }

        // 2. Gültige Bitmaske abfragen
        long legalMovesMask = this.board.getPossibleMovesBitmask(this.isPlayerOne);

        if (legalMovesMask == 0L) {
            return null; // Reglementär Passen
        }

        // 3. Alle möglichen Züge holen und mischen
        List<Move> legalMoves = extractMoves(legalMovesMask);
        Collections.shuffle(legalMoves, random);

        // 4. Den ersten funktionierenden Zug ausführen
        for (Move move : legalMoves) {
            if (this.board.makeMove(move.x, move.y)) {
                return move; // Zug war gültig und wurde auf dem Bitboard ausgeführt
            }
        }

        return null; // Notfall-Passen, falls kein Zug durchging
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