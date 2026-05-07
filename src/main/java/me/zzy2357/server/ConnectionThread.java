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
                Object result = this.controller.handleInput(this.in.readObject());
                if (result != null) {
                    this.out.writeObject(result);
                }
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

        // 连接结束，关闭 socket，从连接池移除
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Error closing socket: " + e.getMessage());
        }
        Server.getInstance().connectionPool.remove(this);
    }
}
