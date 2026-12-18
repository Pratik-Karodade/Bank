package com.calderbridge.banking.onboarding.web.mapper;

import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.web.dto.CustomerDetailResponse;
import com.calderbridge.banking.onboarding.web.dto.CustomerSummaryResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {
    public CustomerSummaryResponse toSummary(Customer c) {
        return new CustomerSummaryResponse(c.getCustomerRef(), c.getFirstName(), c.getLastName(), c.getEmail(),
                c.getPhone(), c.getOpeningDeposit(), c.getStatus(),
                c.getBranch() == null ? null : c.getBranch().getBranchRef(),
                c.getBranch() == null ? null : c.getBranch().getName());
    }

    public List<CustomerSummaryResponse> toSummaries(List<Customer> cs) {
        return cs.stream().map(this::toSummary).toList();
    }

    public CustomerDetailResponse toDetail(Customer c) {
        return new CustomerDetailResponse(c.getCustomerRef(), c.getFirstName(), c.getLastName(), c.getEmail(),
                c.getPhone(), c.getOpeningDeposit(), c.getStatus(), c.getOnboardedAt(), c.getLastContactedAt(),
                new CustomerDetailResponse.BranchRef(c.getBranch().getBranchRef(), c.getBranch().getName()));
    }
}
