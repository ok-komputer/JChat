package me.zzy2357.entity.request;

public class QuitRequest extends Request {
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
