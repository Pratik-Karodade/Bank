package com.calderbridge.banking.support;

import com.calderbridge.banking.accounts.BankingException;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;

import com.calderbridge.banking.support.SupportConversation.Status;
import com.calderbridge.banking.support.SupportMessage.Sender;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Live chat between one customer and bank staff. Clients poll for messages with an "after id" cursor, so
 * a poll returns only new rows. A customer can only ever touch their own latest conversation.
 */
@Service
public class SupportService {
    private static final int MAX_BATCH = 200;

    public record MessageView(Long id, Sender sender, String senderName, String body, Instant sentAt) {
        static MessageView of(SupportMessage m) {
            return new MessageView(m.getId(), m.getSender(), m.getSenderName(), m.getBody(), m.getSentAt());
        }
    }
    /** conversationId/status are null when the customer has never chatted. */
    public record CustomerThread(Long conversationId, Status status, String agent, List<MessageView> messages) {}
    public record InboxItem(Long id, String customerRef, String customerName, Status status, String assignedAdmin,
                            String lastMessage, Sender lastSender, Instant updatedAt, boolean waitingForAgent) {}
    public record AdminThread(Long id, String customerRef, String customerName, Status status, String assignedAdmin,
                              List<MessageView> messages) {}

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final CustomerRepository customers;

    public SupportService(ConversationRepository conversations, MessageRepository messages, CustomerRepository customers) {
        this.conversations = conversations;
        this.messages = messages;
        this.customers = customers;
    }

    // ---- customer side ----

    @Transactional(readOnly = true)
    public CustomerThread customerThread(Long customerId, long after) {
        Optional<SupportConversation> c = conversations.findFirstByCustomerIdOrderByIdDesc(customerId);
        if (c.isEmpty()) return new CustomerThread(null, null, null, List.of());
        return new CustomerThread(c.get().getId(), c.get().getStatus(), c.get().getAssignedAdmin() == null ? null : "Bank agent",
                batch(c.get().getId(), after));
    }

    @Transactional
    public MessageView customerSend(Long customerId, String body) {
        Customer customer = customers.findById(customerId).orElseThrow();
        Instant now = Instant.now();
        SupportConversation c = conversations.findFirstByCustomerIdOrderByIdDesc(customerId)
                .flatMap(x -> conversations.lockById(x.getId())).filter(SupportConversation::isOpen).orElse(null);
        if (c == null) {
            c = conversations.save(new SupportConversation(customer, now));
            messages.save(new SupportMessage(c, Sender.SYSTEM, "Calderbridge Bank",
                    "You are in the queue. A member of staff will reply here shortly.", now));
        }
        c.touch(now);
        return MessageView.of(messages.save(new SupportMessage(c, Sender.CUSTOMER,
                customer.getFirstName() + " " + customer.getLastName(), body.strip(), now)));
    }

    @Transactional
    public void customerClose(Long customerId) {
        conversations.findFirstByCustomerIdOrderByIdDesc(customerId)
                .flatMap(x -> conversations.lockById(x.getId())).filter(SupportConversation::isOpen)
                .ifPresent(c -> closeWithNotice(c, "The customer ended the chat."));
    }

    // ---- admin side ----

    @Transactional(readOnly = true)
    public List<InboxItem> inbox(Status status) {
        return conversations.inbox(status, PageRequest.of(0, 100)).stream().map(c -> {
            Optional<SupportMessage> last = messages.findFirstByConversationIdOrderByIdDesc(c.getId());
            Customer cu = c.getCustomer();
            Sender lastSender = last.map(SupportMessage::getSender).orElse(null);
            return new InboxItem(c.getId(), cu.getCustomerRef(), cu.getFirstName() + " " + cu.getLastName(), c.getStatus(),
                    c.getAssignedAdmin(), last.map(SupportMessage::getBody).orElse(""), lastSender, c.getUpdatedAt(),
                    c.isOpen() && lastSender == Sender.CUSTOMER);
        }).toList();
    }

    @Transactional(readOnly = true)
    public AdminThread adminThread(Long id, long after) {
        SupportConversation c = conversations.withCustomer(id).orElseThrow(SupportService::missing);
        Customer cu = c.getCustomer();
        return new AdminThread(c.getId(), cu.getCustomerRef(), cu.getFirstName() + " " + cu.getLastName(), c.getStatus(),
                c.getAssignedAdmin(), batch(id, after));
    }

    @Transactional
    public MessageView adminSend(Long id, String adminUsername, String body) {
        SupportConversation c = conversations.lockById(id).orElseThrow(SupportService::missing);
        if (!c.isOpen()) {
            throw new BankingException(HttpStatus.UNPROCESSABLE_ENTITY, "CONVERSATION_CLOSED", "This chat has been closed");
        }
        Instant now = Instant.now();
        c.assignTo(adminUsername);
        c.touch(now);
        return MessageView.of(messages.save(new SupportMessage(c, Sender.ADMIN, "Bank agent", body.strip(), now)));
    }

    @Transactional
    public void adminClose(Long id) {
        SupportConversation c = conversations.lockById(id).orElseThrow(SupportService::missing);
        if (c.isOpen()) closeWithNotice(c, "This chat was closed by the bank.");
    }

    private void closeWithNotice(SupportConversation c, String text) {
        Instant now = Instant.now();
        c.close(now);
        messages.save(new SupportMessage(c, Sender.SYSTEM, "Calderbridge Bank", text, now));
    }

    private List<MessageView> batch(Long conversationId, long after) {
        return messages.findByConversationIdAndIdGreaterThanOrderById(conversationId, after, PageRequest.of(0, MAX_BATCH))
                .stream().map(MessageView::of).toList();
    }

    private static BankingException missing() {
        return new BankingException(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "Conversation not found");
    }
}
