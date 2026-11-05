package de.lmu.bio.ifi;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import szte.mi.Move;
import szte.mi.Player;

public class OthelloGUI extends Application {

    private OthelloGame game;
    private Player aiPlayer;
    private Move lastHumanMove;

    private final StackPane[][] cells = new StackPane[8][8];
    private final Label statusLabel = new Label();
    private final Label scoreLabel = new Label();
    //schuetzt vor Thread-Sznchronization problems
    private volatile boolean isHumanTurn = true;
    private boolean gameOver= false;

    @Override
    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #2b2b2b;");

        statusLabel.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");
        scoreLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
        HBox infoBox = new HBox(20, statusLabel, scoreLabel);
        infoBox.setAlignment(Pos.CENTER);
        infoBox.setStyle("-fx-padding: 15;");
        root.setTop(infoBox);

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(3);
        grid.setVgap(3);
        grid.setStyle("-fx-background-color: #0b6623; -fx-padding: 10;");

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                StackPane cell = new StackPane();
                cell.setPrefSize(60, 60);
                cell.setStyle("-fx-background-color: #2e8b57; -fx-border-color: #1e5b37; -fx-cursor: hand;");

                final int clickX = x;
                final int clickY = y;
                cell.setOnMouseClicked(e -> handleHumanMove(clickX, clickY));

                cells[y][x] = cell;
                grid.add(cell, x, y);
            }
        }
        root.setCenter(grid);

        Button restartBtn = new Button("new game");
        restartBtn.setOnAction(e -> startNewGame());
        HBox bottomBox = new HBox(restartBtn);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setStyle("-fx-padding: 15;");
        root.setBottom(bottomBox);

        startNewGame();

        Scene scene = new Scene(root, 560, 640);
        primaryStage.setTitle("Othello");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void startNewGame() {
        this.game = new OthelloGame();
        this.aiPlayer = new RandomOthelloPlayer();
        this.aiPlayer.init(1, 10000L, new java.util.Random());
        this.isHumanTurn = true;
        this.lastHumanMove = null;

        statusLabel.setText("You are black. You will start:");
        updateBoard();
    }

    private void handleHumanMove(int x, int y) {
        //human AND GAMEOVER
        if (!isHumanTurn || gameOver) return;

        boolean valid = game.makeMove(true, x, y);
        if (valid) {
            lastHumanMove = new Move(x, y);
            isHumanTurn = false;
            updateBoard();
            statusLabel.setText("AI is thinking . . . ");

            triggerAIMove();
        }
    }

    private void triggerAIMove() {
        Thread aiThread = new Thread(() -> {
            Move aiMove = null;
            try {
                Thread.sleep(300);
                aiMove = aiPlayer.nextMove(lastHumanMove, 10000L, 10000L);
            } catch (Throwable t) {
                // 1. Fehler wird nicht verschwiegen, sondern in der Konsole ausgegeben
                System.err.println("Error in the ai thread: " + t.getMessage());
                t.printStackTrace();
            }

            final Move finalAiMove = aiMove;

            Platform.runLater(() -> {
                try {
                    if (finalAiMove != null) {
                        boolean aiSuccess = game.makeMove(false, finalAiMove.x, finalAiMove.y);
                        if (!aiSuccess) {
                            System.err.println("WARNING: KI wollte ungültigen Zug machen!");
                        }
                    }
                } finally {
                    // 2. WICHTIG: Das UI wird IMMER wieder freigeschaltet!
                    isHumanTurn = true;
                    statusLabel.setText("Your turn (black).");
                    updateBoard();
                }
            });
        });

        aiThread.setDaemon(true); // 3. Beendet den Thread sauber, wenn du das Fenster schließt
        aiThread.start();
    }

    private void updateBoard() {
        String boardStr = game.toString();
        String[] lines = boardStr.trim().split("\n");

        int countX = 0;
        int countO = 0;

        for (int y = 0; y < 8; y++) {
            String[] tokens = lines[y].trim().split(" ");
            for (int x = 0; x < 8; x++) {
                cells[y][x].getChildren().clear();

                if (tokens[x].equals("X")) { //black =X
                    Circle stone = new Circle(22, Color.BLACK);
                    stone.setMouseTransparent(true);
                    cells[y][x].getChildren().add(stone);
                    countX++;
                } else if (tokens[x].equals("O")) { //white O
                    Circle stone = new Circle(22, Color.WHITE);
                    stone.setMouseTransparent(true);
                    cells[y][x].getChildren().add(stone);
                    countO++;
                }
            }
        }
        scoreLabel.setText("Black (X): " + countX + " | White (O): " + countO);
    }

    public static void main(String[] args) {
        launch(args);
    }
}