package org.universe912.demo.ui;

import org.universe912.demo.board.Position;

import javafx.scene.layout.StackPane;

public class CellView extends StackPane {
    private final Position position;

    public CellView(Position position) {
        this.position = position;
    }

    public Position getPosition() {
        return position;
    }
}
