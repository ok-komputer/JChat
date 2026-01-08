package me.zzy2357.server;

import me.zzy2357.entity.Message;

import java.io.*;
import java.net.Socket;
import java.sql.SQLException;
import java.util.UUID;

public class ConnectionThread extends Thread {
    private final Socket socket;
    private final Controller controller;
    public final ObjectOutputStream out;
    public final ObjectInputStream in;
    public boolean verified = false;

    public ConnectionThread(Socket socket) throws IOException {
        this.socket = socket;
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.in = new ObjectInputStream(socket.getInputStream());
        this.controller = new Controller(this);
    }

    @Override
    public void run() {
        while (!interrupted()) {
            try {
                this.out.writeObject(this.controller.handleInput(this.in.readObject()));
            } catch (IOException | ClassNotFoundException | SQLException e) {
                throw new RuntimeException(e);
            }
        }

        // 被停止，关闭 socket，从连接池移除
        try {
            socket.close();
            Server.getInstance().connectionPool.remove(this);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
