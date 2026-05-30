package me.zzy2357.entity;

import java.io.Serial;
import java.io.Serializable;

public class User implements Serializable {
    @Serial
    private static final long serialVersionUID = 1001L;

    public enum UserRole { USER, MODERATOR, ADMIN }

    private String username;
    private String passwordHash;
    private String passwordSalt;
    private UserRole role = UserRole.USER;

    public User(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.passwordSalt = "";
        this.role = UserRole.USER;
    }

    public User(String username, String passwordHash, String passwordSalt) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.role = UserRole.USER;
    }

    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getPasswordSalt() { return passwordSalt; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
}
