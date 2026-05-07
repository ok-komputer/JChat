package me.zzy2357.entity.request;

public class LoginRequest extends Request {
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
