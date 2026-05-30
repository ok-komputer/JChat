package me.zzy2357.server;

import me.zzy2357.entity.Channel;
import me.zzy2357.entity.Message;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {
    private static Server instance;
    public final ServerSocket socket;
    public final List<ConnectionThread> connectionPool = new CopyOnWriteArrayList<>();
    private final int port;
    private volatile boolean stopped = false;

    public final Set<String> bannedUsers = ConcurrentHashMap.newKeySet();
    public final Map<String, Long> mutedUntil = new ConcurrentHashMap<>();
    public final Map<String, ConnectionThread> onlineUsers = new ConcurrentHashMap<>();
    public final Map<String, Channel> channels = new ConcurrentHashMap<>();
    public final Map<String, PeerConnection> peers = new ConcurrentHashMap<>();

    private String serverName;

    public String getServerName() { return serverName; }
    public int getLocalPort() { return port; }

    public Server(int port) throws SQLException {
        this.port = port;
        this.serverName = "JChat-" + port;
        new Jdbc("jdbc:sqlite:data.db");
        instance = this;
        for (Channel ch : Jdbc.getInstance().loadChannels()) {
            channels.put(ch.getName(), ch);
            System.out.println("[JChat] Loaded channel: " + ch.getName());
        }
        try {
            socket = new ServerSocket(port);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static Server getInstance() { return instance; }

    public void broadcast(Message message) throws IOException, SQLException {
        broadcastToLocal(message);
        forwardToPeers(message);
        Jdbc.getInstance().createMessage(message);
    }

    public void broadcastToLocal(Message message) throws IOException {
        for (ConnectionThread ct : connectionPool) {
            if (ct.verified) {
                try { ct.out.writeObject(message); } catch (IOException ignored) {}
            }
        }
    }

    public void broadcastFromPeer(Message message) throws IOException, SQLException {
        broadcastToLocal(message);
        Jdbc.getInstance().createMessage(message);
    }

    public void forwardToPeers(Message message) {
        for (PeerConnection peer : peers.values()) {
            try { peer.forwardMessage(message); } catch (IOException ignored) {}
        }
        for (ConnectionThread ct : connectionPool) {
            if (ct.isPeer && ct.verified) {
                try { ct.out.writeObject(message); } catch (IOException ignored) {}
            }
        }
    }

    public void acceptPeerConnection(ConnectionThread ct) {
        ct.verified = true;
        ct.setUsername("peer");
    }

    public void addPeer(PeerConnection peer) {
        peers.put(peer.getPeerId(), peer);
        System.out.println("[Federation] Peer added: " + peer.getPeerId());
    }

    public void removePeer(PeerConnection peer) {
        peers.remove(peer.getPeerId());
        System.out.println("[Federation] Peer removed: " + peer.getPeerId());
    }

    public Set<String> getPeerIds() {
        return peers.keySet();
    }

    public void broadcastToUser(String username, Message message) throws IOException, SQLException {
        message.setRecipient(username);
        ConnectionThread target = onlineUsers.get(username);
        if (target != null && target.verified) {
            target.out.writeObject(message);
        }
        Jdbc.getInstance().createMessage(message);
    }

    public void broadcastToChannel(String channelName, Message message) throws IOException, SQLException {
        Channel channel = channels.get(channelName);
        if (channel == null) return;
        for (ConnectionThread ct : connectionPool) {
            if (ct.verified && ct.username != null && channel.hasMember(ct.username)) {
                try { ct.out.writeObject(message); } catch (IOException ignored) {}
            }
        }
        Jdbc.getInstance().createMessage(message);
    }

    public void broadcastSystem(String content) throws IOException, SQLException {
        Message sysMsg = new Message("SYSTEM", content);
        broadcast(sysMsg);
    }

    public boolean isBanned(String username) {
        return bannedUsers.contains(username);
    }

    public void kickUser(String username) {
        ConnectionThread target = onlineUsers.get(username);
        if (target != null) {
            target.verified = false;
            target.forceClose();
        }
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
