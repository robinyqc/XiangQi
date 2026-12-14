package org.universe912.demo.match.gameevent;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.content.GameEndedEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventType;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity 
@DiscriminatorValue("1")
public class GameEndedEvent extends GameEvent {
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private GameEndedEventContent content;

    @Override 
    public boolean isBlocking() {
        return true;
    }

    @Override 
    public GameEventType eventType() {
        return GameEventType.GAME_ENDED;
    }

    @Override
    public void run(Board board) {};

    @Override 
    public void revert(Board board) {};

    @Override
    public GameEndedEventContent content() {
        return content;
    }

    protected GameEndedEvent() {}

    public GameEndedEvent(Game game, long seq, Side winSide) {
        super(game, seq);
        this.content = new GameEndedEventContent(winSide);
    }
}
