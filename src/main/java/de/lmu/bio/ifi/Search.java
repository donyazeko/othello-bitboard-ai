package de.lmu.bio.ifi;

final class Search {

    private static final int INF = 10_000_000;
    private static final int WIN = 100_000;
    private static final int TABLE_BITS = 21;            // 2^21 entries
    private static final int MAX_PLY = 128;
    private static final int MAX_MOVES = 64;
    private static final int FAST_ORDERING_MIN_DEPTH = 4;
    private static final int MOBILITY_ORDERING_WEIGHT = 16;
    private static final double MAX_BUDGET_FRACTION_FOR_NEW_DEPTH = 0.4;
    private static final int TIME_CHECK_MASK = 1023;     // check the clock every 1024 nodes

    private final Evaluator evaluator;
    private final TranspositionTable table = new TranspositionTable(TABLE_BITS);
    private final int[][] moveLists = new int[MAX_PLY][MAX_MOVES];
    private final int[][] moveKeys = new int[MAX_PLY][MAX_MOVES];

    private long deadlineNanos;
    private boolean aborted;
    private long nodes;
    private int completedDepth;   // deepest fully searched depth of the last call
    private long lastNodes;

    Search(Evaluator evaluator) {
        this.evaluator = evaluator;
    }

    int findBestMove(long me, long opp, long budgetMs) {
        long legal = Bitboards.legalMoves(me, opp);
        int best = Long.numberOfTrailingZeros(legal);
        if (Long.bitCount(legal) == 1) {
            return best;   // only one move( no need to search)
        }

        long start = System.nanoTime();
        long budgetNanos = budgetMs * 1_000_000L;
        deadlineNanos = start + budgetNanos;
        aborted = false;
        nodes = 0;
        completedDepth = 0;
        table.nextSearch();

        int empties = Bitboards.SQUARES - Long.bitCount(me | opp);
        for (int depth = 1; depth <= empties; depth++) {
            int move = searchRoot(me, opp, legal, depth, best);
            if (aborted) {
                break;   // throw away  unfinished depth
            }
            best = move;
            completedDepth = depth;
            // not enough time left to finish another depth :P
            if (System.nanoTime() - start > budgetNanos * MAX_BUDGET_FRACTION_FOR_NEW_DEPTH) {
                break;
            }
        }
        lastNodes = nodes;
        return best;
    }

    int completedDepth() {
        return completedDepth;
    }

    long nodesSearched() {
        return lastNodes;
    }

    private int searchRoot(long me, long opp, long legal, int depth, int previousBest) {
        int count = orderMoves(me, opp, legal, 0, previousBest, depth);
        int[] list = moveLists[0];
        int alpha = -INF;
        int bestMove = list[0];

        for (int i = 0; i < count; i++) {
            int sq = list[i];
            long bit = 1L << sq;
            long flipped = Bitboards.flips(me, opp, BitboardOthello.xOf(sq), BitboardOthello.yOf(sq));
            long nextMe = opp & ~flipped;
            long nextOpp = me | bit | flipped;

            int value;
            if (i == 0) {
                // first move-> full window
                value = -negamax(nextMe, nextOpp, depth - 1, -INF, -alpha, false, 1);
            } else {
                // other moves->  narrow window first              re-search only if it looks better
                value = -negamax(nextMe, nextOpp, depth - 1, -alpha - 1, -alpha, false, 1);
                if (value > alpha) {
                    value = -negamax(nextMe, nextOpp, depth - 1, -INF, -alpha, false, 1);
                }
            }
            if (aborted) {
                return -1;
            }
            if (value > alpha) {
                alpha = value;
                bestMove = list[i];
            }
        }
        return bestMove;
    }

    private int negamax(long me, long opp, int depth, int alpha, int beta, boolean opponentPassed, int ply) {
        nodes++;
        if ((nodes & TIME_CHECK_MASK) == 0 && System.nanoTime() > deadlineNanos) {
            aborted = true;
        }
        if (aborted) {
            return 0;
        }

        long moves = Bitboards.legalMoves(me, opp);
        if (moves == 0) {
            if (opponentPassed || Bitboards.legalMoves(opp, me) == 0) {
                return finalScore(me, opp);   // nobody can move: game over
            }
            // pass= no depth
            return -negamax(opp, me, depth, -beta, -alpha, true, ply + 1);
        }
        if (depth == 0) {
            return evaluator.evaluate(me, opp);
        }

        // look the pos up in the t table
        int ttMove = -1;
        TranspositionTable.Entry entry = table.find(me, opp);
        if (entry != null) {
            ttMove = entry.bestMove();
            if (entry.depth() >= depth) {
                int stored = entry.score();
                switch (entry.bound()) {
                    case EXACT:
                        return stored;
                    case LOWER_BOUND:
                        if (stored > alpha) {
                            alpha = stored;
                        }
                        break;
                    case UPPER_BOUND:
                        if (stored < beta) {
                            beta = stored;
                        }
                        break;
                }
                if (alpha >= beta) {
                    return stored;
                }
            }
        }

        int originalAlpha = alpha;
        int count = orderMoves(me, opp, moves, ply, ttMove, depth);
        int[] list = moveLists[ply];
        int best = -INF;
        int bestMove = list[0];

        for (int i = 0; i < count; i++) {
            long bit = 1L << list[i];
            int sq = list[i];
            long flipped = Bitboards.flips(me, opp, BitboardOthello.xOf(sq), BitboardOthello.yOf(sq));
            long nextMe = opp & ~flipped;
            long nextOpp = me | bit | flipped;

            int value;
            if (i == 0) {
                value = -negamax(nextMe, nextOpp, depth - 1, -beta, -alpha, false, ply + 1);
            } else {
                value = -negamax(nextMe, nextOpp, depth - 1, -alpha - 1, -alpha, false, ply + 1);
                if (value > alpha && value < beta) {
                    value = -negamax(nextMe, nextOpp, depth - 1, -beta, -alpha, false, ply + 1);
                }
            }
            if (aborted) {
                return 0;
            }
            if (value > best) {
                best = value;
                bestMove = list[i];
            }
            if (value > alpha) {
                alpha = value;
            }
            if (alpha >= beta) {
                break;   // beta cutoff
            }
        }

        // remember result andits value
        TranspositionTable.BoundType bound;
        if (best <= originalAlpha) {
            bound = TranspositionTable.BoundType.UPPER_BOUND;
        } else if (best >= beta) {
            bound = TranspositionTable.BoundType.LOWER_BOUND;
        } else {
            bound = TranspositionTable.BoundType.EXACT;
        }
        table.store(me, opp, depth, best, bound, bestMove);
        return best;
    }


    private int orderMoves(long me, long opp, long moves, int ply, int firstChoice, int depth) {
        int[] list = moveLists[ply];
        int[] keys = moveKeys[ply];
        boolean mobilityOrdering = depth >= FAST_ORDERING_MIN_DEPTH;
        int count = 0;

        for (long rest = moves; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            int key;
            if (square == firstChoice) {
                key = Integer.MAX_VALUE;   // table move / previous best goes first
            } else {
                key = Evaluator.squareWeight(square);
                if (mobilityOrdering) {
                    // fewer replies for the opp is better
                    long bit = 1L << square;
                    long flipped = Bitboards.flips(me, opp, BitboardOthello.xOf(square), BitboardOthello.yOf(square));
                    long replyMoves = Bitboards.legalMoves(opp & ~flipped, me | bit | flipped);
                    key -= MOBILITY_ORDERING_WEIGHT * Long.bitCount(replyMoves);
                }
            }
            // insertion sort, highest key first
            int j = count;
            count++;
            while (j > 0 && keys[j - 1] < key) {
                keys[j] = keys[j - 1];
                list[j] = list[j - 1];
                j--;
            }
            keys[j] = key;
            list[j] = square;
        }
        return count;
    }

    private static int finalScore(long me, long opp) {
        int diff = Long.bitCount(me) - Long.bitCount(opp);
        if (diff > 0) {
            return WIN + diff;
        }
        if (diff < 0) {
            return -WIN + diff;
        }
        return 0;
    }
}