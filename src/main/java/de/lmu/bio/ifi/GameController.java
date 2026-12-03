package de.lmu.bio.ifi;

import szte.mi.Move;
import szte.mi.Player;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public final class GameController {

    public enum Phase {
        HUMAN_TURN,
        HUMAN_PASSED,   // the human had no legal move, the AI plays again
        AI_PASSED,      // the AI had no legal move, the human plays again
        AI_FAILED,      // the AI threw an exception or played an illegal move
        GAME_OVER
    }

    private static final int AI_ORDER = 1;
    private static final long AI_CLOCK_MS = 10_000L;

    private final Supplier<Player> aiFactory;
    private final Runnable onStateChanged;

    private OthelloGame game;
    private Player ai;
    private boolean humanTurn;
    private boolean aiFailed;
    private Phase phase;
    private boolean[][] legalMoves = new boolean[OthelloGame.SIZE][OthelloGame.SIZE];

    public GameController(Supplier<Player> aiFactory, Runnable onStateChanged) {
        this.aiFactory = aiFactory;
        this.onStateChanged = onStateChanged;
    }

    public void startNewGame() {
        game = new OthelloGame();
        ai = aiFactory.get();
        ai.init(AI_ORDER, AI_CLOCK_MS, new Random());
        humanTurn = true;
        aiFailed = false;
        updatePhase(Phase.HUMAN_TURN);
    }

    public boolean humanMove(int x, int y) {
        if (game == null || !humanTurn || aiFailed || !game.makeMove(true, x, y)) {
            return false;
        }
        humanTurn = false;
        if (game.gameStatus() != GameStatus.RUNNING) {
            updatePhase(Phase.GAME_OVER);
            return true;
        }
        playAiTurns(new Move(x, y));
        return true;
    }

    private void playAiTurns(Move previous) {
        try {
            boolean aiPlaysAgain = true;
            while (aiPlaysAgain) {
                Move aiMove = ai.nextMove(previous, AI_CLOCK_MS, AI_CLOCK_MS);
                aiPlaysAgain = applyAiMove(aiMove);
                previous = null;
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            aiFailed = true;
            updatePhase(Phase.AI_FAILED);
        }
    }

    private boolean applyAiMove(Move aiMove) {
        boolean accepted = (aiMove == null) ? game.skipTurn(false)
                : game.makeMove(false, aiMove.x, aiMove.y);
        if (!accepted) {
            aiFailed = true;
            updatePhase(Phase.AI_FAILED);
            return false;
        }
        if (game.gameStatus() != GameStatus.RUNNING) {
            updatePhase(Phase.GAME_OVER);
            return false;
        }
        List<Move> humanMoves = game.getPossibleMoves(true);
        if (humanMoves != null && !humanMoves.isEmpty()) {
            humanTurn = true;
            updatePhase(aiMove == null ? Phase.AI_PASSED : Phase.HUMAN_TURN);
            return false;
        }
        game.skipTurn(true);
        updatePhase(Phase.HUMAN_PASSED);
        return true;
    }

    private void updatePhase(Phase newPhase) {
        this.phase = newPhase;
        this.legalMoves = new boolean[OthelloGame.SIZE][OthelloGame.SIZE];
        List<Move> moves = game.getPossibleMoves(game.isPlayerOneTurn());
        if (moves != null) {
            for (Move move : moves) {
                legalMoves[move.y][move.x] = true;
            }
        }
        onStateChanged.run();
    }


    public Disc discAt(int x, int y) {
        return game.getDisc(x, y);
    }

    public boolean isLegalMove(int x, int y) {
        return legalMoves[y][x];
    }

    public boolean legalMovesBelongToHuman() {
        return game.isPlayerOneTurn();
    }

    public int humanDiscs() {
        return game.countDiscs(Disc.PLAYER_ONE);
    }

    public int aiDiscs() {
        return game.countDiscs(Disc.PLAYER_TWO);
    }

    public Phase phase() {
        return phase;
    }

    public GameStatus status() {
        return game.gameStatus();
    }
}