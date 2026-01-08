package me.zzy2357.entity;

public class User {
    public String username;
    public String passwordHash;

    public User(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }
}
