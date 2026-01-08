package me.zzy2357.entity.response;

public class MessageResponse extends Response {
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
