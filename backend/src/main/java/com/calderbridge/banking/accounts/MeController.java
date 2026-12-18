package com.calderbridge.banking.accounts;

import com.calderbridge.banking.accounts.AccountDtos.*;
import com.calderbridge.banking.auth.BankPrincipal;
import com.calderbridge.banking.onboarding.web.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** Endpoints for the logged-in customer. The customer id always comes from the session, never the request. */
@Validated
@RestController
@RequestMapping("/api/me")
public class MeController {
    private final AccountService service;

    public MeController(AccountService service) { this.service = service; }

    @GetMapping("/accounts")
    public List<AccountResponse> accounts(@AuthenticationPrincipal BankPrincipal me) {
        return service.myAccounts(me.customerId());
    }

    @GetMapping("/accounts/{accountNumber}/transactions")
    public PageResponse<TransactionResponse> statement(
            @AuthenticationPrincipal BankPrincipal me, @PathVariable String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.of(service.statement(me.customerId(), accountNumber, from, to, page, size));
    }

    @GetMapping("/transactions")
    public PageResponse<HistoryEntry> history(
            @AuthenticationPrincipal BankPrincipal me,
            @RequestParam(required = false) BankTransaction.Type type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.of(service.history(me.customerId(), type, from, to, page, size));
    }

    @PostMapping("/transfers")
    public TransferReceipt transfer(@AuthenticationPrincipal BankPrincipal me, @Valid @RequestBody TransferRequest req) {
        return service.transfer(me.customerId(), req);
    }
}
