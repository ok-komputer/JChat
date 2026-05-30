package me.zzy2357.entity;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

public class Message implements Serializable {
    @Serial
    private static final long serialVersionUID = 1002L;

    private String username;
    private String content;
    private LocalDateTime time;
    private FileAttachment fileAttachment;
    private String recipient;

    public Message(String username, String content) {
        this.username = username;
        this.content = content;
        this.time = LocalDateTime.now();
    }

    public Message(String username, String content, LocalDateTime time) {
        this.username = username;
        this.content = content;
        this.time = time;
    }

    public Message(String username, String content, FileAttachment fileAttachment) {
        this.username = username;
        this.content = content;
        this.time = LocalDateTime.now();
        this.fileAttachment = fileAttachment;
    }

    public String getUsername() { return username; }
    public String getContent() { return content; }
    public LocalDateTime getTime() { return time; }
    public boolean hasFile() { return fileAttachment != null; }
    public boolean hasImage() { return hasFile() && fileAttachment.isImage(); }
    public FileAttachment getFileAttachment() { return fileAttachment; }
    public void setFileAttachment(FileAttachment fileAttachment) { this.fileAttachment = fileAttachment; }
    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }
}
