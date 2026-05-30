package me.zzy2357.server;

import me.zzy2357.entity.Message;
import me.zzy2357.entity.request.PeerAuthRequest;
import me.zzy2357.entity.response.PeerAuthResponse;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;

public class PeerConnection extends Thread {
    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;
    private final String peerHost;
    private final int peerPort;
    private volatile boolean running = true;

    public PeerConnection(Socket socket, String host, int port) throws IOException {
        this.socket = socket;
        this.peerHost = host;
        this.peerPort = port;
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.in = new ObjectInputStream(socket.getInputStream());
        setDaemon(true);
    }

    public String getPeerId() {
        return peerHost + ":" + peerPort;
    }

    public void forwardMessage(Message message) throws IOException {
        if (out != null && running) {
            out.writeObject(message);
        }
    }

    @Override
    public void run() {
        Server server = Server.getInstance();
        System.out.println("[Federation] Peer connected: " + peerHost + ":" + peerPort);
        try { server.broadcastSystem("Peer server connected: " + getPeerId()); } catch (Exception ignored) {}

        while (running && !interrupted()) {
            try {
                Object obj = in.readObject();
                if (obj instanceof Message msg) {
                    server.broadcastFromPeer(msg);
                }
            } catch (IOException | ClassNotFoundException | SQLException e) {
                System.out.println("[Federation] Peer disconnected: " + getPeerId());
                break;
            }
        }

        cleanup(server);
    }

    private void cleanup(Server server) {
        running = false;
        server.peers.remove(getPeerId());
        try { socket.close(); } catch (IOException ignored) {}
        try { server.broadcastSystem("Peer server disconnected: " + getPeerId()); } catch (Exception ignored) {}
    }

    public void shutdown() {
        running = false;
        try { socket.close(); } catch (IOException ignored) {}
    }

    public static PeerConnection connectTo(Server server, String host, int port) throws IOException, ClassNotFoundException {
        Socket socket = new Socket(host, port);
        PeerConnection peer = new PeerConnection(socket, host, port);

        PeerAuthRequest auth = new PeerAuthRequest();
        auth.setServerHost(server.socket.getInetAddress().getHostAddress());
        auth.setServerPort(server.socket.getLocalPort());
        peer.out.writeObject(auth);

        PeerAuthResponse response = (PeerAuthResponse) peer.in.readObject();
        if (!response.isSuccess()) {
            peer.shutdown();
            throw new IOException("Peer rejected: " + response.getError());
        }

        server.peers.put(peer.getPeerId(), peer);
        peer.start();
        return peer;
    }

    public static void acceptPeer(Socket clientSocket) throws IOException, ClassNotFoundException {
        ObjectOutputStream out = new ObjectOutputStream(clientSocket.getOutputStream());
        ObjectInputStream in = new ObjectInputStream(clientSocket.getInputStream());

        PeerAuthRequest auth = (PeerAuthRequest) in.readObject();
        PeerAuthResponse response = new PeerAuthResponse();
        response.setSuccess(true);
        out.writeObject(response);

        PeerConnection peer = new PeerConnection(clientSocket,
                auth.getServerHost(), auth.getServerPort());
        Server.getInstance().peers.put(peer.getPeerId(), peer);
        peer.start();
    }
}
