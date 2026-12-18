package com.calderbridge.banking.onboarding.web.dto;

import com.calderbridge.banking.onboarding.domain.Region;
import java.math.BigDecimal;
import java.time.LocalDate;

public record BranchResponse(String branchRef, String name, String town, Region region, String sortCode,
                             LocalDate openedOn, long customerCount, BigDecimal totalOnDeposit) {}
