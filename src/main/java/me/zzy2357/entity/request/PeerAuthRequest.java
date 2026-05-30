package me.zzy2357.entity.request;

import java.io.Serial;

public class PeerAuthRequest extends Request {
    @Serial
    private static final long serialVersionUID = 2100L;

    public PeerAuthRequest() { super(); }

    public void setServerPort(int port) { setContent("server_port", port); }
    public int getServerPort() { return (int) getContent("server_port"); }

    public void setServerHost(String host) { setContent("server_host", host); }
    public String getServerHost() { return (String) getContent("server_host"); }
}
