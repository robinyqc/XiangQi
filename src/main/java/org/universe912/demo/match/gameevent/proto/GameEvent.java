package org.universe912.demo.match.gameevent.proto;

import org.universe912.demo.board.Board;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;


@Entity 
@Table(name = "game_events")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "event_type", discriminatorType = DiscriminatorType.INTEGER)
public abstract class GameEvent {
    @EmbeddedId 
    private GameEventId id;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected GameEvent() {}
    
    protected GameEvent(GameEventId id) {
        this.id = id;
        this.createdAt = System.currentTimeMillis();
    }
    
    public abstract void run(Board board);

    public abstract void revert(Board board);

    public abstract GameEventType eventType();

    public abstract boolean isBlocking();
}