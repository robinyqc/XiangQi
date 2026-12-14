package org.universe912.demo.match.gameevent;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.content.ChessDiedEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventType;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity 
@DiscriminatorValue("3")
public class ChessDiedEvent extends GameEvent {
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private ChessDiedEventContent content;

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
        board.setPieceAt(content.position(), null);
    }

    @Override 
    public void revert(Board board) {
        board.setPieceAt(content.position(), new Piece(content.pieceType(), content.side()));
    }

    @Override
    public ChessDiedEventContent content() {
        return content;
    }

    protected ChessDiedEvent() {}

    public ChessDiedEvent(Game game, long seq, Position position, PieceType pieceType, Side side) {
        super(game, seq);
        this.content = new ChessDiedEventContent(position, pieceType, side);
    }
}