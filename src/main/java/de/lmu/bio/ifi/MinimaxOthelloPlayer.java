package de.lmu.bio.ifi;

import szte.mi.Move;
import szte.mi.Player;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;

public class MinimaxOthelloPlayer implements Player {

    private static final int ENDGAME_THRESHOLD = 14;
    private static final int INF = 10_000_000;
    private static final int WIN = 100_000;

    private static final int[] WEIGHTS = {
            500, -150,  30,  10,  10,  30, -150, 500,
            -150, -250,  -5,  -5,  -5,  -5, -250, -150,
            30,   -5,  15,   3,   3,  15,   -5,   30,
            10,   -5,   3,   2,   2,   3,   -5,   10,
            10,   -5,   3,   2,   2,   3,   -5,   10,
            30,   -5,  15,   3,   3,  15,   -5,   30,
            -150, -250,  -5,  -5,  -5,  -5, -250, -150,
            500, -150,  30,  10,  10,  30, -150, 500
    };

    /** Square indices sorted by weight (best first) -> static move ordering, no allocation. */
    private static final int[] ORDER = buildOrder();
    /** For X/C squares: index of their corner, otherwise -1. */
    private static final int[] CORNER_OF = buildCornerOf();

    private static int[] buildOrder() {
        Integer[] a = new Integer[64];
        for (int i = 0; i < 64; i++) a[i] = i;
        Arrays.sort(a, Comparator.comparingInt(i -> -WEIGHTS[i]));
        int[] r = new int[64];
        for (int i = 0; i < 64; i++) r[i] = a[i];
        return r;
    }

    private static int[] buildCornerOf() {
        int[] c = new int[64];
        Arrays.fill(c, -1);
        int[][] map = { {0, 1, 8, 9}, {7, 6, 15, 14}, {56, 48, 57, 49}, {63, 55, 62, 54} };
        for (int[] g : map) for (int k = 1; k < 4; k++) c[g[k]] = g[0];
        return c;
    }

    private BitboardOthello board;
    private boolean isPlayerOne;
    private long deadline;
    private boolean aborted;
    private long nodes;

    @Override
    public void init(int order, long t, Random rnd) {
        this.isPlayerOne = (order == 0);
        this.board = new BitboardOthello();
    }

    @Override
    public Move nextMove(Move prevMove, long tOpponent, long t) {
        long p1 = board.getPlayer1Board(), p2 = board.getPlayer2Board();

        // Apply opponent's move (if any) with the turn set explicitly -> immune to passes.
        if (prevMove != null) {
            board.setBoards(p1, p2, !isPlayerOne);
            board.makeMove(prevMove.x, prevMove.y);
        }
        board.setBoards(board.getPlayer1Board(), board.getPlayer2Board(), isPlayerOne);

        long legal = board.getPossibleMovesBitmask(isPlayerOne);
        if (legal == 0L) return null; // pass

        int best = -1;
        for (int idx : ORDER) if ((legal & (1L << idx)) != 0) { best = idx; break; }
        if (Long.bitCount(legal) == 1) return commit(best);

        int empty = 64 - Long.bitCount(board.getPlayer1Board() | board.getPlayer2Board());
        int maxDepth = (empty <= ENDGAME_THRESHOLD) ? empty : 64;

        long budgetMs = (t <= 0) ? 1000 : Math.min(5000, t / (empty / 2 + 2));
        budgetMs = Math.max(50, budgetMs);
        deadline = System.nanoTime() + budgetMs * 1_000_000L;
        aborted = false;
        nodes = 0;

        for (int depth = 1; depth <= maxDepth; depth++) {
            int bestIdx = -1, bestVal = -INF, alpha = -INF;

            // previous best first, then static order
            int[] order = new int[64];
            int n = 0;
            if (legal != 0 && (legal & (1L << best)) != 0) order[n++] = best;
            for (int idx : ORDER) if ((legal & (1L << idx)) != 0 && idx != best) order[n++] = idx;

            for (int i = 0; i < n; i++) {
                BitboardOthello child = board.copy();
                child.play(1L << order[i]);
                int v = search(child, depth - 1, alpha, INF);
                if (aborted) break;
                if (v > bestVal) { bestVal = v; bestIdx = order[i]; }
                alpha = Math.max(alpha, bestVal);
            }
            if (aborted) break;           // discard incomplete iteration
            best = bestIdx;
            if (bestVal >= WIN) break;    // proven win
        }
        return commit(best);
    }

    private Move commit(int idx) {
        board.play(1L << idx);
        return new Move(idx % 8, idx / 8);
    }

    private int search(BitboardOthello b, int depth, int alpha, int beta) {
        if ((++nodes & 1023) == 0 && System.nanoTime() > deadline) aborted = true;
        if (aborted) return 0;

        boolean turn = b.isPlayerOneTurn();
        long moves = b.getPossibleMovesBitmask(turn);

        if (moves == 0L) {
            if (b.getPossibleMovesBitmask(!turn) == 0L) return finalScore(b);
            BitboardOthello n = b.copy();
            n.pass();
            return search(n, depth, alpha, beta); // a pass doesn't use up depth
        }
        if (depth == 0) return evaluate(b);

        boolean maximizing = (turn == isPlayerOne);
        int best = maximizing ? -INF : INF;

        for (int idx : ORDER) {
            long bit = 1L << idx;
            if ((moves & bit) == 0) continue;
            BitboardOthello n = b.copy();
            n.play(bit);
            int v = search(n, depth - 1, alpha, beta);
            if (aborted) return 0;
            if (maximizing) { if (v > best) best = v; if (best > alpha) alpha = best; }
            else            { if (v < best) best = v; if (best < beta)  beta = best; }
            if (alpha >= beta) break;
        }
        return best;
    }

    private int finalScore(BitboardOthello b) {
        int my = Long.bitCount(isPlayerOne ? b.getPlayer1Board() : b.getPlayer2Board());
        int opp = Long.bitCount(isPlayerOne ? b.getPlayer2Board() : b.getPlayer1Board());
        int diff = my - opp;
        return diff > 0 ? WIN + diff : diff < 0 ? -WIN + diff : 0;
    }

    private int evaluate(BitboardOthello b) {
        long my  = isPlayerOne ? b.getPlayer1Board() : b.getPlayer2Board();
        long opp = isPlayerOne ? b.getPlayer2Board() : b.getPlayer1Board();
        long occ = my | opp;
        int score = 0;

        long m = my;
        while (m != 0) { int i = Long.numberOfTrailingZeros(m); m &= m - 1; score += weight(i, occ); }
        m = opp;
        while (m != 0) { int i = Long.numberOfTrailingZeros(m); m &= m - 1; score -= weight(i, occ); }

        int myMob  = Long.bitCount(b.getPossibleMovesBitmask(isPlayerOne));
        int oppMob = Long.bitCount(b.getPossibleMovesBitmask(!isPlayerOne));
        score += (myMob - oppMob) * 20;
        return score;
    }

    /** X/C squares are only bad while their corner is still empty. */
    private static int weight(int i, long occ) {
        int c = CORNER_OF[i];
        if (c >= 0 && (occ & (1L << c)) != 0) return 20;
        return WEIGHTS[i];
    }
}