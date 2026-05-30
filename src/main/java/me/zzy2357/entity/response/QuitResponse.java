package me.zzy2357.entity.response;

import java.io.Serial;

public class QuitResponse extends Response {
    @Serial
    private static final long serialVersionUID = 3003L;

    public QuitResponse() {
        super();
    }

    public void setSuccess(boolean success) {
        this.setContent("success", success);
    }

    public boolean isSuccess() {
        return (boolean) this.getContent("success");
    }

    public void setError(String error) {
        this.setContent("error", error);
    }

    public String getError() {
        return (String) this.getContent("error");
    }
}
