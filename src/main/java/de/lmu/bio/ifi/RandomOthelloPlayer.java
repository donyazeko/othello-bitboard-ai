package de.lmu.bio.ifi;

import szte.mi.Move;
import szte.mi.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RandomOthelloPlayer implements Player {

    private BitboardOthello board;
    private boolean isPlayerOne;
    private static final int MAX_DEPTH = 5; // Suchtiefe für Minimax

    // Positional Matrix (Corners high, X-squares low)
    private static final int[] WEIGHTS = {
            100, -20,  10,   5,   5,  10, -20, 100,
            -20, -50,  -2,  -2,  -2,  -2, -50, -20,
            10,  -2,  -1,  -1,  -1,  -1,  -2,  10,
            5,  -2,  -1,  -1,  -1,  -1,  -2,   5,
            5,  -2,  -1,  -1,  -1,  -1,  -2,   5,
            10,  -2,  -1,  -1,  -1,  -1,  -2,  10,
            -20, -50,  -2,  -2,  -2,  -2, -50, -20,
            100, -20,  10,   5,   5,  10, -20, 100
    };

    @Override
    public void init(int order, long t, Random rnd) {
        this.isPlayerOne = (order == 0);
        this.board = new BitboardOthello();
    }

    @Override
    public Move nextMove(Move prevMove, long tOpponent, long t) {
        if (prevMove != null) {
            this.board.makeMove(prevMove.x, prevMove.y);
        }

        long legalMovesMask = this.board.getPossibleMovesBitmask(this.isPlayerOne);
        if (legalMovesMask == 0L) {
            return null; // Passen
        }

        List<Move> legalMoves = extractMoves(legalMovesMask);
        Move bestMove = null;
        int bestValue = Integer.MIN_VALUE;

        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        for (Move move : legalMoves) {
            BitboardOthello clone = cloneBoard(this.board);
            clone.makeMove(move.x, move.y);

            int value = minimax(clone, MAX_DEPTH - 1, alpha, beta, false);
            if (value > bestValue) {
                bestValue = value;
                bestMove = move;
            }
            alpha = Math.max(alpha, bestValue);
        }

        if (bestMove != null) {
            this.board.makeMove(bestMove.x, bestMove.y);
            return bestMove;
        }

        Move fallback = legalMoves.get(0);
        this.board.makeMove(fallback.x, fallback.y);
        return fallback;
    }

    private int minimax(BitboardOthello currentBoard, int depth, int alpha, int beta, boolean isMaximizing) {
        boolean currentTurnPlayerOne = isMaximizing ? this.isPlayerOne : !this.isPlayerOne;
        long movesMask = currentBoard.getPossibleMovesBitmask(currentTurnPlayerOne);

        if (depth == 0 || movesMask == 0L) {
            return evaluateBoard(currentBoard);
        }

        List<Move> moves = extractMoves(movesMask);

        if (isMaximizing) {
            int maxEval = Integer.MIN_VALUE;
            for (Move move : moves) {
                BitboardOthello nextBoard = cloneBoard(currentBoard);
                nextBoard.makeMove(move.x, move.y);
                int eval = minimax(nextBoard, depth - 1, alpha, beta, false);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha) break; // Alpha Cutoff
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Move move : moves) {
                BitboardOthello nextBoard = cloneBoard(currentBoard);
                nextBoard.makeMove(move.x, move.y);
                int eval = minimax(nextBoard, depth - 1, alpha, beta, true);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha) break; // Beta Cutoff
            }
            return minEval;
        }
    }

    private int evaluateBoard(BitboardOthello b) {
        int score = 0;
        for (int i = 0; i < 64; i++) {
            long mask = 1L << i;
            if ((b.getPlayer1Board() & mask) != 0) {
                score += this.isPlayerOne ? WEIGHTS[i] : -WEIGHTS[i];
            } else if ((b.getPlayer2Board() & mask) != 0) {
                score += this.isPlayerOne ? -WEIGHTS[i] : WEIGHTS[i];
            }
        }
        return score;
    }

    private List<Move> extractMoves(long mask) {
        List<Move> moves = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            if ((mask & (1L << i)) != 0) {
                moves.add(new Move(i % 8, i / 8));
            }
        }
        return moves;
    }

    private BitboardOthello cloneBoard(BitboardOthello original) {
        BitboardOthello copy = new BitboardOthello();
        copy.setBoards(original.getPlayer1Board(), original.getPlayer2Board(), original.isPlayerOneTurn());
        return copy;
    }
}