package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.*;
import com.calderbridge.banking.onboarding.repository.*;
import com.calderbridge.banking.onboarding.web.dto.NoteCreateRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerNoteService {
    private final CustomerRepository customers;
    private final CustomerNoteRepository notes;
    private final BankAuditLogger audit;

    public CustomerNoteService(CustomerRepository customers, CustomerNoteRepository notes, BankAuditLogger audit) {
        this.customers = customers;
        this.notes = notes;
        this.audit = audit;
    }

    public List<CustomerNote> list(String customerRef) {
        Customer c = customers.findByCustomerRef(customerRef).orElseThrow(() -> new CustomerNotFoundException(customerRef));
        List<CustomerNote> result = notes.findByCustomerIdOrderByOccurredAtDesc(c.getId());
        audit.list("customer_note", result.size());
        return result;
    }

    @Transactional
    public CustomerNote create(String customerRef, NoteCreateRequest req) {
        Customer c = customers.findByCustomerRef(customerRef).orElseThrow(() -> new CustomerNotFoundException(customerRef));
        Instant when = req.occurredAt() != null ? req.occurredAt() : Instant.now();
        CustomerNote note = notes.save(new CustomerNote(c, req.type(), req.subject().trim(), req.detail(), when));
        // Keep the most recent contact time; a backdated note must not move it backwards.
        if (c.getLastContactedAt() == null || when.isAfter(c.getLastContactedAt())) {
            c.setLastContactedAt(when);
            customers.save(c);
        }
        audit.create("customer_note", customerRef);
        return note;
    }
}
