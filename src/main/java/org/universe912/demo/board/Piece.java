package org.universe912.demo.board;

public final record Piece(PieceType pieceType, Side pieceSide) {
    public static Piece of(PieceType pieceType, Side pieceSide) {
        return new Piece(pieceType, pieceSide);
    }
    public Piece clone() {
        return new Piece(pieceType, pieceSide);
    }
}