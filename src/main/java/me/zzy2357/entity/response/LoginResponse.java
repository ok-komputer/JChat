package me.zzy2357.entity.response;

import me.zzy2357.entity.User;

import java.io.Serial;

public class LoginResponse extends Response {
    @Serial
    private static final long serialVersionUID = 3001L;

    public LoginResponse() {
        super();
    }

    public void setSuccess(boolean success) {
        this.setContent("success", success);
    }

    public boolean isSuccess() {
        return (boolean) this.getContent("success");
    }

    public void setUser(User user) {
        this.setContent("user", user);
    }

    public User getUser() {
        return (User) this.getContent("user");
    }

    public void setError(String error) {
        this.setContent("error", error);
    }

    public String getError() {
        return (String) this.getContent("error");
    }
}
