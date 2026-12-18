package com.calderbridge.banking.onboarding.repository;

import java.math.BigDecimal;

/** Exact aggregate for one branch (SQL DECIMAL sum, never floating point). */
public record BranchTotals(Long branchId, long customerCount, BigDecimal totalOnDeposit) {}
