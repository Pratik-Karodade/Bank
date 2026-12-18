package com.calderbridge.banking.accounts;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class AccountDtos {
    private AccountDtos() {}

    public record AccountResponse(String accountNumber, AccountType type, BigDecimal balance, String status, Instant openedAt) {
        static AccountResponse of(Account a) {
            return new AccountResponse(a.getAccountNumber(), a.getType(), a.getBalance(), a.getStatus(), a.getOpenedAt());
        }
    }

    public record TransactionResponse(Long id, BankTransaction.Type type, BigDecimal amount, BigDecimal balanceAfter,
                                      String description, String counterparty, Instant occurredAt) {
        static TransactionResponse of(BankTransaction t) {
            return new TransactionResponse(t.getId(), t.getType(), t.getAmount(), t.getBalanceAfter(),
                    t.getDescription(), t.getCounterparty(), t.getOccurredAt());
        }
    }

    public record TransferRequest(
            @NotBlank @Pattern(regexp = "\\d{8}", message = "must be an 8-digit account number") String fromAccount,
            @NotBlank @Pattern(regexp = "\\d{8}", message = "must be an 8-digit account number") String toAccount,
            @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01")
            @Digits(integer = 12, fraction = 2, message = "at most 2 decimal places") BigDecimal amount,
            @Size(max = 100) String reference) {}

    public record TransferReceipt(String transferRef, String fromAccount, String toAccount, BigDecimal amount,
                                  BigDecimal fromBalanceAfter, Instant occurredAt) {}

    public record AdminAccountResponse(String accountNumber, AccountType type, BigDecimal balance, String status,
                                       String customerRef, String customerName) {
        static AdminAccountResponse of(Account a) {
            var c = a.getCustomer();
            return new AdminAccountResponse(a.getAccountNumber(), a.getType(), a.getBalance(), a.getStatus(),
                    c.getCustomerRef(), c.getFirstName() + " " + c.getLastName());
        }
    }

    public record CardResponse(String cardRef, String maskedNumber, String network, BigDecimal creditLimit,
                               BigDecimal balance, String status, LocalDate expiresOn, String customerRef, String customerName) {
        static CardResponse of(Card k) {
            var c = k.getCustomer();
            return new CardResponse(k.getCardRef(), "**** **** **** " + k.getLast4(), k.getNetwork(), k.getCreditLimit(),
                    k.getBalance(), k.getStatus(), k.getExpiresOn(), c.getCustomerRef(), c.getFirstName() + " " + c.getLastName());
        }
    }

    public record LoanResponse(String loanRef, String product, BigDecimal principal, BigDecimal outstanding,
                               BigDecimal interestRate, int termMonths, String status, LocalDate startedOn,
                               String customerRef, String customerName) {
        static LoanResponse of(Loan l) {
            var c = l.getCustomer();
            return new LoanResponse(l.getLoanRef(), l.getProduct(), l.getPrincipal(), l.getOutstanding(), l.getInterestRate(),
                    l.getTermMonths(), l.getStatus(), l.getStartedOn(), c.getCustomerRef(), c.getFirstName() + " " + c.getLastName());
        }
    }

    /** One row of the customer-wide history (all accounts). */
    public record HistoryEntry(Long id, String accountNumber, BankTransaction.Type type, BigDecimal amount,
                               BigDecimal balanceAfter, String description, String counterparty, String transferRef,
                               Instant occurredAt) {
        static HistoryEntry of(BankTransaction t) {
            return new HistoryEntry(t.getId(), t.getAccount().getAccountNumber(), t.getType(), t.getAmount(),
                    t.getBalanceAfter(), t.getDescription(), t.getCounterparty(), t.getTransferRef(), t.getOccurredAt());
        }
    }

    public record AdminHistoryEntry(Long id, String accountNumber, String customerRef, String customerName,
                                    BankTransaction.Type type, BigDecimal amount, String description,
                                    String counterparty, String transferRef, Instant occurredAt) {
        static AdminHistoryEntry of(BankTransaction t) {
            var a = t.getAccount(); var c = a.getCustomer();
            return new AdminHistoryEntry(t.getId(), a.getAccountNumber(), c.getCustomerRef(),
                    c.getFirstName() + " " + c.getLastName(), t.getType(), t.getAmount(), t.getDescription(),
                    t.getCounterparty(), t.getTransferRef(), t.getOccurredAt());
        }
    }
}
