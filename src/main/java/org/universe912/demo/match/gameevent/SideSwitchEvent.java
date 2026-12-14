package org.universe912.demo.match.gameevent;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.content.SideSwitchEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventType;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity 
@DiscriminatorValue("4")
public class SideSwitchEvent extends GameEvent {
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private SideSwitchEventContent content;

    @Override 
    public boolean isBlocking() {
        return true;
    }

    @Override 
    public GameEventType eventType() {
        return GameEventType.SIDE_SWITCHED;
    }

    @Override 
    public void run(Board board) {
        board.switchCurrentSide();
    }

    @Override 
    public void revert(Board board) {
        board.switchCurrentSide();
    }

    @Override
    public SideSwitchEventContent content() {
        return content;
    }

    protected SideSwitchEvent() {}

    public SideSwitchEvent(Game game, long seq, Side fromSide) {
        super(game, seq);
        this.content = new SideSwitchEventContent(fromSide);
    }
}
