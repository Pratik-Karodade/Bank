package com.calderbridge.banking.accounts;

import com.calderbridge.banking.accounts.AccountDtos.*;
import com.calderbridge.banking.onboarding.web.dto.PageResponse;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** Read-only, bank-wide views. Restricted to ROLE_ADMIN in SecurityConfig. */
@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AccountService service;

    public AdminController(AccountService service) { this.service = service; }

    @GetMapping("/accounts")
    public PageResponse<AdminAccountResponse> accounts(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.of(service.allAccounts(page, size));
    }

    @GetMapping("/cards")
    public PageResponse<CardResponse> cards(@RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.of(service.allCards(page, size));
    }

    @GetMapping("/loans")
    public PageResponse<LoanResponse> loans(@RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.of(service.allLoans(page, size));
    }

    @GetMapping("/transactions")
    public PageResponse<AdminHistoryEntry> transactions(
            @RequestParam(required = false) BankTransaction.Type type,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.of(service.ledger(type, from, to, page, size));
    }
}
