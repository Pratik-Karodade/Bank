package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.*;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import com.calderbridge.banking.onboarding.web.dto.CustomerUpdateRequest;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {
    private static final Sort BY_NAME = Sort.by("lastName").ascending().and(Sort.by("firstName").ascending());

    private final CustomerRepository customers;
    private final BranchService branchService;
    private final BankAuditLogger audit;

    public CustomerService(CustomerRepository customers, BranchService branchService, BankAuditLogger audit) {
        this.customers = customers;
        this.branchService = branchService;
        this.audit = audit;
    }

    public Page<Customer> list(int page, int size, CustomerStatus status) {
        Pageable p = PageRequest.of(page, size, BY_NAME);
        Page<Customer> result = status == null ? customers.findAll(p) : customers.findByStatus(status, p);
        audit.list("customer", result.getNumberOfElements());
        return result;
    }

    public List<Customer> search(String q) {
        List<Customer> result = customers.search(q.trim());
        audit.list("customer", result.size());
        return result;
    }

    public Customer get(String ref) {
        Customer c = customers.findByCustomerRef(ref).orElseThrow(() -> new CustomerNotFoundException(ref));
        audit.view("customer", ref);
        return c;
    }

    public List<Customer> forBranch(String branchRef) {
        Branch b = branchService.findBranch(branchRef);
        List<Customer> result = customers.findByBranchIdOrderByLastNameAscFirstNameAsc(b.getId());
        audit.list("customer", result.size());
        return result;
    }

    @Transactional
    public Customer update(String ref, CustomerUpdateRequest req) {
        Customer c = customers.findByCustomerRef(ref).orElseThrow(() -> new CustomerNotFoundException(ref));
        c.setFirstName(req.firstName().trim());
        c.setLastName(req.lastName().trim());
        c.setEmail(req.email().trim());
        c.setPhone(req.phone());
        if (req.status() != null) c.setStatus(req.status());
        Customer saved = customers.save(c);
        audit.update("customer", ref);
        return saved;
    }
}
