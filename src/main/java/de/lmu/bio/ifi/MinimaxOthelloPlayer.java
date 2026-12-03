package de.lmu.bio.ifi;

import szte.mi.Move;
import szte.mi.Player;

import java.util.Random;


public class MinimaxOthelloPlayer implements Player {

    private static final long DEFAULT_CLOCK_MS = 10_000;  // used if the caller reports no time
    private static final long SAFETY_MARGIN_MS = 150;
    private static final long MIN_BUDGET_MS = 20;
    private static final long MAX_BUDGET_MS = 8_000;

    private final Evaluator evaluator;
    private BitboardOthello board;
    private Search engine;
    private boolean isPlayerOne;

    public MinimaxOthelloPlayer() {
        this(new Evaluator());
    }


    MinimaxOthelloPlayer(Evaluator evaluator) {
        this.evaluator = evaluator;
    }

    @Override
    public void init(int order, long t, Random rnd) {
        this.isPlayerOne = (order == 0);
        this.board = new BitboardOthello();
        this.engine = new Search(evaluator);
    }

    @Override
    public Move nextMove(Move prevMove, long tOpponent, long t) {
        if (prevMove != null) {
            board.play(!isPlayerOne, prevMove.x, prevMove.y);
        }
        // prevMove == null means "opponent passed" or "I move first": nothing to apply either way.

        long legal = board.legalMoves(isPlayerOne);
        if (legal == 0) {
            return null; // pass
        }

        long budget = thinkingTimeMs(t, board.emptyCount());
        int square = engine.findBestMove(board.discs(isPlayerOne), board.discs(!isPlayerOne), budget);
        if ((legal & (1L << square)) == 0) {
            square = Long.numberOfTrailingZeros(legal); // defensive: never return an illegal move
        }

        int x = BitboardOthello.xOf(square);
        int y = BitboardOthello.yOf(square);
        board.play(isPlayerOne, x, y);
        return new Move(x, y);
    }


    private static long thinkingTimeMs(long remainingMs, int emptySquares) {
        long usable = (remainingMs <= 0 ? DEFAULT_CLOCK_MS : remainingMs) - SAFETY_MARGIN_MS;
        int myMovesLeft = Math.max(1, emptySquares / 2);
        long budget = usable * 2 / (myMovesLeft + 2);
        budget = Math.max(MIN_BUDGET_MS, Math.min(MAX_BUDGET_MS, budget));
        return Math.min(budget, Math.max(1, usable));
    }
}
