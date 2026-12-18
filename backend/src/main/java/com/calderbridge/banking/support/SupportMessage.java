package com.calderbridge.banking.support;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "support_message")
public class SupportMessage {
    public enum Sender { CUSTOMER, ADMIN, SYSTEM }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "conversation_id", nullable = false)
    private SupportConversation conversation;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 8)
    private Sender sender;
    @Column(name = "sender_name", nullable = false, length = 80)
    private String senderName;
    @Column(nullable = false, length = 1000)
    private String body;
    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected SupportMessage() {}
    public SupportMessage(SupportConversation c, Sender sender, String senderName, String body, Instant sentAt) {
        this.conversation = c; this.sender = sender; this.senderName = senderName; this.body = body; this.sentAt = sentAt;
    }

    public Long getId() { return id; }
    public SupportConversation getConversation() { return conversation; }
    public Sender getSender() { return sender; }
    public String getSenderName() { return senderName; }
    public String getBody() { return body; }
    public Instant getSentAt() { return sentAt; }
}
