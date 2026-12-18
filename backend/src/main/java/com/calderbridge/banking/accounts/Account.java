package com.calderbridge.banking.accounts;

import com.calderbridge.banking.onboarding.domain.Customer;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "account")
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "account_number", nullable = false, unique = true, length = 8)
    private String accountNumber;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private AccountType type;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal balance;
    @Column(nullable = false, length = 10)
    private String status;
    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    protected Account() {}

    public Long getId() { return id; }
    public String getAccountNumber() { return accountNumber; }
    public Customer getCustomer() { return customer; }
    public AccountType getType() { return type; }
    public BigDecimal getBalance() { return balance; }
    public String getStatus() { return status; }
    public Instant getOpenedAt() { return openedAt; }
    public boolean isActive() { return "ACTIVE".equals(status); }
    public void setBalance(BigDecimal v) { this.balance = v; }
}
