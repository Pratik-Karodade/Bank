package com.calderbridge.banking.onboarding.domain;

public enum CustomerStatus {
    ONBOARDING, // identity checks unfinished
    ACTIVE,
    DORMANT,    // no movement for 12 months (no scheduler implemented)
    CLOSED
}
