package me.zzy2357.entity.response;

import java.io.Serializable;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class Response implements Serializable {
    private HashMap<String, Object> content = new HashMap<>();

    public void setContent(String key, Object value) {
        this.content.put(key, value);
    }

    public Object getContent(String key) {
        return this.content.get(key);
    }
}
