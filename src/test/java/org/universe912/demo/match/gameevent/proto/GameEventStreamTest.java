package org.universe912.demo.match.gameevent.proto;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.Arrays;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.ChessDiedEvent;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.GameStartedEvent;
import org.universe912.demo.match.gameevent.SideSwitchEvent;
import org.universe912.demo.match.user.User;

class GameEventStreamTest {
    private SessionFactory sf;
    private Game game;
    private GameEventStream stream;
    private Board board;

    @BeforeEach
    void setup(@TempDir Path dir) {
        sf = new Configuration()
                .setProperty("jakarta.persistence.jdbc.driver", "org.sqlite.JDBC")
                .setProperty("jakarta.persistence.jdbc.url", "jdbc:sqlite:" + dir.resolve("test.db"))
                .setProperty("hibernate.dialect", "org.hibernate.community.dialect.SQLiteDialect")
                .setProperty("hibernate.hbm2ddl.auto", "create")
                .addAnnotatedClass(User.class)
                .addAnnotatedClass(Game.class)
                .addAnnotatedClass(GameEvent.class)
                .addAnnotatedClass(GameStartedEvent.class)
                .addAnnotatedClass(GameEndedEvent.class)
                .addAnnotatedClass(ChessMovedEvent.class)
                .addAnnotatedClass(ChessDiedEvent.class)
                .addAnnotatedClass(SideSwitchEvent.class)
                .buildSessionFactory();
        User user = new User("test", "unused");
        user.persist(sf);
        game = new Game(user, "test");
        game.persist(sf);
        stream = GameEventStream.load(sf, game.getId());
        board = stream.replay();
    }

    @AfterEach
    void close() {
        sf.close();
    }

    private void move(int row, int column, int toRow, int toColumn) {
        long seq = stream.getSeq();
        board = stream.commitTurn(sf, board,
                new ChessMovedEvent(game, seq + 1, new Displacement(row, column, toRow, toColumn)),
                new SideSwitchEvent(game, seq + 2, board.currentSide));
    }

    private void capture() {
        move(6, 0, 5, 0);
        move(3, 0, 4, 0);
        board = stream.commitTurn(sf, board,
                new ChessDiedEvent(game, 5, Position.of(4, 0), PieceType.SOLDIER, Side.BLACK),
                new ChessMovedEvent(game, 6, new Displacement(5, 0, 4, 0)),
                new SideSwitchEvent(game, 7, Side.RED));
    }

    private void assertPosition(Board expected, Board actual) {
        assertEquals(expected.currentSide, actual.currentSide);
        for (int row = 0; row < 10; row++) {
            for (int col = 0; col < 9; col++) {
                assertEquals(expected.pieceAt(row, col), actual.pieceAt(row, col));
            }
        }
    }

    private GameEvent[] saved() {
        return GameEvent.loadsEventFromDataBase(sf, game.getId());
    }

    @Test
    void openingIsSavedOnceAndCanBeReplayedFromAnEmptyBoard() {
        GameEvent[] events = saved();
        assertEquals(1, events.length);
        assertEquals(GameEventType.GAME_STARTED, events[0].eventType());
        assertEquals(0, events[0].getSeq());
        assertEquals(Side.RED, board.currentSide);
        assertEquals(Piece.of(PieceType.GENERAL, Side.BLACK), board.pieceAt(0, 4).orElseThrow());
        assertEquals(Piece.of(PieceType.GENERAL, Side.RED), board.pieceAt(9, 4).orElseThrow());
        int pieces = 0;
        for (int row = 0; row < 10; row++) {
            for (int col = 0; col < 9; col++) {
                if (board.pieceAt(row, col).isPresent()) {
                    pieces++;
                }
            }
        }
        assertEquals(32, pieces);
        Board opening = board.copy();
        stream.stepBackward(board);
        assertPosition(new Board(), board);
        assertFalse(stream.canStepBackward());
        assertThrows(IllegalStateException.class, () -> move(6, 0, 5, 0));
        stream.stepForward(board);
        assertPosition(opening, board);
        assertNull(stream.pop(board));
        assertEquals(0, stream.popUntilBlockingEvent(sf, board).length);
        assertEquals(0, stream.getSeq());
        assertPosition(opening, board);
        assertEquals(1, saved().length);
    }

    @Test
    void legacySaveReplaysWithoutWritingAnOpeningOrRenumberingMoves() {
        sf.inTransaction(session -> session.createMutationQuery(
                "delete from GameEvent e where e.id.gameId = :gameId and e.id.seq = 0")
                .setParameter("gameId", game.getId()).executeUpdate());
        stream = GameEventStream.load(sf, game.getId());
        board = stream.replay();
        assertPosition(GameStartedEvent.initialBoard(), board);
        assertEquals(0, saved().length);
        move(6, 0, 5, 0);
        assertEquals(1, saved()[0].getSeq());
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
        assertEquals(2, saved().length);
        stream.popUntilBlockingEvent(board);
        assertPosition(GameStartedEvent.initialBoard(), board);
        assertEquals(0, saved().length);
    }

    @Test
    void rewindAndRedoCaptureWithoutDeletingHistory() {
        capture();
        Board finalPosition = board.copy();
        stream.stepBackwardUntilBlockingEvent(board);
        assertEquals(4, stream.getSeq());
        assertEquals(Side.RED, board.currentSide);
        assertEquals(Piece.of(PieceType.SOLDIER, Side.BLACK), board.pieceAt(4, 0).orElseThrow());
        assertEquals(Piece.of(PieceType.SOLDIER, Side.RED), board.pieceAt(5, 0).orElseThrow());
        assertThrows(IllegalStateException.class, () -> stream.popUntilBlockingEvent(sf, board));
        assertEquals(8, saved().length);
        stream.stepForwardUntilBlockingEvent(board);
        assertPosition(finalPosition, board);
        assertFalse(stream.canStepForward());
        stream.stepBackward(board);
        assertEquals(6, stream.getSeq());
        assertEquals(Side.RED, board.currentSide);
        assertThrows(IllegalStateException.class, () -> move(6, 2, 5, 2));
        stream.stepForward(board);
        assertPosition(finalPosition, board);
    }

    @Test
    void reloadThenContinueFromTheLastSavedSequence() {
        capture();
        stream = GameEventStream.load(sf, game.getId());
        assertThrows(IllegalStateException.class, () -> move(3, 2, 4, 2));
        assertEquals(8, saved().length);
        Board restored = stream.replay();
        assertPosition(board, restored);
        assertEquals(7, stream.getSeq());
        board = restored;
        move(3, 2, 4, 2);
        assertEquals(10, saved().length);
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
    }

    @Test
    void singlePopAndRemainingTurnStayInSyncWithStorage() {
        capture();
        assertEquals(7, stream.pop(board).getSeq());
        assertEquals(7, saved().length);
        assertEquals(Side.RED, board.currentSide);
        assertEquals(2, stream.popUntilBlockingEvent(board).length);
        assertEquals(4, stream.getSeq());
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
    }

    @Test
    void replayUsesStoredSequenceAndStopsAtEachBoundary() {
        long seq = (long) Integer.MAX_VALUE + 1;
        stream = new GameEventStream(new GameEvent[] {
                new GameStartedEvent(game, 1),
                new ChessMovedEvent(game, seq, new Displacement(6, 0, 5, 0)),
                new SideSwitchEvent(game, seq + 1, Side.RED)
        });
        stream.stepForwardUntilBlockingEvent(board);
        assertEquals(1, stream.getSeq());
        stream.stepForwardUntilBlockingEvent(board);
        assertEquals(seq + 1, stream.getSeq());
        assertEquals(Side.BLACK, board.currentSide);
        stream.stepBackwardUntilBlockingEvent(board);
        assertEquals(1, stream.getSeq());
        assertPosition(GameStartedEvent.initialBoard(), board);
        stream.stepBackwardUntilBlockingEvent(board);
        assertFalse(stream.canStepBackward());
        assertPosition(new Board(), board);
    }

    @Test
    void failedReplayDoesNotApplyHalfACapture() {
        stream = new GameEventStream(new GameEvent[] {
                new ChessDiedEvent(game, 1, Position.of(3, 0), PieceType.SOLDIER, Side.BLACK),
                new ChessMovedEvent(game, 2, new Displacement(4, 0, 3, 0)),
                new SideSwitchEvent(game, 3, Side.RED)
        });
        assertThrows(IllegalArgumentException.class, () -> stream.stepForwardUntilBlockingEvent(board));
        assertPosition(GameStartedEvent.initialBoard(), board);
        assertFalse(stream.canStepBackward());
        assertTrue(stream.canStepForward());
    }

    @Test
    void popDeletesExactlyOneTurnAndAllowsAnotherMove() {
        capture();
        GameEvent[] removed = stream.popUntilBlockingEvent(sf, board);
        assertArrayEquals(new long[]{7, 6, 5}, Arrays.stream(removed).mapToLong(GameEvent::getSeq).toArray());
        assertEquals(5, saved().length);
        assertFalse(stream.canStepForward());
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
        move(6, 2, 5, 2);
        assertEquals(7, saved().length);
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
    }

    @Test
    void committingAfterRewindReplacesOnlyTheAbandonedBranch() {
        capture();
        stream.stepBackwardUntilBlockingEvent(board);
        move(6, 2, 5, 2);
        assertEquals(7, saved().length);
        assertEquals(6, stream.getSeq());
        assertFalse(stream.canStepForward());
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
    }

    @Test
    void failedReplacementRollsBackTheDeleteAndPreservesRedo() {
        move(6, 0, 5, 0);
        Board original = board.copy();
        stream.stepBackwardUntilBlockingEvent(board);
        SideSwitchEvent failure = new SideSwitchEvent(game, 2, Side.RED) {
            @Override
            public long persist(Session session) {
                throw new IllegalStateException("simulated save failure");
            }
        };
        var error = assertThrows(IllegalStateException.class, () -> stream.commitTurn(sf, board,
                new ChessMovedEvent(game, 1, new Displacement(6, 2, 5, 2)), failure));
        assertEquals("simulated save failure", error.getMessage());
        assertPosition(GameStartedEvent.initialBoard(), board);
        assertEquals(0, stream.getSeq());
        assertPosition(original, Game.loadsFromDatabase(sf, game.getId()));
        stream.stepForwardUntilBlockingEvent(board);
        assertPosition(original, board);
    }

    @Test
    void staleStreamCannotRemoveAReplacementWithTheSameEventCount() {
        move(6, 0, 5, 0);
        GameEventStream stale = GameEventStream.load(sf, game.getId());
        Board oldPosition = stale.replay();
        stream.stepBackwardUntilBlockingEvent(board);
        move(6, 2, 5, 2);
        game.setName("renamed");
        game.update(sf);
        Game renamed = sf.fromTransaction(session -> session.find(Game.class, game.getId()));
        assertEquals("renamed", renamed.getName());
        assertTrue(renamed.getUpdatedAt() > game.getCreatedAt());
        assertThrows(IllegalStateException.class, () -> stale.popUntilBlockingEvent(oldPosition));
        assertEquals(3, saved().length);
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
        move(3, 0, 4, 0);
        assertEquals(5, saved().length);
    }

    @Test
    void staleStreamCannotDeleteNewerMoves() {
        move(6, 0, 5, 0);
        GameEventStream stale = GameEventStream.load(sf, game.getId());
        Board before = stale.replay();
        Board snapshot = before.copy();
        move(3, 0, 4, 0);
        assertThrows(IllegalStateException.class, () -> stale.popUntilBlockingEvent(sf, before));
        assertEquals(2, stale.getSeq());
        assertPosition(snapshot, before);
        assertPosition(board, Game.loadsFromDatabase(sf, game.getId()));
    }
}
