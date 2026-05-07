package me.zzy2357.server;

import me.zzy2357.entity.Message;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {
    private static Server instance;
    public final ServerSocket socket;
    public final List<ConnectionThread> connectionPool = new CopyOnWriteArrayList<>();
    private final int port;
    private volatile boolean stopped = false;

    public Server(int port) throws SQLException {
        this.port = port;
        new Jdbc("jdbc:sqlite:data.db");
        instance = this;
        try {
            socket = new ServerSocket(port);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static Server getInstance() {
        return instance;
    }

    public void broadcast(Message message) throws IOException, SQLException {
        for (ConnectionThread connectionThread : connectionPool) {
            connectionThread.out.writeObject(message);
        }
        Jdbc.getInstance().createMessage(message);
    }

    public void start() throws IOException {
        System.out.println("Server running at " + socket.getInetAddress() + ":" + port);
        while (!stopped) {
            try {
                Socket clientSocket = socket.accept();
                System.out.println("New connection from " + clientSocket.getInetAddress());
                ConnectionThread connectionThread = new ConnectionThread(clientSocket);
                connectionThread.start();
                connectionPool.add(connectionThread);
            } catch (IOException e) {
                if (!stopped) {
                    System.out.println("Accept failed: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        stopped = true;
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Error closing server socket: " + e.getMessage());
        }
    }
}
