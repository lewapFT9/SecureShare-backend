package com.secureshare.backend.entity;

import jakarta.persistence.*;

@Entity
public class FilePermission {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne
    private FileMetadata file;

    @ManyToOne
    private User user;

    private boolean granted = false;

    public FilePermission() {
    }

    public FilePermission(FileMetadata file, User user, boolean granted) {
        this.file = file;
        this.user = user;
        this.granted = granted;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public FileMetadata getFile() { return file; }
    public void setFile(FileMetadata file) { this.file = file; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public boolean isGranted() { return granted; }
    public void setGranted(boolean granted) { this.granted = granted; }
}