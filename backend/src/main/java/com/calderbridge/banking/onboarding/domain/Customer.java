package com.calderbridge.banking.onboarding.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "customer")
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "customer_ref", nullable = false, unique = true, length = 16)
    private String customerRef;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;
    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;
    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;
    @Column(name = "national_insurance_number", length = 16)
    private String nationalInsuranceNumber;
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;
    @Column(nullable = false, length = 160)
    private String email;
    @Column(length = 40)
    private String phone;
    @Column(name = "opening_deposit", nullable = false, precision = 12, scale = 2)
    private BigDecimal openingDeposit;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private CustomerStatus status;
    /** Internal restricted data. Never expose through any DTO. */
    @Column(name = "sanctions_screening_note", length = 500)
    private String sanctionsScreeningNote;
    @Column(name = "onboarded_at")
    private Instant onboardedAt;
    @Column(name = "last_contacted_at")
    private Instant lastContactedAt;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Customer() {}

    /** New customers always start in ONBOARDING. */
    public Customer(String customerRef, Branch branch, String firstName, String lastName,
                    String nationalInsuranceNumber, String email, String phone, BigDecimal openingDeposit) {
        this.customerRef = customerRef;
        this.branch = branch;
        this.firstName = firstName;
        this.lastName = lastName;
        this.nationalInsuranceNumber = nationalInsuranceNumber;
        this.email = email;
        this.phone = phone;
        this.openingDeposit = openingDeposit;
        this.status = CustomerStatus.ONBOARDING;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCustomerRef() { return customerRef; }
    public Branch getBranch() { return branch; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getNationalInsuranceNumber() { return nationalInsuranceNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public BigDecimal getOpeningDeposit() { return openingDeposit; }
    public CustomerStatus getStatus() { return status; }
    public Instant getOnboardedAt() { return onboardedAt; }
    public Instant getLastContactedAt() { return lastContactedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void setFirstName(String v) { this.firstName = v; }
    public void setLastName(String v) { this.lastName = v; }
    public void setEmail(String v) { this.email = v; }
    public void setPhone(String v) { this.phone = v; }
    public void setStatus(CustomerStatus v) { this.status = v; }
    public void setLastContactedAt(Instant v) { this.lastContactedAt = v; }
}
