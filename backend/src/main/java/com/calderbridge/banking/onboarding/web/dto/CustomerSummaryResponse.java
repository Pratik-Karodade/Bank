package com.calderbridge.banking.onboarding.web.dto;

import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import java.math.BigDecimal;

public record CustomerSummaryResponse(String customerRef, String firstName, String lastName, String email,
                                      String phone, BigDecimal openingDeposit, CustomerStatus status,
                                      String branchRef, String branchName) {}
