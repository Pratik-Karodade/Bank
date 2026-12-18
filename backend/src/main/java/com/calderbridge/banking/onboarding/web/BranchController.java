package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.onboarding.service.BranchService;
import com.calderbridge.banking.onboarding.service.CustomerService;
import com.calderbridge.banking.onboarding.web.dto.*;
import com.calderbridge.banking.onboarding.web.mapper.CustomerMapper;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/branches")
public class BranchController {
    private final BranchService branches;
    private final CustomerService customers;
    private final CustomerMapper customerMapper;

    public BranchController(BranchService branches, CustomerService customers, CustomerMapper customerMapper) {
        this.branches = branches;
        this.customers = customers;
        this.customerMapper = customerMapper;
    }

    @GetMapping
    public List<BranchResponse> list() { return branches.listBranches(); }

    @GetMapping("/{branchRef}")
    public BranchResponse get(@PathVariable String branchRef) { return branches.getBranch(branchRef); }

    @GetMapping("/{branchRef}/customers")
    public List<CustomerSummaryResponse> customers(@PathVariable String branchRef) {
        return customerMapper.toSummaries(customers.forBranch(branchRef));
    }
}
