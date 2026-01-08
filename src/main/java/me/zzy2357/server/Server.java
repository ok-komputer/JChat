package me.zzy2357.server;

import me.zzy2357.entity.Message;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.ArrayList;

public class Server {
    private static Server instance;
    public final ServerSocket socket;
    public final ArrayList<ConnectionThread> connectionPool = new ArrayList<>();
    private final int port;
    private boolean stopped = false;

    public Server(int port) throws SQLException {
        this.port = port;
        new Jdbc("jdbc:sqlite:resource:data.db");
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
            Socket clientSocket = socket.accept();
            System.out.println("New connection from " + clientSocket.getInetAddress());
            ConnectionThread connectionThread = new ConnectionThread(clientSocket);
            connectionThread.start();
            connectionPool.add(connectionThread);
        }
    }

    public void stop() {
        stopped = true;
    }

}
