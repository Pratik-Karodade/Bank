package com.calderbridge.banking.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.calderbridge.banking.onboarding.web.mapper.BranchMapper;
import com.calderbridge.banking.onboarding.repository.BranchTotals;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BranchServiceTest {
    /** ONB-309 regression: values that a binary32 float accumulator cannot represent exactly. */
    @Test void exactDecimalTotalIsPreserved() {
        BigDecimal exact = new BigDecimal("1005589.27");
        var r = new BranchMapper().toResponse(branchStub(), new BranchTotals(1L, 3, exact));
        assertThat(r.totalOnDeposit()).isEqualByComparingTo("1005589.27");
        assertThat(r.totalOnDeposit().scale()).isEqualTo(2);
        float f = 0f;
        for (String s : new String[]{"999999.99", "5589.28"}) f += Float.parseFloat(s);
        assertThat(new BigDecimal(f).setScale(2, java.math.RoundingMode.HALF_UP)).isNotEqualByComparingTo("1005589.27");
    }

    private com.calderbridge.banking.onboarding.domain.Branch branchStub() {
        try {
            var c = com.calderbridge.banking.onboarding.domain.Branch.class.getDeclaredConstructor();
            c.setAccessible(true);
            return c.newInstance();
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
}
