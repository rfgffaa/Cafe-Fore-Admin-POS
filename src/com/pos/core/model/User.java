package com.pos.core.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Model entitas tabel `users` (db_pos_app).
 */
public class User implements Serializable {
    private static final long serialVersionUID = 2L;

    private int idUser;
    private String username;
    private String passwordHash;
    private String namaLengkap;
    private String role; // "ADMIN" | "KASIR"
    private boolean active;
    private LocalDateTime createdAt;
    private int handledTransactions;

    public User() {
        this.role = "KASIR";
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public User(int idUser, String username, String passwordHash,
                String namaLengkap, String role, boolean active) {
        this.idUser = idUser;
        this.username = username;
        this.passwordHash = passwordHash;
        this.namaLengkap = namaLengkap;
        this.role = role;
        this.active = active;
        this.createdAt = LocalDateTime.now();
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public int getHandledTransactions() {
        return handledTransactions;
    }

    public void setHandledTransactions(int handledTransactions) {
        this.handledTransactions = handledTransactions;
    }

    @Override
    public String toString() {
        return namaLengkap + " (@" + username + ")";
    }
}
