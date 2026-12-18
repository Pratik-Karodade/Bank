package com.calderbridge.banking.onboarding.service;

public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(String ref) { super("No customer with reference " + ref); }
}
