package me.zzy2357.entity.response;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;

public class Response implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private HashMap<String, Object> content = new HashMap<>();

    public void setContent(String key, Object value) {
        this.content.put(key, value);
    }

    public Object getContent(String key) {
        return this.content.get(key);
    }
}
