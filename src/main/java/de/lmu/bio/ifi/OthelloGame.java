package de.lmu.bio.ifi;
import de.lmu.bio.ifi.Game;
import de.lmu.bio.ifi.GameStatus;
import szte.mi.Move;

import java.util.ArrayList;
import java.util.List;

public class OthelloGame implements Game {

    private int[][] board;
    private boolean playerOneTurn = true;
    //directions                  //[Rechts, Links, Unten, Oben, Oben-Rechts, Unten-Rechts, Oben-Links, Unten-Links]

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, -1, 1, -1, 1};


    //constructor
    public OthelloGame() {
        super();
        this.board = new int[8][8];

        //the 4 in the middle
        this.board[3][3] = 2; //white O
        this.board[3][4] = 1;  //black X
        this.board[4][3] = 1;  //black X
        this.board[4][4] = 2;  //white O
    }

    //help method to check are we on the board
    private boolean isValidCoord(int x, int y) {
        return x >= 0 && x < 8 && y >= 0 && y < 8;
    }

    //counts how many opponent stones are around us and outputs this as a count
    private int countFlipsInDirection(int startX, int startY, int dx, int dy, int myColor) {
        int opponentColor = (myColor == 1) ? 2 : 1;
        int x = startX + dx;
        int y = startY + dy;
        int count = 0;

        //we are on board and find opponent
        while (isValidCoord(x, y) && board[y][x] == opponentColor) {
            count++;
            x += dx;
            y += dy;
        }

        //we are on board AND THERE IS OPPONENT
        if (isValidCoord(x, y) && board[y][x] == myColor && count > 0) {
            return count; // returns how many stones would be flipped in this direction
        }

        return 0; // Kein gültiger Zug in dieser Richtung
    }

    @Override
    public boolean makeMove(boolean playerOne, int x, int y) {
        // 1) is the player allowed to play (i.on the board-ii.his turn-iii.its empty)
        if (!isValidCoord(x, y) || playerOne != playerOneTurn || board[y][x] != 0) {
            return false;
        }

        int myColor = playerOne ? 1 : 2;
        boolean madeAnyFlip = false;

        // 2) check the 8 directions
        for (int i = 0; i < 8; i++) {
            int flips = countFlipsInDirection(x, y, DX[i], DY[i], myColor);

            // if we can play
            if (flips > 0) {
                madeAnyFlip = true;

                // do "flip steps" in the direction und flip
                int currX = x + DX[i];
                int currY = y + DY[i];

                for (int k = 0; k < flips; k++) {
                    board[currY][currX] = myColor; // flip
                    currX += DX[i];               // weitergehen in diese Richtung
                    currY += DY[i];
                }
            }
        }
        if (madeAnyFlip) {
            board[y][x] = myColor;       // Eigenen Stein setzen
            playerOneTurn = !playerOneTurn; // change player
            return true;
        }

        return false; // Ungültiger Zug (0 Steine geflippt)
    }


    private boolean isValidMove(int x, int y, int myColor) {
        if (board[y][x] != 0) return false;

        for (int i = 0; i < 8; i++) {
            if (countFlipsInDirection(x, y, DX[i], DY[i], myColor) > 0) {
                return true; // Sofort true zurückgeben bei erster gültiger Richtung!
            }
        }
        return false;
    }

    @Override
    public List<Move> getPossibleMoves(boolean playerOne) {
        if (playerOne != playerOneTurn) {
            return null;
        }
        ArrayList<Move> possibleMoves = new ArrayList<>();
        int myColor = playerOne ? 1 : 2;

        // Alle 8x8 Felder durchgehen und gültige Züge für die Farbe sammeln
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                if (isValidMove(x, y, myColor)) {
                    possibleMoves.add(new Move(x, y));
                }
            }
        }
        // Gibt die Liste der Züge zurück (leer, falls keine Züge möglich sind)
        return possibleMoves;
    }

//help methods for gamestatus:
    private int countStones(int player) {
        int count = 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                if (board[y][x] == player) {
                    count++;
                }
            }
        }
        return count;
    }
    private boolean hasAnyValidMove(boolean playerOne) {
        int myColor = playerOne ? 1 : 2;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                if (isValidMove(x, y, myColor)) {
                    return true;
                }
            }
        }
        return false;
    }
    /** Hands the turn to the opponent if (and only if) this player really has no legal move. */
    public boolean skipTurn(boolean playerOne) {
        if (playerOne != playerOneTurn || hasAnyValidMove(playerOne)) return false;
        playerOneTurn = !playerOneTurn;
        return true;
    }
    @Override
    public GameStatus gameStatus() {
        // check if a player can play
        boolean p1CanMove = hasAnyValidMove(true);
        boolean p2CanMove = hasAnyValidMove(false);

        if (p1CanMove || p2CanMove) {
            return GameStatus.RUNNING;
        }

        // wenn no one can play: count the stones (lokale Variablen!)
        int countP1 = countStones(1);
        int countP2 = countStones(2);

        // winner or draw
        if (countP1 > countP2) {
            return GameStatus.PLAYER_1_WON;
        } else if (countP2 > countP1) {
            return GameStatus.PLAYER_2_WON;
        } else {
            return GameStatus.DRAW;
        }
    }

    @Override
    public String toString (){
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {

                // for each field give the right charakter
                if (board[y][x] == 1) {
                    sb.append("X");
                } else if (board[y][x] == 2) {
                    sb.append("O");
                } else {
                    sb.append(".");
                }

                // Nach jedem Zeichen ein Leerzeichen
                if (x < 7) {
                    sb.append(" ");
                }
            }
            // Nach jeder Zeile ein Umbruch
            sb.append("\n");
        }

        return sb.toString();
    }
}