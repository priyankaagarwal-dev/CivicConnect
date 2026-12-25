package com.civicconnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ComplaintImage {

    @Column(name = "stored_filename", nullable = false, unique = true, length = 120)
    private String storedFilename;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", nullable = false, length = 60)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    protected ComplaintImage() {
    }

    public ComplaintImage(String storedFilename, String originalFilename, String contentType, long fileSize) {
        this.storedFilename = storedFilename;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.fileSize = fileSize;
    }

    public String getStoredFilename() {
        return storedFilename;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }
}
