package com.tramvuon.api.user;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "garden_name", nullable = false, length = 100)
    private String gardenName;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {
    }

    public User(String email, String passwordHash, String gardenName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.gardenName = gardenName;
    }

    public Integer getId() {
        return id;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public String getGardenName() {
        return gardenName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setGardenName(String gardenName) {
        this.gardenName = gardenName;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
