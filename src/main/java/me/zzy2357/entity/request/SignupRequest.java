package me.zzy2357.entity.request;

public class SignupRequest extends Request {
    public void setUsername(String username) {
        setContent("username", username);
    }
    public String getUsername() {
        return (String) getContent("username");
    }

    public void setPasswordHash(String password) {
        setContent("password_hash", password);
    }
    public String getPasswordHash() {
        return (String) getContent("password_hash");
    }
}
