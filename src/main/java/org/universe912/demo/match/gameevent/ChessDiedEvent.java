package org.universe912.demo.match.gameevent;

import org.universe912.demo.board.Board;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Side;

public class ChessDiedEvent extends GameEvent {
    Position position;
    PieceType pieceType;
    Side side;
    @Override 
    public boolean isBlocking() {
        return false;
    }

    @Override
    public GameEventType eventType() {
        return GameEventType.CHESS_DIED;
    }

    @Override 
    public void run(Board board) {
        board.setPieceAt(position, null);
    }

    @Override 
    public void revert(Board board) {
        board.setPieceAt(position, new Piece(pieceType, side));
    }
}
