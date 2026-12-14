package org.universe912.demo.ui;

import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Consumer;

import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Check;
import org.universe912.demo.board.CheckSignal;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.Position;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.ChessDiedEvent;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.SideSwitchEvent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventStream;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.beans.property.BooleanProperty;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Cell;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;


// Canvas 绘制棋盘底部由AI生成
public final class BoardController {
    private static final int ROW_COUNT = 10;
    private static final int COLUMN_COUNT = 9;
    private static final double ASPECT_RATIO = (double) COLUMN_COUNT / ROW_COUNT;
    private static final double SCENE_PADDING = 24.0;

    @FXML
    private StackPane boardSurface;

    @FXML
    private Canvas boardCanvas;

    @FXML
    private GridPane cellGrid;

    // private CheckBox showHints;

    private Game game;
    private GameEventStream gameEventStream;

    public void setGame(Game game) {
        GameEventStream stream = GameEventStream.load(XiangQiApplication.sf, game.getId());
        board = stream.replay();
        this.game = game;
        this.gameEventStream = stream;
        render();
    }

    public Game getGame() {
        return game;
    }
    public GameEventStream getGameEventStream() {
        return gameEventStream;
    }

    private final CellView[][] cells = new CellView[ROW_COUNT][COLUMN_COUNT];

    @FXML
    private void initialize() {
        boardSurface.setMinSize(0, 0);
        boardSurface.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        configureGrid();
        createCells();

        boardSurface.widthProperty().addListener(
                (observable, oldValue, newValue) -> drawBoard());
        boardSurface.heightProperty().addListener(
                (observable, oldValue, newValue) -> drawBoard());
        Platform.runLater(this::drawBoard);
    }

    /**
     * Keeps the board at a 9:10 aspect ratio while fitting the current scene.
     */
    public void bindToContainer(Region container) {
        Objects.requireNonNull(container, "container");

        NumberBinding availableWidth = Bindings.max(
                0.0, container.widthProperty().subtract(SCENE_PADDING * 2));
        NumberBinding availableHeight = Bindings.max(
                0.0, container.heightProperty().subtract(SCENE_PADDING * 2));
        NumberBinding boardWidth = Bindings.min(
                availableWidth, availableHeight.multiply(ASPECT_RATIO));

        boardSurface.prefWidthProperty().unbind();
        boardSurface.prefHeightProperty().unbind();
        boardSurface.prefWidthProperty().bind(boardWidth);
        boardSurface.prefHeightProperty().bind(boardWidth.divide(ASPECT_RATIO));
    }

    private void configureGrid() {
        cellGrid.getColumnConstraints().clear();
        cellGrid.getRowConstraints().clear();

        for (int column = 0; column < COLUMN_COUNT; column++) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(100.0 / COLUMN_COUNT);
            constraints.setHgrow(Priority.ALWAYS);
            constraints.setFillWidth(true);
            cellGrid.getColumnConstraints().add(constraints);
        }

        for (int row = 0; row < ROW_COUNT; row++) {
            RowConstraints constraints = new RowConstraints();
            constraints.setPercentHeight(100.0 / ROW_COUNT);
            constraints.setVgrow(Priority.ALWAYS);
            constraints.setFillHeight(true);
            cellGrid.getRowConstraints().add(constraints);
        }
    }

    private Board board;

    public Board getBoard() {
        return board;
    }

    private PieceView pieceViewAt(CellView cell) {
        if (containsPiece(cell)) {
            return (PieceView)(cell.getChildren().get(0));
        }
        return null;
    }

    private CellView selectedCell;

    private void clearSelection() {
        if (selectedCell != null) {
            PieceView view = pieceViewAt(selectedCell);
            if (view != null) {
                view.setSelected(false, null);
            }
        }
        selectedCell = null;
        updateHints();
    }
    
    private void select(CellView cell) {
        clearSelection();
        PieceView view = pieceViewAt(cell);
        if (view != null) {
            selectedCell = cell;
            view.setSelected(true, Color.RED);
        }
        updateHints();
    }

    @FXML private void updateHints() {
        for (CellView[] row : cells) {
            for (CellView cell : row) {
                cell.getStyleClass().removeAll("legal", "capture");
                if (/*!showHints.isSelected() || */selectedCell == null || cell == selectedCell) continue;
                var move = new Displacement(selectedCell.getPosition(), cell.getPosition());
                if (Check.checkMove(board, move) == CheckSignal.ACCEPTED) {
                    // TODO: Implement these two css style
                    cell.getStyleClass().add(containsPiece(cell) ? "capture" : "legal");
                }
            }
        }
    }

    private boolean containsPiece(CellView cell) {
        return cell.getChildren().size() > 0;
    }

    private void addPieceAt(CellView cell, Piece piece) {
        if (containsPiece(cell)) {
            // TODO: 可以log或throw
            System.err.println("在一个有棋子的地方放置棋子");
        }
        cell.getChildren().add(new PieceView(cell, piece));
    }

    private void deletePieceAt(CellView cell) {
        if (!containsPiece(cell)) {
            // TODO: 可以log/throw
        }
        cell.getChildren().clear();
    }

    public CheckSignal moveTo(CellView targetCell) {
        Displacement displacement = 
            new Displacement(selectedCell.getPosition(), targetCell.getPosition());
        CheckSignal checkSignal = Check.checkMove(board, displacement);
        if (checkSignal == CheckSignal.ACCEPTED) {           
            onMove.accept(MoveNotation.format(board, displacement));
            ArrayList<GameEvent> events = new ArrayList<>();
            long seq = gameEventStream.getSeq();

            if (containsPiece(targetCell)) {
                Piece captured = board.pieceAt(targetCell.getPosition()).orElseThrow();

                events.add(new ChessDiedEvent(
                    game, ++seq,
                    targetCell.getPosition(),
                    captured.pieceType(),
                    captured.pieceSide()
            ));
            }

            events.add(new ChessMovedEvent(game, ++seq, displacement));
            events.add(new SideSwitchEvent(game, ++seq, board.currentSide));

            Piece piece = board.pieceAt(selectedCell.getPosition()).get();
            if (containsPiece(targetCell)) {
                deletePieceAt(targetCell);
            }
            addPieceAt(targetCell, piece);
            deletePieceAt(selectedCell);

            board = gameEventStream.commitTurn(
                XiangQiApplication.sf, 
                board, 
                events.toArray(new GameEvent[]{})
            );
        }
        return checkSignal;
    }

    private Consumer<String> onMove;

    public void setOnMove(Consumer<String> onMove) {
        this.onMove = onMove;
    }

    public void undo() {
        // TODO: 从stream获取这个displacement
        // Displacement displacement = new Displacement(1, 2, 3, 4);
        // TODO: 从stream获取这个棋子（如果被吃了）
        // Piece piece = new Piece();
        if (gameEventStream.moves().isEmpty()) {
            return ;
        }
        clearSelection();
        
        Displacement displacement = gameEventStream.moves().getLast().rollback();
        // cells[displacement.start().x()][displacement.start().y()];
        Piece origin = board.pieceAt(displacement.start()).get().clone();
        gameEventStream.popUntilBlockingEvent(board);
        var revive = board.pieceAt(displacement.start());
        deletePieceAt(cells[displacement.start().x()][displacement.start().y()]);
        addPieceAt(cells[displacement.target().x()][displacement.target().y()], origin);
        if (revive.isPresent()) {
            addPieceAt(cells[displacement.start().x()][displacement.start().y()], revive.get());
        }
    }

    private void createCells() {
        cellGrid.getChildren().clear();
        for (int row = 0; row < ROW_COUNT; row++) {
            for (int column = 0; column < COLUMN_COUNT; column++) {
                CellView cell = new CellView(Position.of(row, column));
                cell.setAlignment(Pos.CENTER);
                cell.setPickOnBounds(true);
                cell.setOnMouseClicked(e -> {
                    if (selectedCell == null) {
                        if (!containsPiece(cell)) {
                            return ;
                        }
                        if (board.pieceAt(cell.getPosition()).get().pieceSide() == board.currentSide) {
                            select(cell);
                        }
                    }
                    else if (selectedCell != cell) {
                        switch (moveTo(cell)) {
                            case WRONG_CAP_SIDE -> select(cell);
                            case WRONG_MOV_SIDE-> {/*TODO: 可以抛出一些异常 */}
                            case ACCEPTED->clearSelection();
                            default-> {/* ILLEGAL_MOVE 啥都不做 */}
                        }
                    }
                    else {
                        clearSelection();
                    }
                });
                cells[row][column] = cell;
                GridPane.setRowIndex(cell, row);
                GridPane.setColumnIndex(cell, column);
                cellGrid.getChildren().add(cell);
            }
        }
    }

    private void render() {
        for (int row = 0; row < 10; row++) {
            for (int column = 0; column < 9; column++) {
                CellView cell = cells[row][column];
                cell.getChildren().clear();

                board.pieceAt(row, column).ifPresent(piece -> {
                    PieceView view = new PieceView(cell, piece);
                    cell.getChildren().add(view);
                });
            }
        }
    }

    private void drawBoard() {
        double width = boardSurface.getWidth();
        double height = boardSurface.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        boardCanvas.setWidth(width);
        boardCanvas.setHeight(height);

        GraphicsContext graphics = boardCanvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, width, height);
        graphics.setFill(new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#fbf6ea")),
                new Stop(0.55, Color.web("#f1e4c8")),
                new Stop(1, Color.web("#e3cdab"))));
        graphics.fillRect(0, 0, width, height);

        double cellWidth = width / COLUMN_COUNT;
        double cellHeight = height / ROW_COUNT;
        double left = point(0, cellWidth);
        double right = point(COLUMN_COUNT - 1, cellWidth);
        double top = point(0, cellHeight);
        double bottom = point(ROW_COUNT - 1, cellHeight);

        graphics.setStroke(Color.web("#67513f"));
        graphics.setLineWidth(clamp(
                Math.min(cellWidth, cellHeight) * 0.022, 1.0, 2.2));
        graphics.setLineCap(javafx.scene.shape.StrokeLineCap.SQUARE);

        for (int row = 0; row < ROW_COUNT; row++) {
            double y = point(row, cellHeight);
            graphics.strokeLine(left, y, right, y);
        }

        for (int column = 0; column < COLUMN_COUNT; column++) {
            double x = point(column, cellWidth);
            if (column == 0 || column == COLUMN_COUNT - 1) {
                graphics.strokeLine(x, top, x, bottom);
            } else {
                double riverTop = point(4, cellHeight);
                double riverBottom = point(5, cellHeight);
                graphics.strokeLine(x, top, x, riverTop);
                graphics.strokeLine(x, riverBottom, x, bottom);
            }
        }

        drawPalace(graphics, cellWidth, cellHeight, 0);
        drawPalace(graphics, cellWidth, cellHeight, 7);
        drawOuterFrame(graphics, left, right, top, bottom, cellWidth, cellHeight);
        drawRiverLabels(graphics, width, cellHeight);
        drawPositionMarks(graphics, cellWidth, cellHeight);
    }

    private void drawPalace(
            GraphicsContext graphics,
            double cellWidth,
            double cellHeight,
            int firstRow) {
        graphics.strokeLine(
                point(3, cellWidth), point(firstRow, cellHeight),
                point(5, cellWidth), point(firstRow + 2, cellHeight));
        graphics.strokeLine(
                point(5, cellWidth), point(firstRow, cellHeight),
                point(3, cellWidth), point(firstRow + 2, cellHeight));
    }

    private void drawOuterFrame(
            GraphicsContext graphics,
            double left,
            double right,
            double top,
            double bottom,
            double cellWidth,
            double cellHeight) {
        double inset = Math.min(cellWidth, cellHeight) * 0.12;
        graphics.setLineWidth(clamp(inset * 0.16, 1.0, 2.0));
        graphics.strokeRect(
                left - inset,
                top - inset,
                right - left + inset * 2,
                bottom - top + inset * 2);
    }

    private void drawRiverLabels(
            GraphicsContext graphics,
            double width,
            double cellHeight) {
        double fontSize = cellHeight * 0.31;
        graphics.setFill(Color.web("#8d2f28"));
        graphics.setFont(Font.font(
                "Songti SC", FontWeight.BOLD, fontSize));
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.setTextBaseline(VPos.CENTER);

        double riverY = cellHeight * 5.0;
        graphics.fillText("楚  河", width * 0.27, riverY);
        graphics.fillText("汉  界", width * 0.73, riverY);
    }

    private void drawPositionMarks(
            GraphicsContext graphics,
            double cellWidth,
            double cellHeight) {
        int[] cannonRows = {2, 7};
        int[] cannonColumns = {1, 7};
        for (int row : cannonRows) {
            for (int column : cannonColumns) {
                drawPositionMark(graphics, row, column, cellWidth, cellHeight);
            }
        }

        int[] soldierRows = {3, 6};
        int[] soldierColumns = {0, 2, 4, 6, 8};
        for (int row : soldierRows) {
            for (int column : soldierColumns) {
                drawPositionMark(graphics, row, column, cellWidth, cellHeight);
            }
        }
    }

    private void drawPositionMark(
            GraphicsContext graphics,
            int row,
            int column,
            double cellWidth,
            double cellHeight) {
        double centerX = point(column, cellWidth);
        double centerY = point(row, cellHeight);
        double offset = Math.min(cellWidth, cellHeight) * 0.12;
        double length = Math.min(cellWidth, cellHeight) * 0.12;

        int firstHorizontalDirection = column == 0 ? 1 : -1;
        int lastHorizontalDirection = column == COLUMN_COUNT - 1 ? -1 : 1;
        for (int horizontal = firstHorizontalDirection;
                horizontal <= lastHorizontalDirection;
                horizontal += 2) {
            for (int vertical : new int[]{-1, 1}) {
                double cornerX = centerX + horizontal * offset;
                double cornerY = centerY + vertical * offset;
                graphics.strokeLine(
                        cornerX, cornerY,
                        cornerX + horizontal * length, cornerY);
                graphics.strokeLine(
                        cornerX, cornerY,
                        cornerX, cornerY + vertical * length);
            }
        }
    }

    private static double point(int index, double cellSize) {
        return cellSize * (index + 0.5);
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
