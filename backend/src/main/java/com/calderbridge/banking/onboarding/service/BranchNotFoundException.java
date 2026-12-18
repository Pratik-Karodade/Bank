package com.calderbridge.banking.onboarding.service;

public class BranchNotFoundException extends RuntimeException {
    public BranchNotFoundException(String ref) { super("No branch with reference " + ref); }
}
