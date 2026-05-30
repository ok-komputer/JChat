package me.zzy2357.entity;

import java.io.Serial;
import java.io.Serializable;

public class FileAttachment implements Serializable {
    @Serial
    private static final long serialVersionUID = 1003L;

    private String fileName;
    private String contentType;
    private byte[] data;

    public FileAttachment() {
    }

    public FileAttachment(String fileName, String contentType, byte[] data) {
        this.fileName = fileName;
        this.contentType = contentType;
        this.data = data;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getData() {
        return data;
    }

    public boolean isImage() {
        return contentType != null && contentType.startsWith("image/");
    }
}
