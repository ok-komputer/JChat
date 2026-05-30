package me.zzy2357.server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;

public class ConnectionThread extends Thread {
    private final Socket socket;
    private final Controller controller;
    public final ObjectOutputStream out;
    public final ObjectInputStream in;
    public volatile boolean verified = false;
    public volatile String username = null;
    public volatile boolean isPeer = false;
    public volatile String peerId = null;

    public ConnectionThread(Socket socket) throws IOException {
        this.socket = socket;
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.in = new ObjectInputStream(socket.getInputStream());
        this.controller = new Controller(this);
    }

    public void setUsername(String username) {
        this.username = username;
        Server.getInstance().onlineUsers.put(username, this);
    }

    public void forceClose() {
        try { socket.close(); } catch (IOException ignored) {}
        interrupt();
    }

    @Override
    public void run() {
        while (!interrupted()) {
            try {
                this.controller.handleInput(this.in.readObject());
            } catch (IOException e) {
                System.out.println("Connection lost: " + e.getMessage());
                break;
            } catch (ClassNotFoundException e) {
                System.out.println("Unknown object received: " + e.getMessage());
                break;
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
                break;
            }
        }

        cleanup();
    }

    private void cleanup() {
        if (username != null) {
            Server.getInstance().onlineUsers.remove(username);
            try { Server.getInstance().broadcastSystem(username + " left"); } catch (Exception ignored) {}
        }
        try { socket.close(); } catch (IOException e) {}
        Server.getInstance().connectionPool.remove(this);
    }
}
