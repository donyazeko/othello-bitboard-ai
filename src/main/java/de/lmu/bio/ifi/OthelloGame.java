package de.lmu.bio.ifi;

import szte.mi.Move;

import java.util.ArrayList;
import java.util.List;

public class OthelloGame implements Game {

    public static final int SIZE = 8;
    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, -1, 1, -1, 1};

    private final Disc[][] board = new Disc[SIZE][SIZE]; // board[y][x]   y row | x column
    private boolean playerOneTurn = true; //player 1 starts

    //constructor
    public OthelloGame() {
        for (Disc[] row : board) {
            java.util.Arrays.fill(row, Disc.EMPTY); //anstatt for | helps also against NullPointerExceptions
        }
        board[3][3] = Disc.PLAYER_TWO;
        board[3][4] = Disc.PLAYER_ONE;
        board[4][3] = Disc.PLAYER_ONE;
        board[4][4] = Disc.PLAYER_TWO;
    }

    public Disc getDisc(int x, int y) {
        return board[y][x];
    }

    public boolean isPlayerOneTurn() {
        return playerOneTurn;
    }


    // Hilfsmethoden
    private static boolean isOnBoard(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    private static Disc discOf(boolean playerOne) {
        return playerOne ? Disc.PLAYER_ONE : Disc.PLAYER_TWO;
    }

    private static Disc opponentOf(Disc disc) {
        return disc == Disc.PLAYER_ONE ? Disc.PLAYER_TWO : Disc.PLAYER_ONE;
    }

    // Number of opponent discs that would be flipped from (startX, startY) in one direction
    private int countFlips(int startX, int startY, int dx, int dy, Disc mine) {
        Disc opponent = opponentOf(mine);
        int x = startX + dx;
        int y = startY + dy;
        int count = 0;
        while (isOnBoard(x, y) && board[y][x] == opponent) {
            count++;
            x += dx;
            y += dy;
        }
        return (count > 0 && isOnBoard(x, y) && board[y][x] == mine) ? count : 0; //used isOnBoard twice to avoid ArrayIndexOutOfBoundsException
    }

    @Override
    public boolean makeMove(boolean playerOne, int x, int y) {
        if (!isOnBoard(x, y) || playerOne != playerOneTurn || board[y][x] != Disc.EMPTY) {
            return false;
        }
        Disc mine = discOf(playerOne);
        boolean flippedAny = false;
        for (int dir = 0; dir < DX.length; dir++) {
            int flips = countFlips(x, y, DX[dir], DY[dir], mine);
            for (int k = 1; k <= flips; k++) {
                board[y + k * DY[dir]][x + k * DX[dir]] = mine;
            }
            if (flips > 0) { flippedAny = true; };
        }
        if (!flippedAny) {
            return false;
        }
        board[y][x] = mine;
        playerOneTurn = !playerOneTurn;
        return true;
    }

    private boolean isValidMove(int x, int y, Disc mine) {
        if (board[y][x] != Disc.EMPTY) {
            return false;
        }
        for (int dir = 0; dir < DX.length; dir++) {
            if (countFlips(x, y, DX[dir], DY[dir], mine) > 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<Move> getPossibleMoves(boolean playerOne) {
        if (playerOne != playerOneTurn) {
            return null;
        }
        List<Move> moves = new ArrayList<>();
        Disc mine = discOf(playerOne);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isValidMove(x, y, mine)) {
                    moves.add(new Move(x, y));
                }
            }
        }
        return moves;
    }


    private boolean hasAnyValidMove(boolean playerOne) {
        Disc mine = discOf(playerOne);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isValidMove(x, y, mine)) return true;
            }
        }
        return false;
    }

    // it will be passed ONLY when the player has no legal moves
    public boolean skipTurn(boolean playerOne) {
        if (playerOne != playerOneTurn || hasAnyValidMove(playerOne)) {
            return false;
        }
        playerOneTurn = !playerOneTurn;
        return true;
    }

    public int countDiscs(Disc disc) {
        int count = 0;
        for (Disc[] row : board) {
            for (Disc d : row) {
                if (d == disc) count++;
            }
        }
        return count;
    }


    @Override
    public GameStatus gameStatus() {
        if (hasAnyValidMove(true) || hasAnyValidMove(false)) { //reminder true is player1 and false is player2
            return GameStatus.RUNNING;
        }
        int one = countDiscs(Disc.PLAYER_ONE);
        int two = countDiscs(Disc.PLAYER_TWO);
        if (one > two) return GameStatus.PLAYER_1_WON;
        if (two > one) return GameStatus.PLAYER_2_WON;
        return GameStatus.DRAW;
    }

    private static char symbol(Disc disc) {
        switch (disc) {
            case PLAYER_ONE: return 'X';
            case PLAYER_TWO: return 'O';
            default:         return '.';
        }
    }


    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                sb.append(symbol(board[y][x]));
                if (x < SIZE - 1) sb.append(' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
