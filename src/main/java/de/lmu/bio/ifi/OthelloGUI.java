package de.lmu.bio.ifi;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;


public class OthelloGUI extends Application {

    private static final int SIZE = OthelloGame.SIZE;
    private static final int STONE_RADIUS = 22;
    private static final int HINT_RADIUS = 8;

    private static final String BACKGROUND_STYLE = "-fx-background-color: #2b1b22;";
    private static final String GRID_STYLE = "-fx-background-color: #d87093; -fx-padding: 10;";
    private static final String CELL_STYLE = "-fx-background-color: #ffb6c1; -fx-border-color: #c71585; -fx-cursor: hand;";
    private static final String BUTTON_STYLE =
            "-fx-background-color: #ff69b4; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;";
    private static final Color HUMAN_COLOR = Color.web("#ff69b4");
    private static final Color AI_COLOR = Color.web("#222222");
    private static final Color HUMAN_HINT_COLOR = Color.web("#c71585", 0.6);
    private static final Color AI_HINT_COLOR = Color.web("#222222", 0.3);

    private final StackPane[][] cells = new StackPane[SIZE][SIZE];
    private final Label statusLabel = new Label();
    private final Label scoreLabel = new Label();
    private final CheckBox hintsBox = new CheckBox("show possible moves");
    private GameController controller;

    @Override
    public void start(Stage stage) {
        controller = new GameController(MinimaxOthelloPlayer::new, this::render);

        BorderPane root = new BorderPane();
        root.setStyle(BACKGROUND_STYLE);
        root.setTop(buildInfoBar());
        root.setCenter(buildBoardGrid());
        root.setBottom(buildButtonBar());

        controller.startNewGame();

        stage.setTitle("Othello");
        stage.setScene(new Scene(root, 560, 640));
        stage.show();
    }

    // layout

    private HBox buildInfoBar() {
        statusLabel.setStyle("-fx-text-fill: #ffb6c1; -fx-font-size: 16px; -fx-font-weight: bold;");
        scoreLabel.setStyle("-fx-text-fill: #ffdae9; -fx-font-size: 14px;");
        HBox bar = new HBox(20, statusLabel, scoreLabel);
        bar.setAlignment(Pos.CENTER);
        bar.setStyle("-fx-padding: 15;");
        return bar;
    }

    private GridPane buildBoardGrid() {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(3);
        grid.setVgap(3);
        grid.setStyle(GRID_STYLE);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                StackPane cell = new StackPane();
                cell.setPrefSize(60, 60);
                cell.setStyle(CELL_STYLE);
                final int cx = x, cy = y;
                cell.setOnMouseClicked(e -> controller.humanMove(cx, cy));
                cells[y][x] = cell;
                grid.add(cell, x, y);
            }
        }
        return grid;
    }

    private HBox buildButtonBar() {
        Button restart = new Button("new game");
        restart.setStyle(BUTTON_STYLE);
        restart.setOnAction(e -> controller.startNewGame());
        hintsBox.setSelected(true);
        hintsBox.setStyle("-fx-text-fill: #ffdae9;");
        hintsBox.setOnAction(e -> drawBoard());
        HBox bar = new HBox(20, restart, hintsBox);
        bar.setAlignment(Pos.CENTER);
        bar.setStyle("-fx-padding: 15;");
        return bar;
    }

    // rendering

    private void render() {
        drawBoard();
        scoreLabel.setText("Pink (You): " + controller.humanDiscs() + " | Black (AI): " + controller.aiDiscs());
        statusLabel.setText(statusText());

        if (controller.phase() == GameController.Phase.GAME_OVER) {
            Platform.runLater(this::showResult);
        }
    }

    private void drawBoard() {
        boolean showHints = hintsBox.isSelected() && showsHints(controller.phase());
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Disc disc = controller.discAt(x, y);
                cells[y][x].getChildren().clear();
                if (disc != Disc.EMPTY) {
                    cells[y][x].getChildren().add(stone(disc == Disc.PLAYER_ONE ? HUMAN_COLOR : AI_COLOR));
                } else if (showHints && controller.isLegalMove(x, y)) {
                    cells[y][x].getChildren().add(hint(controller.legalMovesBelongToHuman()));
                }
            }
        }
    }

    private static boolean showsHints(GameController.Phase phase) {
        switch (phase) {
            case HUMAN_TURN:
            case AI_PASSED:
            case HUMAN_PASSED:
                return true;
            default:
                return false;
        }
    }

    private static Circle hint(boolean humanMove) {
        Circle hint = new Circle(HINT_RADIUS, humanMove ? HUMAN_HINT_COLOR : AI_HINT_COLOR);
        hint.setMouseTransparent(true);
        return hint;
    }

    private static Circle stone(Color color) {
        Circle stone = new Circle(STONE_RADIUS, color);
        stone.setMouseTransparent(true);
        return stone;
    }

    private String statusText() {
        switch (controller.phase()) {
            case HUMAN_TURN:   return "Your turn (Pink):";
            case HUMAN_PASSED: return "You have no legal moves. AI plays again...";
            case AI_PASSED:    return "AI has no legal moves. Your turn (Pink):";
            case AI_FAILED:    return "The AI made an illegal move or crashed. Start a new game.";
            default:           return "Game Over: " + resultText();
        }
    }

    private String resultText() {
        switch (controller.status()) {
            case PLAYER_1_WON: return "Congrats! You won!";
            case PLAYER_2_WON: return "Nice try... AI won!";
            default:           return "DRAW";
        }
    }

    private void showResult() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Game Over");
        alert.setHeaderText("Results: Pink " + controller.humanDiscs() + " - " + controller.aiDiscs() + " Black");
        alert.setContentText(resultText());
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}