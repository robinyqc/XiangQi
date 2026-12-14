package org.universe912.demo.match;

import org.hibernate.SessionFactory;
import org.universe912.demo.board.Check;
import org.universe912.demo.board.CheckSignal;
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
import java.util.Objects;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public record GameSave(
    String name,
    List<SavedEvent> events
) {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                    DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .build();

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

    public static Game importFromString(SessionFactory sf, User user, String b64) {
        if (b64 == null || b64.isBlank()) throw new IllegalArgumentException("Missing save code");
        String decodedString = new String(Base64.getDecoder().decode(b64.strip()), StandardCharsets.UTF_8);
        GameSave save;
        try {
            save = JSON.readValue(decodedString, GameSave.class);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Invalid save data", e);
        }
        if (save == null || save.name == null || save.events == null || save.events.isEmpty()) {
            throw new IllegalArgumentException("Missing game data");
        }

        return sf.fromTransaction(session -> {
            Game game = new Game(user, save.name);

            session.persist(game);

            GameEvent[] restored = save.restoreEvents(game);
            if (!save.isValid(restored)) throw new IllegalArgumentException("Broken save");
            game.setFinished(restored[restored.length - 1] instanceof GameEndedEvent);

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
            if (savedEvent == null || savedEvent.seq() != i || savedEvent.type() == null
                    || savedEvent.content() == null || !savedEvent.content().isObject()) {
                throw new IllegalArgumentException("Invalid event at " + i);
            }

            try {
                result[i] = savedEvent.restore(game);
            } catch (JacksonException e) {
                throw new IllegalArgumentException("Invalid event at " + i, e);
            }
        }
        
        return result;
    }

    boolean isValid(GameEvent[] gameEvents) {
        var board = GameStartedEvent.initialBoard();
        int cursor1 = 0;

        while (cursor1 < gameEvents.length) {
            GameEvent gameEvent = gameEvents[cursor1];

            if ((cursor1 == 0) != (gameEvent instanceof GameStartedEvent)) {
                return false;
            }

            if (gameEvent instanceof ChessDiedEvent) {
                if (cursor1 + 2 >= gameEvents.length
                        || !(gameEvents[cursor1 + 1] instanceof ChessMovedEvent)
                        || !(gameEvents[cursor1 + 2] instanceof SideSwitchEvent)) {
                    return false;
                }
            }

            if (gameEvent instanceof ChessMovedEvent move) {
                if (cursor1 + 1 >= gameEvents.length
                        || !(gameEvents[cursor1 + 1] instanceof SideSwitchEvent)
                        || Check.checkMove(board, move.move()) != CheckSignal.ACCEPTED) {
                    return false;
                }

                // 校验吃子时保留目标棋子，走棋后再覆盖它。
                var target = move.move().target();
                var captured = board.pieceAt(target)
                        .map(piece -> new ChessDiedEventContent(target, piece.pieceType(), piece.pieceSide()))
                        .orElse(null);
                var recorded = gameEvents[cursor1 - 1] instanceof ChessDiedEvent death ? death.content() : null;
                if (!Objects.equals(captured, recorded)) return false;
                move.run(board);
            }

            if (gameEvent instanceof SideSwitchEvent turn) {
                if (!(gameEvents[cursor1 - 1] instanceof ChessMovedEvent)
                        || turn.content().fromSide() != board.currentSide) {
                    return false;
                }
                turn.run(board);
            }

            if (gameEvent instanceof GameEndedEvent && cursor1 != gameEvents.length - 1) {
                return false;
            }
            cursor1++;
        }

        return gameEvents.length > 0;
    }

}
