package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.repository.*;
import com.calderbridge.banking.onboarding.web.dto.BranchResponse;
import com.calderbridge.banking.onboarding.web.mapper.BranchMapper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BranchService {
    private final BranchRepository branches;
    private final CustomerRepository customers;
    private final BranchMapper mapper;
    private final BankAuditLogger audit;

    public BranchService(BranchRepository branches, CustomerRepository customers,
                         BranchMapper mapper, BankAuditLogger audit) {
        this.branches = branches;
        this.customers = customers;
        this.mapper = mapper;
        this.audit = audit;
    }

    /** One grouped SQL aggregate for all branches (no per-branch queries, exact DECIMAL sums). */
    public List<BranchResponse> listBranches() {
        Map<Long, BranchTotals> totals = customers.totalsByBranch().stream()
                .collect(Collectors.toMap(BranchTotals::branchId, Function.identity()));
        List<BranchResponse> result = branches.findAllByOrderByNameAsc().stream()
                .map(b -> mapper.toResponse(b, totals.get(b.getId()))).toList();
        audit.list("branch", result.size());
        return result;
    }

    public BranchResponse getBranch(String ref) {
        Branch b = findBranch(ref);
        audit.view("branch", ref);
        return mapper.toResponse(b, customers.totalsForBranch(b.getId()).orElse(null));
    }

    public Branch findBranch(String ref) {
        return branches.findByBranchRef(ref).orElseThrow(() -> new BranchNotFoundException(ref));
    }
}
