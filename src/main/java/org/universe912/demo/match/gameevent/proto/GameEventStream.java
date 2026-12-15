package org.universe912.demo.match.gameevent.proto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.board.Board;
import org.universe912.demo.board.Check;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.SideSwitchEvent;

public class GameEventStream {
    private final List<GameEvent> gameEvents = new ArrayList<>();
    private int cursor;
    private Long gameId;

    public GameEventStream(GameEvent[] events) {
        for (GameEvent event : events) {
            newEvent(event);
        }
    }

    public static GameEventStream load(SessionFactory sf, long gameId) {
        return sf.fromTransaction(session -> {
            GameEventStream stream = new GameEventStream(GameEvent.loadEvents(session, gameId));
            
            stream.gameId = gameId;
            return stream;
        });
    }


    public void newEvent(GameEvent event) {
        gameId = event.getGameId();
        gameEvents.add(event);
    }

    public Board replay() {
        Board board = new Board();
        for (GameEvent event : gameEvents) {
            event.run(board);
        }
        cursor = gameEvents.size();
        return board;
    }

    public List<Displacement> moves() {
        return gameEvents.stream()
                         .filter(ChessMovedEvent.class::isInstance)
                         .map(event -> ((ChessMovedEvent) event).move())
                         .toList();
    }

    public int appliedMoveCount() {
        return (int) gameEvents.subList(0, cursor).stream()
                               .filter(ChessMovedEvent.class::isInstance)
                               .count();
    }

    public long getSeq() {
        return cursor == 0 ? 0 : gameEvents.get(cursor - 1).getSeq();
    }

    public Side winner() {
        return !gameEvents.isEmpty() && gameEvents.getLast() instanceof GameEndedEvent end
                ? end.content().winSide() : null;
    }

    public boolean canStepForward() {
        return cursor < gameEvents.size();
    }

    public boolean canStepBackward() {
        return cursor > 0;
    }

    public void stepForward(Board board) {
        if (canStepForward()) {
            moveTo(board, cursor + 1);
        }
    }

    public void stepBackward(Board board) {
        if (canStepBackward()) {
            moveTo(board, cursor - 1);
        }
    }

    public void stepForwardUntilBlockingEvent(Board board) {
        int end = cursor;
        while (end < gameEvents.size()) {
            GameEvent event = gameEvents.get(end++);
            if (event.isBlocking()) {
                break;
            }
        }
        moveTo(board, end);
    }

    public void stepBackwardUntilBlockingEvent(Board board) {
        moveTo(board, previousBoundary());
    }

    private int previousBoundary() {
        int start = Math.max(0, cursor - 1);
        // 处理已经结束的对局
        if (start > 0 && gameEvents.get(start) instanceof GameEndedEvent
                && gameEvents.get(start - 1) instanceof SideSwitchEvent) {
            start--;
        }
        while (start > 0 && !gameEvents.get(start - 1).isBlocking()) {
            start--;
        }
        return start;
    }

    private Board boardAt(Board board, int target) {
        Board next = board.copy();
        for (int i = cursor; i < target; i++) {
            gameEvents.get(i).run(next);
        }
        for (int i = cursor - 1; i >= target; i--) {
            gameEvents.get(i).revert(next);
        }
        return next;
    }

    private void moveTo(Board board, int target) {
        if (target != cursor) {
            board.copyFrom(boardAt(board, target));
            cursor = target;
        }
    }

    public GameEvent pop(Board board) {
        GameEvent[] removed = removeTail(XiangQiApplication.sf, board, Math.max(0, cursor - 1));
        return removed.length == 0 ? null : removed[0];
    }

    public GameEvent[] popUntilBlockingEvent(Board board) {
        return removeTail(XiangQiApplication.sf, board, previousBoundary());
    }

    public GameEvent[] popUntilBlockingEvent(SessionFactory sf, Board board) {
        return removeTail(sf, board, previousBoundary());
    }

    private GameEvent[] removeTail(SessionFactory sf, Board board, int start) {
        // Dont delete the GameStartedEvent
        if (start == cursor || (start == 0)) {
            return new GameEvent[0];
        }

        Board previous = boardAt(board, start);
        List<GameEvent> removed = gameEvents.subList(start, cursor);
        GameEvent[] result = removed.reversed().toArray(GameEvent[]::new);
        
        saveTail(sf, gameId, start);

        removed.clear();
        cursor = start;
        board.copyFrom(previous);
        return result;
    }

    public Board commitTurn(SessionFactory sf, Board board, GameEvent... events) {
        long id = gameId == null ? events[0].getGameId() : gameId;
        Board next = board.copy();
        for (GameEvent event : events) {
            event.run(next);
        }

        // 将死
        GameEvent last = events.length == 0 ? null : events[events.length - 1];
        if (last instanceof SideSwitchEvent && !Check.hasLegalMove(next)) {
            last = new GameEndedEvent(last.getGame(), last.getSeq() + 1, board.currentSide);
            events = Arrays.copyOf(events, events.length + 1);
            events[events.length - 1] = last;
        }

        saveTail(sf, id, cursor, events);
        if (last instanceof GameEndedEvent) last.getGame().setFinished(true);
        gameEvents.subList(cursor, gameEvents.size()).clear();
        gameEvents.addAll(List.of(events));
        cursor = gameEvents.size();
        return next;
    }

    private void saveTail(SessionFactory sf, long id, int start, GameEvent... events) {
        sf.fromTransaction(session -> {
            Game game = session.find(Game.class, id);
            if (game.isFinished() && events.length > 0) throw new IllegalStateException("对局已结束");

            deleteTail(session, start);

            for (GameEvent event : events) {
                event.persist(session);
            }
            game.setFinished(events.length > 0 && events[events.length - 1] instanceof GameEndedEvent);

            return game.markSaved();
        });
        gameId = id;
    }

    private void deleteTail(Session session, int start) {
        if (start == gameEvents.size()) {
            return;
        }

        session.createMutationQuery("delete from GameEvent e where e.id.gameId = :gameId and e.id.seq >= :seq")
               .setParameter("gameId", gameId)
               .setParameter("seq", gameEvents.get(start).getSeq())
               .executeUpdate();
        
    }
}
