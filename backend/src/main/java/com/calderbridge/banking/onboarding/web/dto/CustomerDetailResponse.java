package com.calderbridge.banking.onboarding.web.dto;

import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** Explicit allowlist. Deliberately excludes NI number, date of birth and sanctions screening note. */
public record CustomerDetailResponse(String customerRef, String firstName, String lastName, String email,
                                     String phone, BigDecimal openingDeposit, CustomerStatus status,
                                     Instant onboardedAt, Instant lastContactedAt, BranchRef branch) {
    public record BranchRef(String branchRef, String name) {}
}
