package com.calderbridge.banking.accounts;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bank_transaction")
public class BankTransaction {
    public enum Type { CREDIT, DEBIT }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "account_id", nullable = false)
    private Account account;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 6)
    private Type type;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(name = "balance_after", nullable = false, precision = 14, scale = 2)
    private BigDecimal balanceAfter;
    @Column(nullable = false, length = 200)
    private String description;
    @Column(length = 8)
    private String counterparty;
    @Column(name = "transfer_ref", length = 36)
    private String transferRef;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected BankTransaction() {}

    public BankTransaction(Account account, Type type, BigDecimal amount, BigDecimal balanceAfter,
                           String description, String counterparty, String transferRef, Instant occurredAt) {
        this.account = account; this.type = type; this.amount = amount; this.balanceAfter = balanceAfter;
        this.description = description; this.counterparty = counterparty; this.transferRef = transferRef;
        this.occurredAt = occurredAt;
    }

    public Long getId() { return id; }
    public Account getAccount() { return account; }
    public Type getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getDescription() { return description; }
    public String getCounterparty() { return counterparty; }
    public String getTransferRef() { return transferRef; }
    public Instant getOccurredAt() { return occurredAt; }
}
