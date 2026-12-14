package org.universe912.demo.ui;

import java.net.URL;
import java.util.Objects;

import org.universe912.demo.board.Side;
import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Displacement;

import javafx.beans.property.BooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.GameStartedEvent;
import org.universe912.demo.match.gameevent.proto.GameEventStream;

public class GameController {

    @FXML
    private StackPane boardContainer;

    private BoardController boardController;

    @FXML
    private Button btnApplyTie;

    @FXML
    private Button btnReturnGameBar;

    @FXML
    private Button btnUndo;
    @FXML
    private Button btnRedo;

    @FXML
    private Button btnExport;
    @FXML
    private Button btnSurrender;

    @FXML
    private Text currentSideView;

    @FXML
    private VBox notationView;
    @FXML
    private ScrollPane notationScroll;

    @FXML
    private Text username;

    @FXML
    private void initialize() throws Exception {
        URL boardUrl = Objects.requireNonNull(
                XiangQiApplication.class.getResource("board.fxml"),
                "Missing board.fxml");
        FXMLLoader boardLoader = new FXMLLoader(boardUrl);
        Parent boardRoot = boardLoader.load();
        boardController = boardLoader.getController();
        boardContainer.getChildren().setAll(boardRoot);
        boardController.bindToContainer(boardContainer);
        boardController.setOnMove(this::onMove);
    }

    private Game game;
    private GameEventStream ges;
    public void setGame(Game game) {
        this.game = game;
        boardController.setGame(game);
        ges = boardController.getGameEventStream();
        username.setText(game.getUsername());
        updateCurrentSide();
        notationView.getChildren().clear();

        Board board = GameStartedEvent.initialBoard();

        for (Displacement displacement: ges.moves()) {
            broadcast(MoveNotation.format(board, displacement));
            board.move(displacement);
        }
    }

    private void updateCurrentSide() {
        Side side = ges.replay().currentSide;
        currentSideView.setText(side == Side.RED ? "红方" : "黑方");
    }

    public void onMove(String notation) {
        updateCurrentSide();
        broadcast(notation);
    }

    private void broadcast(String text) {
        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(notationScroll.getWidth() * 0.95);
        notationView.getChildren().add(msg);

        notationScroll.layout();
        notationScroll.setVvalue(1.0);
    }

    @FXML
    void applyTie() {
        Alert confirmBox = new Alert(AlertType.CONFIRMATION);
        confirmBox.setTitle("和棋");
        confirmBox.setContentText("确认和棋？");
        confirmBox.showAndWait().ifPresent(button -> {
            if (button == ButtonType.OK) {
                // TODO: 处理和棋
            }
        });
    }

    @FXML
    void undo() {
        boardController.undo();
    }

    @FXML
    void surrender() {
        Alert confirmBox = new Alert(AlertType.CONFIRMATION);
        confirmBox.setTitle("认负");
        confirmBox.setContentText("确认认负？");
        confirmBox.showAndWait().ifPresent(button -> {
            if (button == ButtonType.OK) {
                // TODO: 处理认输
            }
        });
    }
    @FXML
    void export() {

    }

}
