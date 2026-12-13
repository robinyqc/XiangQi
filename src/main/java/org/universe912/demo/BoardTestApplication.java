package org.universe912.demo;

import java.net.URL;
import java.util.Objects;

import org.universe912.demo.board.Board;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Side;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Standalone launcher for manually checking board layout and interactions.
 */
public final class BoardTestApplication extends Application {
    private static final double DEFAULT_WIDTH = 960;
    private static final double DEFAULT_HEIGHT = 720;

    @Override
    public void start(Stage stage) throws Exception {
        URL boardUrl = Objects.requireNonNull(
                BoardTestApplication.class.getResource("board.fxml"),
                "Missing board.fxml");
        URL stylesheet = Objects.requireNonNull(
                BoardTestApplication.class.getResource("styles.css"),
                "Missing styles.css");

        FXMLLoader loader = new FXMLLoader(boardUrl);
        Scene scene = new Scene(loader.load(), DEFAULT_WIDTH, DEFAULT_HEIGHT);
        scene.getStylesheets().add(stylesheet.toExternalForm());

        BoardController controller = loader.getController();
        controller.bindToScene(scene);
        controller.setBoard(createInitialBoard());

        stage.setTitle("棋盘手动测试 · XiangQi");
        stage.setMinWidth(480);
        stage.setMinHeight(540);
        stage.setScene(scene);
        stage.show();
    }

    private static Board createInitialBoard() {
        Board board = new Board();
        setupSide(board, Side.BLACK, 0, 2, 3);
        setupSide(board, Side.RED, 9, 7, 6);
        return board;
    }

    private static void setupSide(
            Board board,
            Side side,
            int backRow,
            int cannonRow,
            int soldierRow) {
        PieceType[] backRank = {
            PieceType.CHARIOT,
            PieceType.HORSE,
            PieceType.ELEPHANT,
            PieceType.ADVISOR,
            PieceType.GENERAL,
            PieceType.ADVISOR,
            PieceType.ELEPHANT,
            PieceType.HORSE,
            PieceType.CHARIOT
        };

        for (int column = 0; column < backRank.length; column++) {
            board.setPieceAt(
                    Position.of(backRow, column),
                    Piece.of(backRank[column], side));
        }

        board.setPieceAt(
                Position.of(cannonRow, 1),
                Piece.of(PieceType.CANNON, side));
        board.setPieceAt(
                Position.of(cannonRow, 7),
                Piece.of(PieceType.CANNON, side));

        for (int column = 0; column < 9; column += 2) {
            board.setPieceAt(
                    Position.of(soldierRow, column),
                    Piece.of(PieceType.SOLDIER, side));
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
