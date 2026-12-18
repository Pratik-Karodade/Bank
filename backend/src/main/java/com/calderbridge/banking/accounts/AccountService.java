package com.calderbridge.banking.accounts;

import com.calderbridge.banking.accounts.AccountDtos.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final BankTransactionRepository transactions;
    private final CardRepository cards;
    private final LoanRepository loans;

    public AccountService(AccountRepository accounts, BankTransactionRepository transactions,
                          CardRepository cards, LoanRepository loans) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.cards = cards;
        this.loans = loans;
    }

    // ---- customer ("user") operations: always scoped to the logged-in customer ----

    @Transactional(readOnly = true)
    public List<AccountResponse> myAccounts(Long customerId) {
        return accounts.findByCustomerIdOrderByAccountNumber(customerId).stream().map(AccountResponse::of).toList();
    }

    /** Other customers' accounts look exactly like missing ones (404), so numbers cannot be probed. */
    @Transactional(readOnly = true)
    public Page<TransactionResponse> statement(Long customerId, String accountNumber, LocalDate from, LocalDate to,
                                               int page, int size) {
        Account a = accounts.findByAccountNumberAndCustomerId(accountNumber, customerId)
                .orElseThrow(() -> notFound(accountNumber));
        Instant start = from == null ? Instant.EPOCH : from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = to == null ? Instant.parse("9999-01-01T00:00:00Z") : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Pageable pr = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt", "id"));
        return transactions.statement(a.getId(), start, end, pr).map(TransactionResponse::of);
    }

    /** All of the customer's transactions (credits and debits, every account), newest first. */
    @Transactional(readOnly = true)
    public Page<HistoryEntry> history(Long customerId, BankTransaction.Type type, LocalDate from, LocalDate to,
                                      int page, int size) {
        return transactions.history(customerId, types(type), start(from), end(to), newestFirst(page, size)).map(HistoryEntry::of);
    }

    @Transactional(readOnly = true)
    public Page<AdminHistoryEntry> ledger(BankTransaction.Type type, LocalDate from, LocalDate to, int page, int size) {
        return transactions.ledger(types(type), start(from), end(to), newestFirst(page, size)).map(AdminHistoryEntry::of);
    }

    @Transactional(readOnly = true)
    public List<HistoryEntry> recent(Long customerId) {
        return transactions.findTop5ByAccountCustomerIdOrderByOccurredAtDescIdDesc(customerId).stream().map(HistoryEntry::of).toList();
    }

    private static List<BankTransaction.Type> types(BankTransaction.Type t) {
        return t == null ? List.of(BankTransaction.Type.values()) : List.of(t);
    }
    private static Instant start(LocalDate from) {
        return from == null ? Instant.EPOCH : from.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
    private static Instant end(LocalDate to) {
        return to == null ? Instant.parse("9999-01-01T00:00:00Z") : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }
    private static Pageable newestFirst(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt", "id"));
    }

    @Transactional
    public TransferReceipt transfer(Long customerId, TransferRequest req) {
        Long fromId = accounts.idOfOwned(req.fromAccount(), customerId).orElseThrow(() -> notFound(req.fromAccount()));
        Long toId = accounts.idOf(req.toAccount()).orElseThrow(() -> new BankingException(
                HttpStatus.UNPROCESSABLE_ENTITY, "DESTINATION_NOT_FOUND", "Destination account not found"));
        if (fromId.equals(toId)) {
            throw new BankingException(HttpStatus.UNPROCESSABLE_ENTITY, "SAME_ACCOUNT", "Cannot transfer to the same account");
        }
        // Lock both rows in id order (no deadlocks) and read balances only after the lock is held.
        Map<Long, Account> locked = new HashMap<>();
        accounts.lockAllById(List.of(Math.min(fromId, toId), Math.max(fromId, toId))).forEach(a -> locked.put(a.getId(), a));
        Account from = locked.get(fromId), to = locked.get(toId);
        if (!from.isActive() || !to.isActive()) {
            throw new BankingException(HttpStatus.UNPROCESSABLE_ENTITY, "ACCOUNT_NOT_ACTIVE", "Both accounts must be active");
        }
        BigDecimal amount = req.amount();
        if (from.getBalance().compareTo(amount) < 0) {
            throw new BankingException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS", "Insufficient funds");
        }
        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        String ref = UUID.randomUUID().toString();
        Instant now = Instant.now();
        String note = req.reference() == null || req.reference().isBlank() ? "" : " - " + req.reference().strip();
        transactions.save(new BankTransaction(from, BankTransaction.Type.DEBIT, amount, from.getBalance(),
                "Transfer to " + to.getAccountNumber() + note, to.getAccountNumber(), ref, now));
        transactions.save(new BankTransaction(to, BankTransaction.Type.CREDIT, amount, to.getBalance(),
                "Transfer from " + from.getAccountNumber() + note, from.getAccountNumber(), ref, now));
        return new TransferReceipt(ref, from.getAccountNumber(), to.getAccountNumber(), amount, from.getBalance(), now);
    }

    // ---- admin: read-only views across all customers ----

    @Transactional(readOnly = true)
    public Page<AdminAccountResponse> allAccounts(int page, int size) {
        return accounts.findAll(PageRequest.of(page, size, Sort.by("accountNumber"))).map(AdminAccountResponse::of);
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> allCards(int page, int size) {
        return cards.findAll(PageRequest.of(page, size, Sort.by("cardRef"))).map(CardResponse::of);
    }

    @Transactional(readOnly = true)
    public Page<LoanResponse> allLoans(int page, int size) {
        return loans.findAll(PageRequest.of(page, size, Sort.by("loanRef"))).map(LoanResponse::of);
    }

    private static BankingException notFound(String number) {
        return new BankingException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found");
    }
}
