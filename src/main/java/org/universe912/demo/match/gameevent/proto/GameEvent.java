package org.universe912.demo.match.gameevent.proto;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.ChessMovedEvent;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;


@Entity 
@Table(name = "game_events")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "event_type", discriminatorType = DiscriminatorType.INTEGER)
public abstract class GameEvent {
    @MapsId("gameId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", referencedColumnName = "id")
    private Game game;

    @EmbeddedId 
    private GameEventId id;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected GameEvent() {}
    
    protected GameEvent(Game game, long seq) {
        this.game = game;
        this.id = new GameEventId(game.getId(), seq);
        this.createdAt = System.currentTimeMillis();
    }

    public long getSeq() {
        return this.id.seq();
    }

    long getGameId() {
        return id.gameId();
    }

    Game getGame() {
        return game;
    }
    
    public abstract void run(Board board);

    public abstract void revert(Board board);

    public abstract GameEventType eventType();

    public abstract boolean isBlocking();

    public abstract Record content();

    public long persist(SessionFactory sf) {
        return sf.fromTransaction(session -> {
            session.persist(this);
            return this.getSeq();
        });
    }

    public long persist(Session session) {
        session.persist(this);
        return this.getSeq();
    }

    public static GameEvent[] loadsEventFromDataBase(SessionFactory sf, long gameId) {
        return sf.fromTransaction(session -> loadEvents(session, gameId));
    }

    public static GameEvent[] loadEvents(Session session, long gameId) {
        var cb = session.getCriteriaBuilder();
        var query = cb.createQuery(GameEvent.class);
        var gameEvent = query.from(GameEvent.class);

        query.select(gameEvent)
             .where(cb.equal(gameEvent.get("id").get("gameId"), gameId))
             .orderBy(cb.asc(gameEvent.get("id").get("seq")));

        return session.createSelectionQuery(query).getResultList().toArray(GameEvent[]::new);
    }

    public void delete(SessionFactory sf) {
        sf.inTransaction(session -> {
            session.remove(this);
        });
    }

    public static long countMove(SessionFactory sf, Game game) {
        return sf.fromTransaction(session -> {
            var cBuilder = session.getCriteriaBuilder();
            var query = cBuilder.createQuery(GameEvent.class);
            var event = query.from(GameEvent.class);

            query.select(event).where(
                cBuilder.equal(event.get("id").get("gameId"), game.getId()),
                cBuilder.equal(event.type(), ChessMovedEvent.class)
                );

            return session.createSelectionQuery(query).getResultCount();
        });
    }
}
