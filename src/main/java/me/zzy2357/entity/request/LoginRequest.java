package me.zzy2357.entity.request;

import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class LoginRequest extends Request {
    private HashMap<String, String> content = new HashMap<>();

    public String getUsername() {
        return this.content.get("username");
    }

    public String getPasswordHash() {
        return this.content.get("password_hash");
    }

    public void setUsername(String username) {
        this.setContent("username", username);
    }

    public void setPasswordHash(String passwordHash) {
        this.setContent("password_hash", passwordHash);
    }
}
