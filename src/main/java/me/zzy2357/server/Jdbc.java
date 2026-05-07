package me.zzy2357.server;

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
        s.execute("CREATE TABLE IF NOT EXISTS user (username TEXT PRIMARY KEY, password_hash TEXT NOT NULL)");
        s.execute("CREATE TABLE IF NOT EXISTS message (username TEXT NOT NULL, content TEXT NOT NULL, time TEXT NOT NULL)");
        s.close();
    }

    public static Jdbc getInstance() {
        return instance;
    }

    public void createUser(User user) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT INTO user VALUES (?, ?)"
        );
        s.setString(1, user.username);
        s.setString(2, user.passwordHash);
        s.executeUpdate();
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

        return new User(
                r.getString("username"),
                r.getString("password_hash")
        );
    }

    public void createMessage(Message message) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "INSERT INTO message (username, content, time) VALUES (?, ?, ?)"
        );
        s.setString(1, message.username);
        s.setString(2, message.content);
        s.setString(3, message.time.toString());
        s.executeUpdate();
    }

    public ArrayList<Message> getLastMessages(int n) throws SQLException {
        PreparedStatement s = connection.prepareStatement(
                "SELECT * FROM (SELECT * FROM message ORDER BY DATE(time) DESC LIMIT ?) AS temp ORDER BY time"
        );
        s.setInt(1, n);
        ArrayList<Message> messages = new ArrayList<>();
        ResultSet r = s.executeQuery();
        while (r.next()) {
            messages.add(new Message(
                    r.getString("username"),
                    r.getString("content") ,
                    LocalDateTime.parse(r.getString("time"))
            ));
        }
        return messages;
    }
}
