package me.zzy2357.server;

import me.zzy2357.entity.User;
import me.zzy2357.entity.Channel;
import me.zzy2357.entity.FileAttachment;
import me.zzy2357.entity.Message;
import me.zzy2357.entity.request.*;
import me.zzy2357.entity.response.*;
import me.zzy2357.util.HashUtil;

import java.io.IOException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class Controller {
    private final ConnectionThread connectionThread;

    public Controller(ConnectionThread connectionThread) { this.connectionThread = connectionThread; }

    private static final int USERNAME_MIN = 3, USERNAME_MAX = 30, PASSWORD_MIN = 6;

    private String validateUsername(String u) {
        if (u == null || u.isBlank()) return "Username cannot be empty";
        if (u.length() < USERNAME_MIN || u.length() > USERNAME_MAX) return "Username must be 3-30 chars";
        if (!u.matches("[a-zA-Z0-9_]+")) return "Only letters, numbers, underscores";
        return null;
    }

    private String validatePasswordHash(String h) {
        if (h == null || h.isBlank()) return "Password cannot be empty";
        return null;
    }

    private static String generateSalt() {
        SecureRandom r = new SecureRandom();
        byte[] salt = new byte[16]; r.nextBytes(salt);
        StringBuilder sb = new StringBuilder();
        for (byte b : salt) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String saltedHash(String clientHash, String salt) { return HashUtil.sha256(salt + clientHash); }

    private boolean verifySaltedHash(String clientHash, String salt, String storedHash) { return saltedHash(clientHash, salt).equals(storedHash); }

    // ── Auth handlers ───────────────────────────────────────────

    public LoginResponse loginControl(LoginRequest request) throws SQLException {
        LoginResponse r = new LoginResponse();
        String ve = validateUsername(request.getUsername());
        if (ve != null) { r.setSuccess(false); r.setError(ve); return r; }
        ve = validatePasswordHash(request.getPasswordHash());
        if (ve != null) { r.setSuccess(false); r.setError(ve); return r; }

        User user = Jdbc.getInstance().getUser(request.getUsername());
        if (user == null) { r.setSuccess(false); r.setError("User not found"); }
        else if (Server.getInstance().isBanned(user.getUsername())) { r.setSuccess(false); r.setError("You are banned"); }
        else if (!verifySaltedHash(request.getPasswordHash(), user.getPasswordSalt(), user.getPasswordHash())) { r.setSuccess(false); r.setError("Wrong password"); }
        else if (Server.getInstance().onlineUsers.containsKey(user.getUsername())) { r.setSuccess(false); r.setError("Already logged in"); }
        else { this.connectionThread.verified = true; this.connectionThread.setUsername(user.getUsername()); r.setSuccess(true); r.setUser(user); }
        return r;
    }

    public SignupResponse signupControl(SignupRequest request) throws SQLException {
        SignupResponse r = new SignupResponse();
        String ve = validateUsername(request.getUsername());
        if (ve != null) { r.setSuccess(false); r.setError(ve); return r; }
        ve = validatePasswordHash(request.getPasswordHash());
        if (ve != null) { r.setSuccess(false); r.setError(ve); return r; }
        if (Jdbc.getInstance().getUser(request.getUsername()) != null) { r.setSuccess(false); r.setError("Username exists"); return r; }
        String salt = generateSalt();
        String hash = saltedHash(request.getPasswordHash(), salt);
        User user = new User(request.getUsername(), hash, salt);
        Jdbc.getInstance().createUser(user);
        this.connectionThread.verified = true; this.connectionThread.setUsername(user.getUsername());
        r.setSuccess(true); r.setUser(user);
        return r;
    }

    public QuitResponse quitControl(QuitRequest request) {
        QuitResponse r = new QuitResponse();
        this.connectionThread.verified = false;
        this.connectionThread.interrupt();
        r.setSuccess(true);
        return r;
    }

    // ── Main dispatcher ────────────────────────────────────────

    public void handleInput(Object input) throws IOException, SQLException {
        if (input instanceof LoginRequest) {
            LoginResponse r = loginControl((LoginRequest) input);
            this.connectionThread.out.writeObject(r);
            if (r.isSuccess()) { sendHistoryMessages(); sendOnlineUserList(); Server.getInstance().broadcastSystem(r.getUser().getUsername() + " joined"); }
        } else if (input instanceof SignupRequest signupRequest) {
            SignupResponse r = signupControl(signupRequest);
            this.connectionThread.out.writeObject(r);
            if (r.isSuccess()) { sendHistoryMessages(); sendOnlineUserList(); Server.getInstance().broadcastSystem(r.getUser().getUsername() + " joined"); }
        } else if (input instanceof QuitRequest) {
            this.connectionThread.out.writeObject(quitControl((QuitRequest) input));
        } else if (input instanceof BotAuthRequest) {
            handleBotAuth((BotAuthRequest) input);
        } else if (input instanceof PeerAuthRequest) {
            handlePeerAuth((PeerAuthRequest) input);
        } else if (input instanceof Message) {
            handleMessage((Message) input);
        } else {
            this.connectionThread.out.writeObject("Unknown input");
        }
    }

    private void sendHistoryMessages() throws IOException, SQLException {
        for (Message m : Jdbc.getInstance().getLastMessages(50, connectionThread.username))
            this.connectionThread.out.writeObject(m);
    }

    private void sendOnlineUserList() throws IOException {
        for (String u : Server.getInstance().onlineUsers.keySet())
            this.connectionThread.out.writeObject(new Message("SYSTEM", u + " joined"));
    }

    // ── Message handling with impersonation protection ──────────

    public void handleMessage(Message message) throws IOException, SQLException {
        MessageResponse r = new MessageResponse();
        if (!this.connectionThread.verified) { r.setSuccess(false); r.setError("Not logged in"); this.connectionThread.out.writeObject(r); return; }

        String sender = this.connectionThread.username;
        FileAttachment oldAtt = message.getFileAttachment();
        message = new Message(sender, message.getContent(), message.getTime());
        if (oldAtt != null) message.setFileAttachment(oldAtt);

        Long mut = Server.getInstance().mutedUntil.get(sender);
        if (mut != null && System.currentTimeMillis() < mut) {
            r.setSuccess(false); r.setError("Muted for " + ((mut - System.currentTimeMillis()) / 60000 + 1) + "m"); this.connectionThread.out.writeObject(r); return;
        }

        if (message.hasFile() && message.getFileAttachment().getData() != null && message.getFileAttachment().getData().length > 10 * 1024 * 1024) {
            r.setSuccess(false); r.setError("File too large (max 10MB)"); this.connectionThread.out.writeObject(r); return;
        }

        String c = message.getContent();

        if (this.connectionThread.isPeer) {
            Server.getInstance().broadcastFromPeer(message);
            r.setSuccess(true); this.connectionThread.out.writeObject(r);
            return;
        }

        if (c != null && c.startsWith("/")) { handleCommand(message, r); return; }

        Server.getInstance().broadcast(message);
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    // ── Command dispatcher ──────────────────────────────────────

    private void handleCommand(Message msg, MessageResponse r) throws IOException, SQLException {
        String c = msg.getContent().trim(); String[] p = c.split("\\s+");
        if (p.length == 0) return;
        String sender = this.connectionThread.username;
        User.UserRole senderRole = getSenderRole(sender);
        switch (p[0]) {
            case "/kick" -> handleKick(p, sender, senderRole, r);
            case "/ban" -> handleBan(p, sender, senderRole, r);
            case "/unban" -> handleUnban(p, sender, senderRole, r);
            case "/mute" -> handleMute(p, sender, senderRole, r);
            case "/unmute" -> handleUnmute(p, sender, senderRole, r);
            case "/role" -> handleRole(p, sender, senderRole, r);
            case "/bot" -> handleBotCommand(p, sender, r);
            case "/private", "/msg" -> handlePrivate(p, sender, r);
            case "/join" -> handleChannelJoin(p, sender, r);
            case "/leave" -> handleChannelLeave(p, sender, r);
            case "/create" -> handleChannelCreate(p, sender, r);
            case "/channel" -> handleChannelMessage(p, sender, r);
            case "/help" -> handleHelp(r);
            case "/federate" -> handleFederate(p, sender, r);
            case "/peers" -> handlePeers(r);
            default -> { r.setSuccess(true); Server.getInstance().broadcast(msg); this.connectionThread.out.writeObject(r); }
        }
    }

    private User.UserRole getSenderRole(String u) throws SQLException { User us = Jdbc.getInstance().getUser(u); return us != null ? us.getRole() : User.UserRole.USER; }

    private boolean canActOn(User.UserRole sr, String target) throws SQLException {
        User tu = Jdbc.getInstance().getUser(target);
        return tu == null || sr.ordinal() > tu.getRole().ordinal();
    }

    private void sendErr(MessageResponse r, String e) throws IOException { r.setSuccess(false); r.setError(e); this.connectionThread.out.writeObject(r); }

    // ── Admin handlers ──────────────────────────────────────────

    private void handleKick(String[] p, String s, User.UserRole sr, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /kick <user>"); return; }
        String t = p[1]; if (t.equals(s)) { sendErr(r, "Cannot kick yourself"); return; }
        if (sr.ordinal() < User.UserRole.MODERATOR.ordinal()) { sendErr(r, "Permission denied"); return; }
        if (!canActOn(sr, t)) { sendErr(r, "Cannot act on equal/higher role"); return; }
        if (!Server.getInstance().onlineUsers.containsKey(t)) { sendErr(r, "User not online"); return; }
        Server.getInstance().kickUser(t);
        Server.getInstance().broadcastSystem(s + " kicked " + t);
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleBan(String[] p, String s, User.UserRole sr, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /ban <user>"); return; }
        String t = p[1]; if (t.equals(s)) { sendErr(r, "Cannot ban yourself"); return; }
        if (sr.ordinal() < User.UserRole.MODERATOR.ordinal()) { sendErr(r, "Permission denied"); return; }
        if (!canActOn(sr, t)) { sendErr(r, "Cannot act on equal/higher role"); return; }
        Server.getInstance().bannedUsers.add(t);
        if (Server.getInstance().onlineUsers.containsKey(t)) Server.getInstance().kickUser(t);
        Server.getInstance().broadcastSystem(s + " banned " + t);
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleUnban(String[] p, String s, User.UserRole sr, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /unban <user>"); return; }
        if (sr.ordinal() < User.UserRole.MODERATOR.ordinal()) { sendErr(r, "Permission denied"); return; }
        if (!canActOn(sr, p[1])) { sendErr(r, "Cannot act on equal/higher role"); return; }
        Server.getInstance().bannedUsers.remove(p[1]);
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleMute(String[] p, String s, User.UserRole sr, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /mute <user> [min]"); return; }
        String t = p[1]; if (t.equals(s)) { sendErr(r, "Cannot mute yourself"); return; }
        if (sr.ordinal() < User.UserRole.MODERATOR.ordinal()) { sendErr(r, "Permission denied"); return; }
        if (!canActOn(sr, t)) { sendErr(r, "Cannot act on equal/higher role"); return; }
        int min; try { min = p.length > 2 ? Integer.parseInt(p[2]) : 10; } catch (NumberFormatException e) { sendErr(r, "Usage: /mute <user> [min]"); return; }
        Server.getInstance().mutedUntil.put(t, System.currentTimeMillis() + min * 60000L);
        Server.getInstance().broadcastSystem(s + " muted " + t + " for " + min + "m");
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleUnmute(String[] p, String s, User.UserRole sr, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /unmute <user>"); return; }
        if (sr.ordinal() < User.UserRole.MODERATOR.ordinal()) { sendErr(r, "Permission denied"); return; }
        if (!canActOn(sr, p[1])) { sendErr(r, "Cannot act on equal/higher role"); return; }
        Server.getInstance().mutedUntil.remove(p[1]);
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleRole(String[] p, String s, User.UserRole sr, MessageResponse r) throws IOException, SQLException {
        if (sr != User.UserRole.ADMIN) { sendErr(r, "Only ADMIN can change roles"); return; }
        if (p.length < 3) { sendErr(r, "Usage: /role <user> <USER|MODERATOR|ADMIN>"); return; }
        try {
            User.UserRole nr = User.UserRole.valueOf(p[2].toUpperCase());
            User tu = Jdbc.getInstance().getUser(p[1]);
            if (tu == null) { sendErr(r, "User not found"); return; }
            tu.setRole(nr); Jdbc.getInstance().updateUserRole(p[1], nr);
            Server.getInstance().broadcastSystem(s + " set " + p[1] + " role to " + nr);
            r.setSuccess(true); this.connectionThread.out.writeObject(r);
        } catch (IllegalArgumentException e) { sendErr(r, "Invalid role"); }
    }

    // ── Bot handlers ────────────────────────────────────────────

    private void handleBotAuth(BotAuthRequest req) throws IOException, SQLException {
        BotAuthResponse r = new BotAuthResponse();
        String owner = Jdbc.getInstance().getBotOwner(req.getApiToken());
        if (owner != null) {
            this.connectionThread.verified = true; this.connectionThread.setUsername(req.getBotName());
            r.setSuccess(true); r.setBotName(req.getBotName()); r.setUser(new User(req.getBotName(), ""));
            Server.getInstance().broadcastSystem("Bot " + req.getBotName() + " connected");
        } else { r.setSuccess(false); r.setError("Invalid token"); }
        this.connectionThread.out.writeObject(r);
    }

    private void handleBotCommand(String[] p, String s, MessageResponse r) throws IOException {
        Jdbc j = Jdbc.getInstance();
        try {
            if (p.length < 2) { sendErr(r, "Usage: /bot create|delete|list"); return; }
            switch (p[1]) {
                case "create" -> { if (p.length < 3) sendErr(r, "Usage: /bot create <name>"); else { String tok = UUID.randomUUID().toString(); j.createBot(p[2], tok, s); r.setSuccess(true); r.setError("Token: " + tok); this.connectionThread.out.writeObject(r); } }
                case "delete" -> { if (p.length < 3) sendErr(r, "Usage: /bot delete <name>"); else { j.deleteBot(p[2], s); r.setSuccess(true); this.connectionThread.out.writeObject(r); } }
                case "list" -> { ArrayList<String> bots = j.listBots(s); r.setSuccess(true); r.setError("Bots: " + (bots.isEmpty() ? "none" : String.join(", ", bots))); this.connectionThread.out.writeObject(r); }
                default -> sendErr(r, "Usage: /bot create|delete|list");
            }
        } catch (SQLException e) { sendErr(r, "DB error: " + e.getMessage()); }
    }

    // ── Private messaging ───────────────────────────────────────

    private void handlePrivate(String[] p, String s, MessageResponse r) throws IOException, SQLException {
        if (p.length < 3) { sendErr(r, "Usage: /" + p[0] + " <user> <msg>"); return; }
        StringBuilder mb = new StringBuilder();
        for (int i = 2; i < p.length; i++) { if (i > 2) mb.append(" "); mb.append(p[i]); }
        Server.getInstance().broadcastToUser(p[1], new Message(s, mb.toString()));
        Server.getInstance().broadcastToUser(s, new Message("SYSTEM", "You \u2192 " + p[1] + ": " + mb.toString()));
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    // ── Channel handlers ────────────────────────────────────────

    private void handleChannelCreate(String[] p, String s, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /create #name"); return; }
        String n = p[1].startsWith("#") ? p[1] : "#" + p[1];
        if (Server.getInstance().channels.containsKey(n)) { sendErr(r, "Channel exists"); return; }
        Channel ch = new Channel(n, s);
        Server.getInstance().channels.put(n, ch);
        Jdbc.getInstance().saveChannel(ch); Jdbc.getInstance().addChannelMember(n, s);
        Server.getInstance().broadcastSystem(s + " created " + n);
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleChannelJoin(String[] p, String s, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /join #name"); return; }
        String n = p[1].startsWith("#") ? p[1] : "#" + p[1];
        Channel ch = Server.getInstance().channels.get(n);
        if (ch == null) { sendErr(r, "Channel not found"); return; }
        ch.addMember(s); Jdbc.getInstance().addChannelMember(n, s);
        Server.getInstance().broadcastToUser(s, new Message("SYSTEM", "Joined " + n));
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleChannelLeave(String[] p, String s, MessageResponse r) throws IOException, SQLException {
        if (p.length < 2) { sendErr(r, "Usage: /leave #name"); return; }
        String n = p[1].startsWith("#") ? p[1] : "#" + p[1];
        Channel ch = Server.getInstance().channels.get(n);
        if (ch == null || !ch.hasMember(s)) { sendErr(r, "Not in channel"); return; }
        ch.removeMember(s); Jdbc.getInstance().removeChannelMember(n, s);
        if (ch.getMembers().isEmpty()) { Server.getInstance().channels.remove(n); Jdbc.getInstance().deleteChannel(n); }
        Server.getInstance().broadcastToUser(s, new Message("SYSTEM", "Left " + n));
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    private void handleChannelMessage(String[] p, String s, MessageResponse r) throws IOException, SQLException {
        if (p.length < 3) { sendErr(r, "Usage: /channel #name <msg>"); return; }
        String n = p[1].startsWith("#") ? p[1] : "#" + p[1];
        Channel ch = Server.getInstance().channels.get(n);
        if (ch == null || !ch.hasMember(s)) { sendErr(r, "Not in channel"); return; }
        StringBuilder mb = new StringBuilder();
        for (int i = 2; i < p.length; i++) { if (i > 2) mb.append(" "); mb.append(p[i]); }
        Server.getInstance().broadcastToChannel(n, new Message(s, mb.toString()));
        r.setSuccess(true); this.connectionThread.out.writeObject(r);
    }

    // ── Federation ──────────────────────────────────────────────

    private void handlePeerAuth(PeerAuthRequest req) throws IOException {
        PeerAuthResponse r = new PeerAuthResponse();
        r.setSuccess(true);
        this.connectionThread.out.writeObject(r);
        this.connectionThread.verified = true;
        this.connectionThread.isPeer = true;
        this.connectionThread.peerId = req.getServerHost() + ":" + req.getServerPort();
        this.connectionThread.setUsername("peer:" + this.connectionThread.peerId);
        System.out.println("[Federation] Peer accepted: " + this.connectionThread.peerId);
    }

    private void handleFederate(String[] p, String s, MessageResponse r) throws IOException {
        if (p.length < 3) { sendErr(r, "Usage: /federate <host> <port>"); return; }
        int port; try { port = Integer.parseInt(p[2]); } catch (NumberFormatException e) { sendErr(r, "Invalid port"); return; }
        try {
            PeerConnection.connectTo(Server.getInstance(), p[1], port);
            r.setSuccess(true);
            r.setError("Federated with " + p[1] + ":" + port);
            this.connectionThread.out.writeObject(r);
        } catch (Exception e) { sendErr(r, "Failed: " + e.getMessage()); }
    }

    private void handlePeers(MessageResponse r) throws IOException {
        Set<String> ids = Server.getInstance().getPeerIds();
        r.setSuccess(true);
        r.setError(ids.isEmpty() ? "No peers" : "Peers: " + String.join(", ", ids));
        this.connectionThread.out.writeObject(r);
    }

    private void handleHelp(MessageResponse r) throws IOException {
        r.setSuccess(true);
        r.setError("/kick /ban /unban /mute /unmute /role /bot /private /msg /create /join /leave /channel /federate /peers /help");
        this.connectionThread.out.writeObject(r);
    }
}
