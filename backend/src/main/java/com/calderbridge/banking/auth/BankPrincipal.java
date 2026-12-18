package com.calderbridge.banking.auth;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Session principal. Holds the role and the customer id; the password hash is erased after login. */
public class BankPrincipal implements UserDetails, org.springframework.security.core.CredentialsContainer, Serializable {
    private final String username;
    private String passwordHash;
    private final Role role;
    private final Long customerId;

    public BankPrincipal(AppUser u) {
        this.username = u.getUsername(); this.passwordHash = u.getPasswordHash();
        this.role = u.getRole(); this.customerId = u.getCustomerId();
    }

    public Role role() { return role; }
    public Long customerId() { return customerId; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public void eraseCredentials() { this.passwordHash = null; }
}
