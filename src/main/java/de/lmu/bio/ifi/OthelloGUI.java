package de.lmu.bio.ifi;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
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
import java.util.concurrent.CountDownLatch;
import java.util.List;

public class OthelloGUI extends Application {

    private OthelloGame game;
    private Player aiPlayer;
    private Move lastHumanMove;

    private final StackPane[][] cells = new StackPane[8][8];
    private final Label statusLabel = new Label();
    private final Label scoreLabel = new Label();

    private volatile boolean isHumanTurn = true;
    //private boolean gameOver = false;
    private volatile int generation = 0;
    private volatile boolean gameOver = false;   // make this volatile

    @Override
    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #2b1b22;"); // Dunkles Rosa/Violett als Hintergrund

        statusLabel.setStyle("-fx-text-fill: #ffb6c1; -fx-font-size: 16px; -fx-font-weight: bold;");
        scoreLabel.setStyle("-fx-text-fill: #ffdae9; -fx-font-size: 14px;");
        HBox infoBox = new HBox(20, statusLabel, scoreLabel);
        infoBox.setAlignment(Pos.CENTER);
        infoBox.setStyle("-fx-padding: 15;");
        root.setTop(infoBox);

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(3);
        grid.setVgap(3);
        grid.setStyle("-fx-background-color: #d87093; -fx-padding: 10;");

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                StackPane cell = new StackPane();
                cell.setPrefSize(60, 60);
                cell.setStyle("-fx-background-color: #ffb6c1; -fx-border-color: #c71585; -fx-cursor: hand;");

                final int clickX = x;
                final int clickY = y;
                cell.setOnMouseClicked(e -> handleHumanMove(clickX, clickY));

                cells[y][x] = cell;
                grid.add(cell, x, y);
            }
        }
        root.setCenter(grid);

        Button restartBtn = new Button("new game");
        restartBtn.setStyle("-fx-background-color: #ff69b4; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;");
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
        generation++;
        this.game = new OthelloGame();
        this.aiPlayer = new MinimaxOthelloPlayer();
        this.aiPlayer.init(1, 10000L, new java.util.Random());
        this.isHumanTurn = true;
        this.gameOver = false;
        this.lastHumanMove = null;

        statusLabel.setText("You are Pink (X). You start:");
        updateBoard();
    }

    private void handleHumanMove(int x, int y) {
        if (!isHumanTurn || gameOver) return;

        boolean valid = game.makeMove(true, x, y);
        if (valid) {
            Move humanMove = new Move(x, y);
            isHumanTurn = false;
            updateBoard();

            if (!gameOver) {
                statusLabel.setText("AI is thinking . . .");
                triggerAIMove(humanMove);
            }
        }
    }

    private void triggerAIMove(Move lastOpponentMove) {
        final int gen = generation;
        Thread aiThread = new Thread(() -> {
            Move prev = lastOpponentMove;
            try {
                while (gen == generation && !gameOver) {
                    Thread.sleep(250);

                    final Move aiMove = aiPlayer.nextMove(prev, 10000L, 10000L);

                    // apply on FX thread and WAIT until done (no more sleep-based timing)
                    CountDownLatch latch = new CountDownLatch(1);
                    Platform.runLater(() -> {
                        try {
                            if (gen != generation) return;
                            if (aiMove == null) {
                                game.skipTurn(false);
                            } else if (!game.makeMove(false, aiMove.x, aiMove.y)) {
                                System.err.println("AI/model out of sync: " + aiMove.x + "," + aiMove.y);
                            }
                            updateBoard();
                        } finally {
                            latch.countDown();
                        }
                    });
                    latch.await();

                    if (gen != generation || gameOver) break;

                    List<Move> humanMoves = game.getPossibleMoves(true); // null if not human's turn
                    if (humanMoves != null && !humanMoves.isEmpty()) {
                        Platform.runLater(() -> {
                            isHumanTurn = true;
                            statusLabel.setText("Your turn (Pink): ");
                        });
                        break;
                    }
                    if (humanMoves == null) { // should not happen anymore; avoid endless loop
                        System.err.println("Unexpected turn state");
                        break;
                    }

                    // Human must pass -> record it in the model, AI plays again
                    CountDownLatch latch2 = new CountDownLatch(1);
                    Platform.runLater(() -> {
                        try {
                            game.skipTurn(true);
                            statusLabel.setText("You have no legal moves. AI plays again...");
                        } finally {
                            latch2.countDown();
                        }
                    });
                    latch2.await();
                    prev = null;
                }
            } catch (InterruptedException ignored) {}
        });
        aiThread.setDaemon(true);
        aiThread.start();
    }

    private void updateBoard() {
        String boardStr = game.toString();
        String[] lines = boardStr.trim().split("\n");

        int countPink = 0;
        int countBlack = 0;

        for (int y = 0; y < 8; y++) {
            // Robust gegen mehrere Leerzeichen
            String[] tokens = lines[y].trim().split("\\s+");
            for (int x = 0; x < 8; x++) {
                cells[y][x].getChildren().clear();

                if (tokens[x].equals("X")) { // Mensch = Spieler 1 = Pink
                    Circle stone = new Circle(22, Color.web("#ff69b4")); // Hot Pink
                    stone.setMouseTransparent(true);
                    cells[y][x].getChildren().add(stone);
                    countPink++;
                } else if (tokens[x].equals("O")) { // KI = Spieler 2 = Schwarz
                    Circle stone = new Circle(22, Color.web("#222222")); // Schwarz
                    stone.setMouseTransparent(true);
                    cells[y][x].getChildren().add(stone);
                    countBlack++;
                }
            }
        }
        scoreLabel.setText("Pink (You): " + countPink + " | Black (AI): " + countBlack);

        // --- GAME-OVER CHECK VIA MODEL ---
        if (game.gameStatus() != GameStatus.RUNNING && !gameOver) {
            this.gameOver = true;

            String resultText;
            if (countPink > countBlack) {
                resultText = "Congrats! You won!";
            } else if (countBlack > countPink) {
                resultText = "Nice try... AI won!";
            } else {
                resultText = "DRAW";
            }

            statusLabel.setText("Game Over: " + resultText);

            final int finalPink = countPink;
            final int finalBlack = countBlack;
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Game Over");
                alert.setHeaderText("Results: Pink " + finalPink + " - " + finalBlack + " Black");
                alert.setContentText(resultText);
                alert.showAndWait();
            });
        }
    }
    public static void main(String[] args) {
        launch(args);
    }
}