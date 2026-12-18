package com.calderbridge.banking.accounts;

import org.springframework.http.HttpStatus;

/** A business-rule failure with a stable error code that the API returns as JSON. */
public class BankingException extends RuntimeException {
    private final String code;
    private final HttpStatus status;

    public BankingException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
}
