package me.zzy2357.entity.request;

import java.io.Serial;

public class SignupRequest extends Request {
    @Serial
    private static final long serialVersionUID = 2002L;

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
