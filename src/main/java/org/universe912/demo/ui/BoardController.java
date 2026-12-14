package org.universe912.demo.ui;

import java.util.ArrayList;
import java.util.Random;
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

import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.TextAlignment;


// Canvas 绘制棋盘底部由AI生成
public final class BoardController {
    private static final int ROW_COUNT = 10;
    private static final int COLUMN_COUNT = 9;
    private static final double ASPECT_RATIO = 0.96;

    @FXML
    private StackPane boardRoot;

    @FXML
    private StackPane boardSurface;

    @FXML
    private Canvas boardCanvas;

    @FXML
    private GridPane cellGrid;

    private Game game;
    private GameEventStream gameEventStream;
    private Displacement lastMove;

    public void setGame(Game game) {
        clearSelection();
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
        configureGrid();
        createCells();

        NumberBinding boardWidth = Bindings.min(
                boardRoot.widthProperty(), boardRoot.heightProperty().multiply(ASPECT_RATIO));
        boardSurface.prefWidthProperty().bind(boardWidth);
        boardSurface.prefHeightProperty().bind(boardWidth.divide(ASPECT_RATIO));
        boardSurface.widthProperty().addListener(observable -> drawBoard());
        boardSurface.heightProperty().addListener(observable -> drawBoard());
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

    private CellView selectedCell;

    private void select(CellView cell) {
        if (selectedCell != null) {
            selectedCell.getStyleClass().remove("selected");
        }
        selectedCell = cell;
        if (cell != null) {
            cell.getStyleClass().add("selected");
        }
        updateHints();
    }

    private void clearSelection() {
        select(null);
    }

    private CellView cellAt(Position position) {
        return cells[position.x()][position.y()];
    }

    void showLastMove(Displacement move) {
        if (lastMove != null) {
            cellAt(lastMove.start()).getStyleClass().remove("last-from");
            cellAt(lastMove.target()).getStyleClass().remove("last-to");
        }
        lastMove = move;
        if (move != null) {
            cellAt(move.start()).getStyleClass().add("last-from");
            cellAt(move.target()).getStyleClass().add("last-to");
        }
    }

    private void updateHints() {
        for (CellView[] row : cells) {
            for (CellView cell : row) {
                cell.getStyleClass().removeAll("legal", "capture");
                if (selectedCell == null || cell == selectedCell) continue;
                var move = new Displacement(selectedCell.getPosition(), cell.getPosition());
                if (Check.checkMove(board, move) == CheckSignal.ACCEPTED) {
                    cell.getStyleClass().add(containsPiece(cell) ? "capture" : "legal");
                }
            }
        }
    }

    private boolean containsPiece(CellView cell) {
        return !cell.getChildren().isEmpty();
    }

    public CheckSignal moveTo(CellView targetCell) {
        Displacement displacement = new Displacement(selectedCell.getPosition(), targetCell.getPosition());
        CheckSignal checkSignal = Check.checkMove(board, displacement);
        if (checkSignal == CheckSignal.ACCEPTED) {
            String notation = MoveNotation.format(board, displacement);
            ArrayList<GameEvent> events = new ArrayList<>();
            long seq = gameEventStream.getSeq();

            if (containsPiece(targetCell)) {
                Piece captured = board.pieceAt(targetCell.getPosition()).orElseThrow();

                events.add(new ChessDiedEvent(game, ++seq, targetCell.getPosition(),
                        captured.pieceType(), captured.pieceSide()));
            }

            events.add(new ChessMovedEvent(game, ++seq, displacement));
            events.add(new SideSwitchEvent(game, ++seq, board.currentSide));

            board = gameEventStream.commitTurn(XiangQiApplication.sf, board, events.toArray(GameEvent[]::new));
            targetCell.getChildren().setAll(selectedCell.getChildren().removeFirst());
            clearSelection();
            showLastMove(displacement);
            onMove.accept(notation);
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
                cell.setMinSize(0, 0);
                cell.setSnapToPixel(false);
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
                    } else if (moveTo(cell) == CheckSignal.WRONG_CAP_SIDE) {
                        select(cell);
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
        for (int row = 0; row < ROW_COUNT; row++) {
            for (int column = 0; column < COLUMN_COUNT; column++) {
                CellView cell = cells[row][column];
                cell.getChildren().clear();

                board.pieceAt(row, column).ifPresent(piece -> cell.getChildren().add(new PieceView(piece)));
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
        drawWood(graphics, width, height);

        // 棋线与可点击的格子使用相同的左右留白。
        double margin = width / 80;
        cellGrid.setPadding(new Insets(0, margin, 0, margin));
        graphics.save();
        graphics.translate(margin, 0);
        double gridWidth = width - 2 * margin;
        double cellWidth = gridWidth / COLUMN_COUNT;
        double cellHeight = height / ROW_COUNT;
        double left = point(0, cellWidth);
        double right = point(COLUMN_COUNT - 1, cellWidth);
        double top = point(0, cellHeight);
        double bottom = point(ROW_COUNT - 1, cellHeight);

        graphics.setStroke(Color.web("#512d16"));
        graphics.setLineWidth(clamp(
                Math.min(cellWidth, cellHeight) * 0.025, 1.0, 3.0));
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
        drawRiverLabels(graphics, gridWidth, cellHeight);
        graphics.setLineWidth(Math.max(0.8, cellHeight * 0.016));
        drawPositionMarks(graphics, cellWidth, cellHeight);
        graphics.restore();
    }

    private void drawWood(GraphicsContext graphics, double width, double height) {
        double arc = width * 0.035;
        graphics.setFill(new LinearGradient(
                0, 0, 0.25, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#e1b578")),
                new Stop(0.52, Color.web("#e6bb82")),
                new Stop(1, Color.web("#dcae73"))));
        graphics.fillRoundRect(0, 0, width, height, arc, arc);

        // 固定种子，调整窗口大小时木纹不变。
        Random grain = new Random(912);
        Color light = Color.rgb(255, 232, 175, 0.06);
        Color dark = Color.rgb(131, 71, 24, 0.032);
        for (int i = 0; i < 1800; i++) {
            double length = width * (0.02 + grain.nextDouble() * 0.27);
            double x = grain.nextDouble() * (width - length);
            double y = arc / 2 + grain.nextDouble() * (height - arc);
            graphics.setFill(grain.nextBoolean() ? light : dark);
            graphics.fillOval(x, y, length, height * (0.0006 + grain.nextDouble() * 0.002));
        }
        graphics.setStroke(Color.rgb(118, 67, 27, 0.28));
        graphics.setLineWidth(1);
        graphics.strokeRoundRect(0.5, 0.5, width - 1, height - 1, arc, arc);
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

    private void drawRiverLabels(
            GraphicsContext graphics,
            double width,
            double cellHeight) {
        graphics.setFill(graphics.getStroke());
        graphics.setLineWidth(cellHeight * 0.012);
        graphics.setFont(PieceView.scriptFont(cellHeight * 0.51));
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.setTextBaseline(VPos.CENTER);

        double riverY = cellHeight * 5.0;
        graphics.fillText("楚  河", width * 0.275, riverY);
        graphics.fillText("汉  界", width * 0.725, riverY);
        graphics.strokeText("楚  河", width * 0.275, riverY);
        graphics.strokeText("汉  界", width * 0.725, riverY);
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
        double offset = Math.min(cellWidth, cellHeight) * 0.07;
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
