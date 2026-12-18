package com.calderbridge.banking.accounts;

import com.calderbridge.banking.onboarding.domain.Customer;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loan")
public class Loan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "loan_ref", nullable = false, unique = true, length = 16)
    private String loanRef;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @Column(nullable = false, length = 12)
    private String product;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal principal;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal outstanding;
    @Column(name = "interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate;
    @Column(name = "term_months", nullable = false)
    private int termMonths;
    @Column(nullable = false, length = 12)
    private String status;
    @Column(name = "started_on", nullable = false)
    private LocalDate startedOn;

    protected Loan() {}

    public String getLoanRef() { return loanRef; }
    public Customer getCustomer() { return customer; }
    public String getProduct() { return product; }
    public BigDecimal getPrincipal() { return principal; }
    public BigDecimal getOutstanding() { return outstanding; }
    public BigDecimal getInterestRate() { return interestRate; }
    public int getTermMonths() { return termMonths; }
    public String getStatus() { return status; }
    public LocalDate getStartedOn() { return startedOn; }
}
