package org.universe912.demo.match.gameevent;

import org.universe912.demo.board.Board;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.content.GameStartedEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventId;
import org.universe912.demo.match.gameevent.proto.GameEventType;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity 
@DiscriminatorValue("0")
public class GameStartedEvent extends GameEvent {
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private GameStartedEventContent content;

    @Override 
    public boolean isBlocking() {
        return true;
    };

    @Override 
    public GameEventType eventType() {
        return GameEventType.GAME_STARTED;
    }

    @Override 
    public void run(Board board) {};

    @Override 
    public void revert(Board board) {};

    protected GameStartedEvent() {}

    public GameStartedEvent(Game game, long seq) {
        super(game, seq);
        this.content = new GameStartedEventContent();
    }
}

