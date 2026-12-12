package org.universe912.demo;

import java.time.LocalDateTime;

// TODO: SaveInfo
public class SaveInfo {
    private String name;
    private int id;
    private LocalDateTime time;
    
    public SaveInfo(String name, int id, LocalDateTime time) {
        this.name = name;
        this.id = id;
        this.time = time;
    }
    public void setName(String name) {
        this.name = name;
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
    public int getId() {
        return id;
    }
    public LocalDateTime getTime() {
        return time;
    }
}
