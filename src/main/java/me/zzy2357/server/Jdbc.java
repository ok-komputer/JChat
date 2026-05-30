package me.zzy2357.server;

import me.zzy2357.entity.Channel;
import me.zzy2357.entity.FileAttachment;
import me.zzy2357.entity.Message;
import me.zzy2357.entity.User;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class Jdbc {
    private static Jdbc instance;

    Connection connection;

    public Jdbc(String dbURL) throws SQLException {
        this.connection = DriverManager.getConnection(dbURL);
        instance = this;
        initTables();
    }

    private void initTables() throws SQLException {
        Statement s = connection.createStatement();
        s.execute("CREATE TABLE IF NOT EXISTS user (username TEXT PRIMARY KEY, password_hash TEXT NOT NULL, password_salt TEXT NOT NULL, role TEXT DEFAULT 'USER')");
        s.execute("CREATE TABLE IF NOT EXISTS message (username TEXT NOT NULL, content TEXT NOT NULL, time TEXT NOT NULL, file_name TEXT, file_type TEXT, file_data BLOB)");

        try { s.execute("ALTER TABLE user ADD COLUMN role TEXT DEFAULT 'USER'"); } catch (SQLException ignored) {}
        try { s.execute("ALTER TABLE user ADD COLUMN password_salt TEXT DEFAULT ''"); } catch (SQLException ignored) {}
        try { s.execute("ALTER TABLE message ADD COLUMN file_name TEXT"); } catch (SQLException ignored) {}
        try { s.execute("ALTER TABLE message ADD COLUMN file_type TEXT"); } catch (SQLException ignored) {}
        try { s.execute("ALTER TABLE message ADD COLUMN file_data BLOB"); } catch (SQLException ignored) {}
        try { s.execute("ALTER TABLE message ADD COLUMN recipient TEXT"); } catch (SQLException ignored) {}

        s.execute("CREATE TABLE IF NOT EXISTS bot_account (bot_name TEXT NOT NULL, api_token TEXT NOT NULL UNIQUE, owner_username TEXT NOT NULL, created_at TEXT NOT NULL, PRIMARY KEY (bot_name, owner_username))");
        s.execute("CREATE TABLE IF NOT EXISTS channel (name TEXT PRIMARY KEY, creator TEXT NOT NULL)");
        s.execute("CREATE TABLE IF NOT EXISTS channel_member (channel_name TEXT NOT NULL, username TEXT NOT NULL, PRIMARY KEY (channel_name, username))");

        ResultSet countRs = s.executeQuery("SELECT COUNT(*) FROM user");
        if (countRs.next() && countRs.getInt(1) == 0) {
            s.execute("INSERT INTO user (username, password_hash, password_salt, role) VALUES ('admin', '6d63fa8c4cf6342b0359d90316841e69ab715af0a9e7893d4a50c3db79665dc0', 'a1b2c3d4e5f6a7b8', 'ADMIN')");
            System.out.println("[JChat] Default admin created: admin / admin");
        }

        s.close();
    }

    public static Jdbc getInstance() {
        return instance;
    }

    public void createUser(User user) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT INTO user VALUES (?, ?, ?, ?)"
        );
        s.setString(1, user.getUsername());
        s.setString(2, user.getPasswordHash());
        s.setString(3, user.getPasswordSalt());
        s.setString(4, user.getRole().name());
        s.executeUpdate();
    }

    public void updateUserRole(String username, User.UserRole role) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "UPDATE user SET role = ? WHERE username = ?"
        );
        s.setString(1, role.name());
        s.setString(2, username);
        s.executeUpdate();
    }

    public void createBot(String botName, String apiToken, String owner) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT INTO bot_account VALUES (?, ?, ?, ?)"
        );
        s.setString(1, botName);
        s.setString(2, apiToken);
        s.setString(3, owner);
        s.setString(4, java.time.LocalDateTime.now().toString());
        s.executeUpdate();
    }

    public String getBotOwner(String apiToken) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "SELECT bot_name, owner_username FROM bot_account WHERE api_token = ?"
        );
        s.setString(1, apiToken);
        ResultSet r = s.executeQuery();
        return r.next() ? r.getString("owner_username") : null;
    }

    public void deleteBot(String botName, String owner) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "DELETE FROM bot_account WHERE bot_name = ? AND owner_username = ?"
        );
        s.setString(1, botName);
        s.setString(2, owner);
        s.executeUpdate();
    }

    public ArrayList<String> listBots(String owner) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "SELECT bot_name FROM bot_account WHERE owner_username = ?"
        );
        s.setString(1, owner);
        ArrayList<String> bots = new ArrayList<>();
        ResultSet r = s.executeQuery();
        while (r.next()) bots.add(r.getString("bot_name"));
        return bots;
    }

    public void saveChannel(Channel channel) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT OR REPLACE INTO channel VALUES (?, ?)"
        );
        s.setString(1, channel.getName());
        s.setString(2, channel.getCreator());
        s.executeUpdate();
    }

    public void addChannelMember(String channelName, String username) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT OR IGNORE INTO channel_member VALUES (?, ?)"
        );
        s.setString(1, channelName);
        s.setString(2, username);
        s.executeUpdate();
    }

    public void removeChannelMember(String channelName, String username) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "DELETE FROM channel_member WHERE channel_name = ? AND username = ?"
        );
        s.setString(1, channelName);
        s.setString(2, username);
        s.executeUpdate();
    }

    public void deleteChannel(String channelName) throws SQLException {
        PreparedStatement s = connection.prepareStatement("DELETE FROM channel WHERE name = ?");
        s.setString(1, channelName);
        s.executeUpdate();
        s = connection.prepareStatement("DELETE FROM channel_member WHERE channel_name = ?");
        s.setString(1, channelName);
        s.executeUpdate();
    }

    public ArrayList<Channel> loadChannels() throws SQLException {
        Statement s = connection.createStatement();
        ResultSet r = s.executeQuery("SELECT name, creator FROM channel");
        ArrayList<Channel> channels = new ArrayList<>();
        while (r.next()) {
            Channel ch = new Channel(r.getString("name"), r.getString("creator"));
            PreparedStatement ms = connection.prepareStatement(
                    "SELECT username FROM channel_member WHERE channel_name = ?"
            );
            ms.setString(1, ch.getName());
            ResultSet mr = ms.executeQuery();
            while (mr.next()) ch.addMember(mr.getString("username"));
            channels.add(ch);
        }
        return channels;
    }

    public User getUser(String username) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "SELECT * FROM user WHERE username = ?"
        );
        s.setObject(1, username);

        ResultSet r = s.executeQuery();

        if (!r.next()) {
            return null;
        }

        User user = new User(
                r.getString("username"),
                r.getString("password_hash"),
                r.getString("password_salt")
        );

        String roleStr = r.getString("role");
        if (roleStr != null && !roleStr.isEmpty()) {
            try { user.setRole(User.UserRole.valueOf(roleStr)); } catch (IllegalArgumentException ignored) {}
        }

        return user;
    }

    public void createMessage(Message message) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT INTO message (username, content, time, recipient, file_name, file_type, file_data) VALUES (?, ?, ?, ?, ?, ?, ?)"
        );
        s.setString(1, message.getUsername());
        s.setString(2, message.getContent());
        s.setString(3, message.getTime().toString());
        s.setString(4, message.getRecipient());

        if (message.hasFile()) {
            FileAttachment fa = message.getFileAttachment();
            s.setString(5, fa.getFileName());
            s.setString(6, fa.getContentType());
            s.setBytes(7, fa.getData());
        } else {
            s.setNull(5, Types.VARCHAR);
            s.setNull(6, Types.VARCHAR);
            s.setNull(7, Types.BLOB);
        }

        s.executeUpdate();
    }

    public ArrayList<Message> getLastMessages(int n, String forUsername) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "SELECT * FROM (SELECT * FROM message WHERE recipient IS NULL OR recipient = ? OR username = ? ORDER BY time DESC LIMIT ?) AS temp ORDER BY time"
        );
        s.setString(1, forUsername);
        s.setString(2, forUsername);
        s.setInt(3, n);
        ArrayList<Message> messages = new ArrayList<>();
        ResultSet r = s.executeQuery();
        while (r.next()) {
            Message msg = new Message(
                    r.getString("username"),
                    r.getString("content"),
                    LocalDateTime.parse(r.getString("time"))
            );
            msg.setRecipient(r.getString("recipient"));

            String fileName = r.getString("file_name");
            if (fileName != null) {
                String fileType = r.getString("file_type");
                byte[] fileData = r.getBytes("file_data");
                msg.setFileAttachment(new FileAttachment(fileName, fileType, fileData));
            }

            messages.add(msg);
        }
        return messages;
    }

    public ArrayList<Message> getLastMessages(int n) throws SQLException {
        return getLastMessages(n, null);
    }
}
