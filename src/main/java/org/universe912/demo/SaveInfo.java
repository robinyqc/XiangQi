package org.universe912.demo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import org.universe912.demo.match.Game;

// TODO: SaveInfo
public class SaveInfo {
    private String name;
    private long id;
    private LocalDateTime time;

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
}
