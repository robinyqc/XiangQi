package org.universe912.demo.ui;

import java.util.List;

import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.GameSave;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.GameStartedEvent;

import javafx.animation.PauseTransition;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;


public class GameController {
    private record Round(int number, String red, String black) {}

    private static final PseudoClass CURRENT_MOVE = PseudoClass.getPseudoClass("current-move");
    private final IntegerProperty highlightedMove = new SimpleIntegerProperty();

    private final class NotationCell extends TableCell<Round, String> {
        private final BooleanBinding current;

        NotationCell(int moveInRound) {
            textProperty().bind(itemProperty());
            current = indexProperty().multiply(2).add(moveInRound).isEqualTo(highlightedMove)
                    .and(emptyProperty().not());
            current.subscribe(active -> pseudoClassStateChanged(CURRENT_MOVE, active));
        }
    }

    @FXML private StackPane playArea;
    @FXML private HBox gameArea;
    @FXML private VBox sidePanel;
    @FXML private StackPane board;
    @FXML private BoardController boardController;
    @FXML private Label username;
    @FXML private VBox turnCard;
    @FXML private Label roundNumber;
    @FXML private Label currentSideView;
    @FXML private TableView<Round> notationView;
    @FXML private TableColumn<Round, String> roundColumn;
    @FXML private TableColumn<Round, String> redColumn;
    @FXML private TableColumn<Round, String> blackColumn;
    @FXML private Button btnUndo;
    @FXML private Button btnSurrender;
    @FXML private Button btnExport;

    @FXML private Button btnRewind;
    @FXML private Button btnStepForward;
    @FXML private Button btnStepBackward;

    private final PauseTransition copyFeedback = new PauseTransition(Duration.seconds(2));
    private int moveCount;

    private boolean rewound = false;

    private Displacement getHighlightedMove() {
        int move = highlightedMove.get();
        if (move == 0) return null;

        return boardController.getGameEventStream().moves().get(move - 1);
    }

    @FXML
    private void switchRewind() {
        rewound = !rewound;
        boardController.rewind(rewound);

        btnRewind.setText(rewound ? "退出回看" : "进入回看");
        btnStepBackward.setVisible(rewound);
        btnStepForward.setVisible(rewound);
        btnSurrender.setVisible(!rewound);
        btnUndo.setVisible(!rewound);
        if (rewound) {
            updateRewind();
        } else {
            highlightedMove.set(0);
            updateTurn();
        }
    }

    @FXML
    private void initialize() {
        copyFeedback.setOnFinished(event -> btnExport.setText("复制存档码"));
        gameArea.maxWidthProperty().bind(playArea.heightProperty().multiply(1.7));
        gameArea.maxHeightProperty().bind(playArea.widthProperty().multiply(0.64));
        sidePanel.prefWidthProperty().bind(gameArea.widthProperty().multiply(0.336));

        roundColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(String.valueOf(cell.getValue().number())));
        redColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().red()));
        blackColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().black()));
        redColumn.setCellFactory(column -> new NotationCell(1));
        blackColumn.setCellFactory(column -> new NotationCell(2));
        notationView.setSelectionModel(null);
        notationView.heightProperty().addListener(observable -> scrollToCurrentRound());
        boardController.bindToContainer(board);
        boardController.setOnMove(this::onMove);
    }

    public void setUsername(String name) {
        username.setText(name);
    }

    public void setGame(Game game) {
        if (rewound) switchRewind();
        boardController.setGame(game);
        showMoves(boardController.getGameEventStream().moves());
    }

    private void showMoves(List<Displacement> moves) {
        notationView.getItems().clear();
        moveCount = 0;
        Board board = GameStartedEvent.initialBoard();
        for (Displacement move : moves) {
            appendMove(MoveNotation.format(board, move));
            board.move(move);
        }
        updateTurn();
    }

    private void updateTurn() {
        resetCopyFeedback();
        
        var stream = boardController.getGameEventStream();
        int move = stream.appliedMoveCount();
        boolean finished = boardController.getGame().isFinished();
        Side winner = stream.winner();
        boolean red = (finished ? winner : boardController.getBoard().currentSide) == Side.RED;
        String status = finished ? (winner == null ? "已结束" : red ? "红方胜" : "黑方胜")
                                 : (red ? "红方行棋" : "黑方行棋");
        setTurnCard(red, move / 2 + 1, status);
        
        board.setDisable(finished);
        btnUndo.setDisable(!finished && move == 0);
        btnSurrender.setDisable(finished);
        scrollToCurrentRound();
    }

    private void updateRewind() {
        int move = boardController.getGameEventStream().appliedMoveCount();
        boolean red = move % 2 == 1;
        setTurnCard(red, (move + 1) / 2, move == 0 ? "初始局面" : red ? "红方落子" : "黑方落子");
        highlightedMove.set(move);
        btnStepBackward.setDisable(move == 0);
        btnStepForward.setDisable(move >= moveCount);
        scrollToCurrentRound();
    }

    private void setTurnCard(boolean red, int round, String status) {
        turnCard.pseudoClassStateChanged(PseudoClass.getPseudoClass("red"), red);
        roundNumber.setText(round == 0 ? "" : "第 " + round + " 回合");
        currentSideView.setText(status);
    }

    private void scrollToCurrentRound() {
        if (!notationView.getItems().isEmpty()) {
            int move = rewound ? highlightedMove.get() : moveCount;
            notationView.layout();
            notationView.scrollTo(Math.max(0, move - 1) / 2);
        }
    }

    public void onMove(String notation) {
        var stream = boardController.getGameEventStream();
        // 从回看位置续走时，原来的后续着法已被替换。
        if (stream.appliedMoveCount() != moveCount + 1) {
            showMoves(stream.moves());
            return;
        }
        appendMove(notation);
        updateTurn();
    }

    @FXML
    void stepForward() {
        boardController.stepForward();
        updateRewind();
    }

    @FXML
    void stepBackward() {
        boardController.stepBackward();
        updateRewind();
    }

    private void appendMove(String notation) {
        var rounds = notationView.getItems();
        if (moveCount % 2 == 0) {
            rounds.add(new Round(rounds.size() + 1, notation, ""));
        } else {
            Round round = rounds.getLast();
            rounds.set(rounds.size() - 1, new Round(round.number(), round.red(), notation));
        }
        moveCount++;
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
        showMoves(boardController.getGameEventStream().moves());
    }

    @FXML
    void surrender() {
        if (boardController.getGame().isFinished()) return;
        Alert confirmBox = new Alert(AlertType.CONFIRMATION);
        confirmBox.setTitle("认负");
        confirmBox.setContentText("确认认负？");
        confirmBox.showAndWait().ifPresent(button -> {
            if (button == ButtonType.OK) {
                Side winner = boardController.getBoard().currentSide == Side.RED ? Side.BLACK : Side.RED;
                long seq = boardController.getGameEventStream().getSeq() + 1;
                boardController.getGameEventStream().commitTurn(XiangQiApplication.sf,
                        boardController.getBoard(), new GameEndedEvent(boardController.getGame(), seq, winner));
                updateTurn();

                Alert winnerInfo = new Alert(AlertType.INFORMATION);
                winnerInfo.setTitle("游戏结束！");
                winnerInfo.setContentText("胜方是：" + (winner == Side.RED ? "红方！" : "黑方！"));
                winnerInfo.showAndWait();
            }
        });
    }

    private void resetCopyFeedback() {
        copyFeedback.stop();
        btnExport.setText("复制存档码");
    }

    @FXML
    private void export() {
        try {
            var content = new ClipboardContent();
            content.putString(GameSave.exportToString(XiangQiApplication.sf, boardController.getGame()));
            if (!Clipboard.getSystemClipboard().setContent(content)) {
                throw new IllegalStateException("无法写入剪贴板，请重试。");
            }
            btnExport.setText("存档已复制");
            copyFeedback.playFromStart();
        } catch (RuntimeException e) {
            resetCopyFeedback();
            var alert = new Alert(AlertType.ERROR);
            alert.initOwner(playArea.getScene().getWindow());
            alert.setHeaderText("复制存档码失败");
            alert.setContentText("请确认剪贴板可用后重试。");
            alert.showAndWait();
        }
    }

    private Runnable onReturnHome = () -> {};
    public void setOnReturnHome(Runnable onReturnHome) {
        this.onReturnHome = onReturnHome;
    }

    @FXML
    private void returnGameBar() {
        onReturnHome.run();
    }

    @FXML private void rewind() {
        // TODO: 回看一步
    }

    @FXML private void recover() {
        // TODO: 恢复一步
    }
}
