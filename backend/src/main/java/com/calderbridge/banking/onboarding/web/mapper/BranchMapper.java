package com.calderbridge.banking.onboarding.web.mapper;

import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.repository.BranchTotals;
import com.calderbridge.banking.onboarding.web.dto.BranchResponse;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class BranchMapper {
    public BranchResponse toResponse(Branch b, BranchTotals t) {
        long count = t == null ? 0 : t.customerCount();
        BigDecimal total = t == null ? BigDecimal.ZERO.setScale(2) : t.totalOnDeposit().setScale(2);
        return new BranchResponse(b.getBranchRef(), b.getName(), b.getTown(), b.getRegion(),
                b.getSortCode(), b.getOpenedOn(), count, total);
    }
}
