package com.calderbridge.banking.support;

import com.calderbridge.banking.onboarding.domain.Customer;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "support_conversation")
public class SupportConversation {
    public enum Status { OPEN, CLOSED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 8)
    private Status status;
    @Column(name = "assigned_admin", length = 40)
    private String assignedAdmin;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SupportConversation() {}
    public SupportConversation(Customer customer, Instant now) {
        this.customer = customer; this.status = Status.OPEN; this.createdAt = now; this.updatedAt = now;
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public Status getStatus() { return status; }
    public String getAssignedAdmin() { return assignedAdmin; }
    public Instant getUpdatedAt() { return updatedAt; }
    public boolean isOpen() { return status == Status.OPEN; }
    public void touch(Instant now) { this.updatedAt = now; }
    public void assignTo(String admin) { if (assignedAdmin == null) assignedAdmin = admin; }
    public void close(Instant now) { this.status = Status.CLOSED; this.updatedAt = now; }
}
