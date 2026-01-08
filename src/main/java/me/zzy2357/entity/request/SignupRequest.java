package me.zzy2357.entity.request;

import java.util.HashMap;

public class SignupRequest extends Request {
    private HashMap<String, String> content = new HashMap<>();
    public SignupRequest() {
        super();
    }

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
