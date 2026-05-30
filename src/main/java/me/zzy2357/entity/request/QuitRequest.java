package me.zzy2357.entity.request;

import java.io.Serial;

public class QuitRequest extends Request {
    @Serial
    private static final long serialVersionUID = 2003L;

    public QuitRequest() {
        super();
    }

    public void setUsername(String username) {
        this.setContent("username", username);
    }

    public String getUsername() {
        return (String) this.getContent("username");
    }
}
