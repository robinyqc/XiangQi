package org.universe912.demo.match;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.hibernate.SessionFactory;
import org.universe912.demo.board.Board;
import org.universe912.demo.match.gameevent.GameStartedEvent;
import org.universe912.demo.match.gameevent.proto.GameEventStream;
import org.universe912.demo.match.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "matches")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public class Game {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private long Id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "is_finished", nullable = false)
    private boolean isFinished = false;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    @Column(name = "updated_at", nullable = false)
    private long updatedAt;

    public long getId() {
        return this.Id;
    }

    protected Game() {}

    public Game(User user, String name) {
        this.user = user;
        this.name = name;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    public String getUsername() {
        return user.getUsername();
    }

    public String getName() {
        return this.name;
    }

    public long getCreatedAt() {
        return this.createdAt;
    }

    public long getUpdatedAt() {
        return this.updatedAt;
    }

    public long markSaved() {
        updatedAt = System.currentTimeMillis();
        return updatedAt;
    }

    public long persist(SessionFactory sf) {
        return sf.fromTransaction(session -> {
            session.persist(this);
            return this.getId();
        });
    }

    public static Game[] listGames(SessionFactory sf, long userId) {
        return sf.fromTransaction(session -> {
            var cb = session.getCriteriaBuilder();
            var query = cb.createQuery(Game.class);
            var game = query.from(Game.class);

            query.select(game)
                 .where(cb.equal(game.get("user").get("id"), userId));

            return session.createSelectionQuery(query).getResultList().toArray(new Game[]{});
        });
    }

    public static long countGames(SessionFactory sf, long userId) {
        return sf.fromTransaction(session -> {
            var cb = session.getCriteriaBuilder();
            var query = cb.createQuery(Game.class);
            var game = query.from(Game.class);

            query.select(game)
                .where(cb.equal(game.get("user").get("id"), userId));

            return session.createSelectionQuery(query).getResultCount();
        });
}

    public static Board loadsFromDatabase(SessionFactory sf, long gameId) {
        return GameEventStream.load(sf, gameId).replay();
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isFinished() {
        return isFinished;
    }

    public void setFinished(boolean isFinished) {
        this.isFinished = isFinished;
    }

    public void persistFinished(SessionFactory sf, boolean isFinished) {
        sf.inTransaction(session -> {
            Game save = session.find(Game.class, getId());
            save.setFinished(isFinished);
        });
    }

    public void update(SessionFactory sf) {
        sf.inTransaction(session -> {
            Game save = session.find(Game.class, getId());
            save.setName(name);
        });
    }

    public void delete(SessionFactory sf) {
        sf.inTransaction(session -> {
            Game game = session.find(Game.class, this.getId());

            if (game == null) return;

            session.createMutationQuery(
                "delete from GameEvent e where e.id.gameId = :gameId"
            )
            .setParameter("gameId", this.getId())
            .executeUpdate();

            session.remove(game);
        });
    }
}
