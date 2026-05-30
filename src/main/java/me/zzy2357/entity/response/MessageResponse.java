package me.zzy2357.entity.response;

import java.io.Serial;

public class MessageResponse extends Response {
    @Serial
    private static final long serialVersionUID = 3004L;

    public MessageResponse() {
        super();
    }

    public void setSuccess(boolean success) {
        setContent("success", success);
    }

    public boolean isSuccess() {
        return (boolean) getContent("success");
    }

    public String getError() {
        return (String) getContent("error");
    }

    public void setError(String error) {
        setContent("error", error);
    }
}
