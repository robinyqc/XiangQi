package org.universe912.demo.ui;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;

import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.content.GameEndedEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;

// TODO: SaveInfo
public class SaveInfo {
    private String name;
    private long id;
    private LocalDateTime time;

    private long moves;
    private GameEndedEventContent result;

    private Game game;

    public SaveInfo(String name, long id, LocalDateTime time, Game game) {
        this.name = name;
        this.id = id;
        this.time = time;
        this.game = game;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void updateGameName(String name) {
        game.setName(name);
        game.update(XiangQiApplication.sf);
    }

    public void removeGame() {
        game.delete(XiangQiApplication.sf);
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setTime(LocalDateTime time) {
        this.time = time;
    }

    public String getName() {
        return name;
    }

    public long getId() {
        return id;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public static SaveInfo fromGame(Game game) {
        return new SaveInfo(
            game.getName(),
            game.getId(),
            LocalDateTime.ofInstant(Instant.ofEpochMilli(game.getUpdatedAt()), ZoneId.systemDefault()),
            game
        );
    }

    public static SaveInfo[] batchFromGame(Game[] games) {
        return Arrays.stream(games)
                     .map(SaveInfo::fromGame)
                     .toArray(SaveInfo[]::new);
    }

    public String getProgressString() {
        String round = "第 " + (moves / 2 + 1) + " 回合   ";
        if (!game.isFinished()) {
            return round + (moves % 2 == 0 ? "红方行棋" : "黑方行棋");
        }
        if (result == null) return round + "已结束";
        return round + switch (result.winSide()) {
            case RED -> "红方胜";
            case BLACK -> "黑方胜";
            case null -> "和棋";
        };
    }

    public static SaveInfo[] listForUser(long userId) {
        SaveInfo[] saves = batchFromGame(Game.listGames(XiangQiApplication.sf, userId));
        for (SaveInfo save : saves) {
            var events = GameEvent.loadsEventFromDataBase(XiangQiApplication.sf, save.id);
            for (GameEvent event : events) {
                if (event instanceof ChessMovedEvent) {
                    save.moves++;
                } else if (event instanceof GameEndedEvent end) {
                    save.result = end.content();
                }
            }
        }
        return saves;
    }
}
