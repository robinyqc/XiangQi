package org.universe912.demo;

import org.universe912.demo.board.*;

import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

public class PieceView extends StackPane {
    private final Circle frame = new Circle();
    private final Circle face = new Circle();
    private final Text glyph = new Text();

    public PieceView(CellView cell, Piece piece) {
        prefWidthProperty().bind(
            cell.widthProperty().multiply(0.78));
        prefHeightProperty().bind(
                cell.heightProperty().multiply(0.78));
        getChildren().addAll(frame, face, glyph);
        setMouseTransparent(true);
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        boolean isRed = piece.pieceSide() == Side.RED;
        String sideClass = isRed ? "red" : "black";
        frame.getStyleClass().addAll("piece-frame", "piece-frame-" + sideClass);
        face.getStyleClass().add("piece-face");
        glyph.getStyleClass().addAll("piece-glyph", "piece-glyph-" + sideClass);

        if (isRed) {
            glyph.setText(
                switch (piece.pieceType()) {
                    case CHARIOT->"车";
                    case HORSE->"马";
                    case CANNON->"炮";
                    case SOLDIER->"兵";
                    case ADVISOR->"仕";
                    case ELEPHANT->"相";
                    case GENERAL->"帅";
                }
            );
        }
        else {
            glyph.setText(
                switch (piece.pieceType()) {
                    case CHARIOT->"车";
                    case HORSE->"马";
                    case CANNON->"炮";
                    case SOLDIER->"卒";
                    case ADVISOR->"士";
                    case ELEPHANT->"象";
                    case GENERAL->"将";
                }
            );
        }

        widthProperty().addListener(e -> updateGeometry());
        heightProperty().addListener(e -> updateGeometry());
    }

    private void updateGeometry() {
        double size = Math.min(getWidth(), getHeight());
        frame.setRadius(size * 0.46);
        face.setRadius(size * 0.43);

        glyph.setFont(Font.font("Songti SC", FontWeight.BOLD, size * 0.39));
    }

    public void setSelected(boolean selected, Color color) {
        if (selected) {
            DropShadow glow = new DropShadow();
            glow.setColor(color.deriveColor(1, 1, 1, 0.5));
            glow.setRadius(12);
            glow.setSpread(0.35);
            frame.setEffect(glow);
        } else {
            frame.setEffect(null);
        }
    }
}
