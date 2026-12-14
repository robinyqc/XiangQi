package org.universe912.demo.board;

import java.util.Optional;

public class Board {
    static final int ROW_COUNT = 10;
    static final int COLUMN_COUNT = 9;

    private final Piece[][] pieces;
    public Side currentSide;

    public Board(Piece[][] pieces, Side currentSide) {
        this.pieces = copyPieces(pieces);
        this.currentSide = currentSide;
    }

    public Board(Board source, Side currentSide) {
        this(source.pieces, currentSide);
    }

    public Board() {
        this.pieces = new Piece[ROW_COUNT][COLUMN_COUNT];
        this.currentSide = Side.RED;
    }

    public Optional<Piece> pieceAt(int x, int y) {
        return pieceAt(Position.of(x, y));
    }

    public Optional<Piece> pieceAt(Position position) {
        return Optional.ofNullable(pieces[position.x()][position.y()]);
    }

    public Board copy() {
        return new Board(pieces, currentSide);
    }

    public void copyFrom(Board source) {
        copyPieces(source.pieces, pieces);
        currentSide = source.currentSide;
    }

    public void setPieceAt(Position position, Piece piece) {
        pieces[position.x()][position.y()] = piece;
    }

    public void setCurrentSide(Side currentSide) {
        this.currentSide = currentSide;
    }

    public void switchCurrentSide() {
        if (currentSide == Side.RED) currentSide = Side.BLACK;
        else currentSide = Side.RED;
    }

    private static Piece[][] copyPieces(Piece[][] source) {
        Piece[][] copy = new Piece[ROW_COUNT][COLUMN_COUNT];
        copyPieces(source, copy);
        return copy;
    }

    private static void copyPieces(Piece[][] source, Piece[][] copy) {
        for (int row = 0; row < ROW_COUNT; row++) {
            System.arraycopy(source[row], 0, copy[row], 0, COLUMN_COUNT);
        }
    }

    public void move(Displacement displacement) {
        // public Optional<Piece> move(Displacement displacement) {
        // Optional<Piece> result = pieceAt(displacement.target());
        setPieceAt(displacement.target(), pieceAt(displacement.start())
            .orElseThrow(() -> new IllegalArgumentException("")));
        setPieceAt(displacement.start(), null);
        // return result;
    }
}
