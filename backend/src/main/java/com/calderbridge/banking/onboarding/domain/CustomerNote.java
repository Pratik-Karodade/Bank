package com.calderbridge.banking.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "customer_note")
public class CustomerNote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private NoteType type;
    @Column(nullable = false, length = 200)
    private String subject;
    @Column(length = 2000)
    private String detail;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CustomerNote() {}

    public CustomerNote(Customer customer, NoteType type, String subject, String detail, Instant occurredAt) {
        this.customer = customer;
        this.type = type;
        this.subject = subject;
        this.detail = detail;
        this.occurredAt = occurredAt;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public NoteType getType() { return type; }
    public String getSubject() { return subject; }
    public String getDetail() { return detail; }
    public Instant getOccurredAt() { return occurredAt; }
}
