package me.zzy2357.entity.request;

import java.io.Serial;

public class LoginRequest extends Request {
    @Serial
    private static final long serialVersionUID = 2001L;

    public String getUsername() {
        return (String) this.getContent("username");
    }

    public String getPasswordHash() {
        return (String) this.getContent("password_hash");
    }

    public void setUsername(String username) {
        this.setContent("username", username);
    }

    public void setPasswordHash(String passwordHash) {
        this.setContent("password_hash", passwordHash);
    }
}
