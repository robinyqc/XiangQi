package org.universe912.demo.match.gameevent;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.content.ChessMovedEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventType;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity 
@DiscriminatorValue("2")
public class ChessMovedEvent extends GameEvent {
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private ChessMovedEventContent content;

    @Override 
    public boolean isBlocking() {
        return false;
    }

    @Override 
    public GameEventType eventType() {
        return GameEventType.CHESS_MOVED;
    }

    public Displacement move() { 
        return content.displacement();
     }

    @Override 
    public void run(Board board) {
        board.move(content.displacement());
    }

    @Override 
    public void revert(Board board) {
        board.move(content.displacement().rollback());
    }

    @Override
    public ChessMovedEventContent content() {
        return content;
    }

    protected ChessMovedEvent() {}

    public ChessMovedEvent(Game game, long seq, Displacement displacement) {
        super(game, seq);
        this.content = new ChessMovedEventContent(displacement);
    }
}
