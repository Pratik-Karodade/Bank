package com.calderbridge.banking.auth;

import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String username;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Role role;
    @Column(name = "customer_id")
    private Long customerId;

    protected AppUser() {}
    public AppUser(String username, String passwordHash, Role role, Long customerId) {
        this.username = username; this.passwordHash = passwordHash; this.role = role; this.customerId = customerId;
    }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public Long getCustomerId() { return customerId; }
}
