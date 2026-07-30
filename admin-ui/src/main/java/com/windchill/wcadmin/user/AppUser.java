package com.windchill.wcadmin.user;

import java.time.Instant;
import java.util.*;

import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public String username;
    public String displayName;
    public String email;
    public String passwordHash;
    public boolean enabled = true;
    public boolean accountLocked;
    public boolean mustChangePassword = true;
    public boolean defaultPasswordActive;
    public int failedAttempts;
    public Instant lockedUntil;
    public Instant createdAt;
    public Instant updatedAt;
    public Instant lastLoginAt;
    public String createdBy;
    public String updatedBy;
    @Version public long version;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_role", joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id"))
    public Set<Role> roles = new HashSet<>();

    @PrePersist
    void create() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void update() {
        updatedAt = Instant.now();
    }

    public boolean admin() {
        return roles.stream().anyMatch(r -> r.name.equals("ROLE_ADMIN"));
    }
}
