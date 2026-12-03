package de.lmu.bio.ifi;

import java.util.Arrays;

final class Evaluator {

    private static final int[] SQUARE_WEIGHTS = {
            30,  -5,   5,  1,  1,   5,  -5,  30,
            -5, -10,  -1, -1, -1,  -1, -10,  -5,
            5,  -1,   3,  0,  0,   3,  -1,   5,
            1,  -1,   0,  0,  0,   0,  -1,   1,
            1,  -1,   0,  0,  0,   0,  -1,   1,
            5,  -1,   3,  0,  0,   3,  -1,   5,
            -5, -10,  -1, -1, -1,  -1, -10,  -5,
            30,  -5,   5,  1,  1,   5,  -5,  30
    };

    // used by the search to sort moves
    private static final int[] ORDERING_WEIGHTS = {
            500, -150,  30,  10,  10,  30, -150, 500,
            -150, -250,  -5,  -5,  -5,  -5, -250, -150,
            30,   -5,  15,   3,   3,  15,   -5,  30,
            10,   -5,   3,   2,   2,   3,   -5,  10,
            10,   -5,   3,   2,   2,   3,   -5,  10,
            30,   -5,  15,   3,   3,  15,   -5,  30,
            -150, -250,  -5,  -5,  -5,  -5, -250, -150,
            500, -150,  30,  10,  10,  30, -150, 500
    };

    // for every square nxt to a corner -> which corner it belongs to (-1 = none)
    private static final int[] CORNER_OF = new int[Bitboards.SQUARES];

    // start square and step for walking along each edge from a corner
    private static final int[][] EDGE_WALKS = {
            {0, 1}, {0, 8}, {7, -1}, {7, 8}, {56, 1}, {56, -8}, {63, -1}, {63, -8}
    };

    private static final int OWNED_CORNER_NEIGHBOUR_WEIGHT = 20;
    private static final int MOBILITY_WEIGHT = 8;
    private static final int CORNER_MOVE_WEIGHT = 100;
    private static final int FRONTIER_WEIGHT = 6;
    private static final int STABILITY_WEIGHT = 30;
    private static final int DISC_DIFF_PHASE = 16;   // below this many empty fields the disc count matters
    private static final int DISC_DIFF_WEIGHT = 3;

    static {
        Arrays.fill(CORNER_OF, -1);
        int[][] cornerGroups = {{0, 1, 8, 9}, {7, 6, 15, 14}, {56, 48, 57, 49}, {63, 55, 62, 54}};
        for (int[] group : cornerGroups) {
            for (int i = 1; i < group.length; i++) {
                CORNER_OF[group[i]] = group[0];
            }
        }
    }

    static int squareWeight(int square) {
        return ORDERING_WEIGHTS[square];
    }

    private final int[] weights;

    Evaluator() {
        this(SQUARE_WEIGHTS);
    }

    Evaluator(int[] squareWeights) {
        this.weights = squareWeights.clone();
    }

    int evaluate(long me, long opp) {
        long occupied = me | opp;
        int empties = Bitboards.SQUARES - Long.bitCount(occupied);

        long myMoves = Bitboards.legalMoves(me, opp);
        long oppMoves = Bitboards.legalMoves(opp, me);


        int score = positional(me, occupied) - positional(opp, occupied);

        // mobility
        int myMobility = Long.bitCount(myMoves);
        int oppMobility = Long.bitCount(oppMoves);
        score += MOBILITY_WEIGHT * (myMobility - oppMobility);


        int myCornerMoves = Long.bitCount(myMoves & Bitboards.CORNERS);
        int oppCornerMoves = Long.bitCount(oppMoves & Bitboards.CORNERS);
        score += CORNER_MOVE_WEIGHT * (myCornerMoves - oppCornerMoves);

        //frontier=bad
        long frontier = squaresNextToEmpty(occupied);
        int myFrontier = Long.bitCount(me & frontier);
        int oppFrontier = Long.bitCount(opp & frontier);
        score -= FRONTIER_WEIGHT * (myFrontier - oppFrontier);


        score += STABILITY_WEIGHT * (stableEdgeDiscs(me) - stableEdgeDiscs(opp));


        if (empties < DISC_DIFF_PHASE) {
            int discDiff = Long.bitCount(me) - Long.bitCount(opp);
            score += (DISC_DIFF_PHASE - empties) * DISC_DIFF_WEIGHT * discDiff;
        }
        return score;
    }


    private int positional(long discs, long occupied) {
        int sum = 0;
        for (long rest = discs; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            int corner = CORNER_OF[square];
            boolean cornerTaken = corner >= 0 && (occupied & (1L << corner)) != 0;
            if (cornerTaken) {
                sum += OWNED_CORNER_NEIGHBOUR_WEIGHT;
            } else {
                sum += weights[square];
            }
        }
        return sum;
    }

    // all discs that touch at least one empty squar
    private static long squaresNextToEmpty(long occupied) {
        long result = 0L;
        int[] dx = {1, -1, 0, 0, 1, 1, -1, -1};
        int[] dy = {0, 0, 1, -1, -1, 1, -1, 1};
        for (long rest = ~occupied; rest != 0; rest &= rest - 1) {
            int sq = Long.numberOfTrailingZeros(rest);
            int x = BitboardOthello.xOf(sq);
            int y = BitboardOthello.yOf(sq);
            for (int d = 0; d < 8; d++) {
                int nx = x + dx[d];
                int ny = y + dy[d];
                if (Bitboards.isOnBoard(nx, ny)) {
                    result |= Bitboards.bitAt(nx, ny);
                }
            }
        }
        return result;
    }

    // counts discs in an unbroken line from a corner along an edge
    private static int stableEdgeDiscs(long discs) {
        long stable = 0L;
        for (int[] walk : EDGE_WALKS) {
            int square = walk[0];
            int stepSize = walk[1];
            for (int i = 0; i < Bitboards.BOARD_SIZE; i++) {
                if ((discs & (1L << square)) == 0) {
                    break;
                }
                stable |= 1L << square;
                square += stepSize;
            }
        }
        return Long.bitCount(stable);
    }
}