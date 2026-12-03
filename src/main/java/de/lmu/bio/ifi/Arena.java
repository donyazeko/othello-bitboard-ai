package de.lmu.bio.ifi;

import szte.mi.Move;

import java.util.List;
import java.util.Random;


public final class Arena {

    private static final long CLOCK_MS = 20_000;

    private Arena() { }

    public static void main(String[] args) {
        int games = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        Random rnd = new Random(42);
        int wins = 0, draws = 0, losses = 0;
        for (int g = 0; g < games; g++) {
            int margin = playGame(g % 2 == 0, rnd);
            if (margin > 0) wins++; else if (margin < 0) losses++; else draws++;
            System.out.println("game " + (g + 1) + ": disc margin " + margin);
        }
        System.out.println("AI vs random: " + wins + " W / " + draws + " D / " + losses + " L");
    }

    private static int playGame(boolean aiFirst, Random rnd) {
        OthelloGame game = new OthelloGame();
        BitboardOthello mirror = new BitboardOthello();
        MinimaxOthelloPlayer ai = new MinimaxOthelloPlayer();
        ai.init(aiFirst ? 0 : 1, CLOCK_MS, rnd);

        long clock = CLOCK_MS;
        boolean playerOneToMove = true;
        Move last = null;

        while (game.gameStatus() == GameStatus.RUNNING) {
            List<Move> legal = game.getPossibleMoves(playerOneToMove);
            verifyMirror(mirror, legal, playerOneToMove);

            Move move;
            if (playerOneToMove == aiFirst) {
                long start = System.nanoTime();
                move = ai.nextMove(last, 0, clock);
                clock -= (System.nanoTime() - start) / 1_000_000L;
            } else {
                move = legal.isEmpty() ? null : legal.get(rnd.nextInt(legal.size()));
            }

            if (move == null) {
                if (!game.skipTurn(playerOneToMove)) throw new IllegalStateException("illegal pass");
            } else {
                if (!game.makeMove(playerOneToMove, move.x, move.y)) throw new IllegalStateException("illegal move");
                mirror.play(playerOneToMove, move.x, move.y);
            }
            last = move;
            playerOneToMove = !playerOneToMove;
        }
        if (clock < 0) System.out.println(" AI exceeded its clock by " + (-clock) + " ms");
        return Long.bitCount(mirror.discs(aiFirst)) - Long.bitCount(mirror.discs(!aiFirst));
    }

    private static void verifyMirror(BitboardOthello mirror, List<Move> legal, boolean playerOne) {
        long expected = 0L;
        for (Move m : legal) expected |= 1L << BitboardOthello.squareOf(m.x, m.y);
        if (expected != mirror.legalMoves(playerOne)) {
            throw new IllegalStateException("bitboard and OthelloGame disagree on legal moves");
        }
    }
}
