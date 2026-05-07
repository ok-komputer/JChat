package me.zzy2357.entity;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

public class Message implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public String username;
    public String content;
    public LocalDateTime time;

    public Message(String username, String content) {
        this.username = username;
        this.content = content;
        this.time = LocalDateTime.now();
    }

    public Message(String username, String content, LocalDateTime time) {
        this.username = username;
        this.content = content;
        this.time = time;
    }
}
