package me.zzy2357.entity.request;

import java.io.Serial;

public class BotAuthRequest extends Request {
    @Serial
    private static final long serialVersionUID = 2011L;

    public BotAuthRequest() { super(); }

    public void setBotName(String botName) { setContent("bot_name", botName); }
    public String getBotName() { return (String) getContent("bot_name"); }

    public void setApiToken(String apiToken) { setContent("api_token", apiToken); }
    public String getApiToken() { return (String) getContent("api_token"); }
}
