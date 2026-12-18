package com.calderbridge.banking.accounts;

import com.calderbridge.banking.onboarding.domain.Customer;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Credit card. Only the last four digits are ever stored. */
@Entity
@Table(name = "card")
public class Card {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "card_ref", nullable = false, unique = true, length = 16)
    private String cardRef;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @Column(nullable = false, length = 4)
    private String last4;
    @Column(nullable = false, length = 12)
    private String network;
    @Column(name = "credit_limit", nullable = false, precision = 12, scale = 2)
    private BigDecimal creditLimit;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal balance;
    @Column(nullable = false, length = 12)
    private String status;
    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    protected Card() {}

    public String getCardRef() { return cardRef; }
    public Customer getCustomer() { return customer; }
    public String getLast4() { return last4; }
    public String getNetwork() { return network; }
    public BigDecimal getCreditLimit() { return creditLimit; }
    public BigDecimal getBalance() { return balance; }
    public String getStatus() { return status; }
    public LocalDate getExpiresOn() { return expiresOn; }
}
