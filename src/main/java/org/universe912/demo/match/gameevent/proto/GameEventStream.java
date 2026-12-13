package org.universe912.demo.match.gameevent.proto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.hibernate.SessionFactory;
import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.board.Board;
import org.universe912.demo.match.Game;

public class GameEventStream {
    private ArrayList<GameEvent> gameEvents;
    private int cursor;

    public GameEventStream(GameEvent[] gameEvents) {
        this.gameEvents = new ArrayList<GameEvent>(Arrays.asList(gameEvents));
        this.cursor = 0;
    }

    public void newEvent(GameEvent gameEvent) {
        gameEvents.add(gameEvent);
    }

    public GameEvent pop(Board board) {
        if (gameEvents.size() != cursor) {
            // TODO: Throw IllegalIndeexUndoException
            return null;
        }
        cursor--;
        GameEvent rme = gameEvents.removeLast();
        rme.revert(board);
        return rme;
    }

    public GameEvent[] popUntilBlockingEvent(SessionFactory sf, Board board) {
        if (gameEvents.size() != cursor) {
            // TODO: Throw IllegalIndeexUndoException
            return null;
        }
        
        ArrayList<GameEvent> events = new ArrayList<>();

        while (cursor > 0) {
            GameEvent ge = gameEvents.getLast();
            if (ge.isBlocking()) {
                break;
            }
            ge.revert(board);
            ge.delete(sf);
            events.add(gameEvents.removeLast());
        }

        return events.toArray(new GameEvent[]{});
    }

    public void stepForward(Board board) {
        if (gameEvents.size() == cursor) {
            // TODO: Throw Exception
            return;
        }
        gameEvents.get(cursor)
                  .run(board);
        cursor++;
    }

    public void stepBackward(Board board) {
        if (cursor == 0) {
            // TODO: Throw Exception
            return ;
        }
        gameEvents.get(cursor-1)
                  .revert(board);
        cursor--;
    }

    public void stepForwardUntilBlockingEvent(Board board) {
        while (cursor < gameEvents.size()) {
            GameEvent ge = gameEvents.get(cursor);
            ge.run(board);

            cursor++;

            if (ge.isBlocking()) {
                break;
            }
        }
    }
    
    // Should Remember to stepBackward() first to avoid this function to stop at the current blocking event forever
    public void stepBackwardUntilBlockingEvent(Board board) {
        while (cursor > 0) {
            GameEvent ge = gameEvents.get(cursor-1);
            if (ge.isBlocking()) {
                break;
            }
            
            ge.revert(board);
            
            cursor--;
        }
    }

    public Board commitTurn(
        SessionFactory sf,
        Board board,
        GameEvent... events
    ) {
        if (cursor != gameEvents.size()) {
            // TODO: Throw exception
            return null;
        }

        Board next = board.copy();

        for (GameEvent event : events) {
            event.run(next);
        }

        sf.inTransaction(session -> {
            for (GameEvent event : events) {
                event.persist(session);
            }
        });

        gameEvents.addAll(List.of(events));
        cursor = gameEvents.size();

        return next;
    }

    public int getSeq() {
        return this.gameEvents.size();
    }
}
