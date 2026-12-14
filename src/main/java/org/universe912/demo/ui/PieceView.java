package org.universe912.demo.ui;

import java.util.List;

import org.universe912.demo.board.Piece;
import org.universe912.demo.board.Side;

import javafx.beans.binding.Bindings;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;

public class PieceView extends StackPane {
    private final Circle ring = new Circle();
    private final Circle face = new Circle();
    private final Text glyph = new Text();

    public PieceView(Piece piece) {
        getChildren().addAll(ring, face, glyph);
        setMouseTransparent(true);
        setMinSize(0, 0);
        setSnapToPixel(false);

        boolean isRed = piece.pieceSide() == Side.RED;
        String sideClass = isRed ? "red" : "black";
        ring.getStyleClass().add("piece-ring");
        face.getStyleClass().addAll("piece-face", "piece-face-" + sideClass);
        glyph.getStyleClass().addAll("piece-glyph", "piece-glyph-" + sideClass);

        glyph.setBoundsType(TextBoundsType.VISUAL);
        glyph.setText(nameOf(piece));

        var size = Bindings.min(widthProperty(), heightProperty());
        ring.radiusProperty().bind(size.multiply(0.445));
        ring.strokeWidthProperty().bind(size.multiply(0.043));
        face.radiusProperty().bind(size.multiply(0.38));
        face.strokeWidthProperty().bind(size.multiply(0.024));
        glyph.strokeWidthProperty().bind(size.multiply(0.018));
        glyph.fontProperty().bind(Bindings.createObjectBinding(
                () -> scriptFont(size.doubleValue() * 0.51), size));
    }

    static String nameOf(Piece piece) {
        boolean red = piece.pieceSide() == Side.RED;
        return switch (piece.pieceType()) {
            case CHARIOT -> "车";
            case HORSE -> "马";
            case CANNON -> "炮";
            case SOLDIER -> red ? "兵" : "卒";
            case ADVISOR -> red ? "仕" : "士";
            case ELEPHANT -> red ? "相" : "象";
            case GENERAL -> red ? "帅" : "将";
        };
    }

    private static final String SCRIPT_FONT = List.of(
            "KaiTi", "楷体", "Kaiti SC", "STKaiti", "AR PL UKai CN", "SimSun")
            .stream().filter(Font.getFamilies()::contains).findFirst().orElse("Serif");

    static Font scriptFont(double size) {
        return Font.font(SCRIPT_FONT, FontWeight.BOLD, size);
    }
}
