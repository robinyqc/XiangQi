package org.universe912.demo.match;

import org.hibernate.SessionFactory;
import org.universe912.demo.match.gameevent.ChessDiedEvent;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.GameStartedEvent;
import org.universe912.demo.match.gameevent.SideSwitchEvent;
import org.universe912.demo.match.gameevent.content.ChessDiedEventContent;
import org.universe912.demo.match.gameevent.content.ChessMovedEventContent;
import org.universe912.demo.match.gameevent.content.GameEndedEventContent;
import org.universe912.demo.match.gameevent.content.SideSwitchEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventType;
import org.universe912.demo.match.user.User;

import java.util.List;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public record GameSave(
    String name,
    List<SavedEvent> events
) {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    public record SavedEvent(
        long seq,
        GameEventType type,
        JsonNode content
    ) {
        static SavedEvent from(GameEvent event) {
            return new SavedEvent(
                event.getSeq(),
                event.eventType(),
                JSON.valueToTree(event.content())
            );
        }

        GameEvent restore(Game game) {
            return switch (type) {
                case GAME_STARTED ->
                    new GameStartedEvent(game, seq);

                case CHESS_MOVED -> {
                    var c = JSON.treeToValue(
                        content, ChessMovedEventContent.class
                    );

                    yield new ChessMovedEvent(
                        game, seq, c.displacement()
                    );
                }

                case CHESS_DIED -> {
                    var c = JSON.treeToValue(
                        content, ChessDiedEventContent.class
                    );

                    yield new ChessDiedEvent(
                        game, seq,
                        c.position(), c.pieceType(), c.side()
                    );
                }

                case SIDE_SWITCHED -> {
                    var c = JSON.treeToValue(
                        content, SideSwitchEventContent.class
                    );

                    yield new SideSwitchEvent(
                        game, seq, c.fromSide()
                    );
                }

                case GAME_ENDED -> {
                    var c = JSON.treeToValue(
                        content, GameEndedEventContent.class
                    );

                    yield new GameEndedEvent(
                        game, seq, c.winSide()
                    );
                }
            };
        }
    }

    public static String exportToString(SessionFactory sf, Game game) {
        var events = Arrays.stream(
            GameEvent.loadsEventFromDataBase(sf, game.getId())
        )
        .map(SavedEvent::from)
        .toList();

        GameSave save = new GameSave(game.getName(), events);

        String stringifiedJson = JSON.writeValueAsString(save);

        String b64 = Base64.getEncoder().encodeToString(stringifiedJson.getBytes(StandardCharsets.UTF_8));

        return b64;
    }

    public Game importFromString(SessionFactory sf, User user, String b64) {
        String decodedString = new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8);

        return sf.fromTransaction(session -> {
            Game game = new Game(user, name);

            session.persist(game);

            GameEvent[] restored = restoreEvents(game);

            for (GameEvent event: restored) {
                session.persist(event);
            }

            return game;
        });
    }

    GameEvent[] restoreEvents(Game game) {
        GameEvent[] result = new GameEvent[events.size()];

        for (int i = 0; i < result.length; i++) {
            SavedEvent savedEvent = events.get(i);

            result[i] = savedEvent.restore(game);
        }
        
        return result;
    }

    boolean isValid(GameEvent[] gameEvents) {
        int cursor1 = 0;

        while (cursor1 < gameEvents.length) {
            GameEvent gameEvent = gameEvents[cursor1];

            if (cursor1 == 0 && !(gameEvent instanceof GameStartedEvent)) {
                throw new IllegalArgumentException("Not Started with GameStartedEvent");
            }

            if (gameEvent instanceof ChessDiedEvent) {
                if (cursor1 + 2 >= gameEvents.length) {
                    throw new IllegalArgumentException("Broken save");
                }
                if (
                    gameEvents[cursor1 + 1] instanceof ChessMovedEvent ||
                    gameEvents[cursor1 + 2] instanceof SideSwitchEvent
                ) {} else {
                    throw new IllegalArgumentException("Broken save");
                };
            }

            if (gameEvent instanceof ChessMovedEvent) {
                if (
                    cursor1 + 1 >= gameEvents.length
                ) {
                    throw new IllegalArgumentException("Broken save");
                }

                if (
                    gameEvents[cursor1 + 1] instanceof SideSwitchEvent
                ) {} else {
                    throw new IllegalArgumentException("Broken save");
                }
            }

            if (gameEvent instanceof SideSwitchEvent) {
                if (gameEvent instanceof SideSwitchEvent) {
                    throw new IllegalArgumentException("Broken save");
                }
            }

            if (cursor1 == gameEvents.length-1 && !(gameEvent instanceof GameEndedEvent)) {
                throw new IllegalArgumentException("Not Ended with GameEndedEvent");
            }
        }

        return true;
    }

}