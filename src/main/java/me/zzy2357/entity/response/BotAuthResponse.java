package me.zzy2357.entity.response;

import me.zzy2357.entity.User;

import java.io.Serial;

public class BotAuthResponse extends Response {
    @Serial
    private static final long serialVersionUID = 2012L;

    public BotAuthResponse() { super(); }

    public void setSuccess(boolean success) { setContent("success", success); }
    public boolean isSuccess() { return (boolean) getContent("success"); }

    public void setError(String error) { setContent("error", error); }
    public String getError() { return (String) getContent("error"); }

    public void setUser(User user) { setContent("user", user); }
    public User getUser() { return (User) getContent("user"); }

    public void setBotName(String botName) { setContent("bot_name", botName); }
    public String getBotName() { return (String) getContent("bot_name"); }
}
