package com.calderbridge.banking.chatbot;

import com.calderbridge.banking.accounts.AccountDtos.*;
import com.calderbridge.banking.accounts.AccountService;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Rule-based assistant (no external AI service). It only ever reads the logged-in customer's data and never moves
 * money itself: for a transfer it hands back a link that pre-fills the transfer form, so the customer still reviews
 * and confirms it there.
 */
@Service
public class ChatbotService {
    public record Action(String label, String kind, String target) {}   // kind: NAVIGATE | ASK | LIVE_AGENT
    public record Reply(String reply, List<Action> actions) {}

    private static final Pattern TRANSFER = Pattern.compile(
            "(?:send|transfer|pay)\\D{0,20}?(\\d+(?:\\.\\d{1,2})?)?\\D{0,20}?(?:to\\D{0,15}?)?\\b(\\d{8})\\b");
    private static final Pattern AMOUNT = Pattern.compile("[£$]?\\s?(\\d+(?:\\.\\d{1,2})?)");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneOffset.UTC);

    private static final List<Action> MENU = List.of(
            new Action("Check my balance", "ASK", "What is my balance?"),
            new Action("Recent transactions", "ASK", "Show my recent transactions"),
            new Action("How do I send money?", "ASK", "How do I transfer money?"),
            new Action("Talk to a person", "LIVE_AGENT", ""));

    private final AccountService accounts;

    public ChatbotService(AccountService accounts) { this.accounts = accounts; }

    public Reply reply(Long customerId, String message) {
        String m = message.toLowerCase(Locale.ROOT).strip();

        Matcher t = TRANSFER.matcher(m);
        if (t.find()) return transferReply(t.group(1), t.group(2));
        if (any(m, "agent", "human", "person", "advisor", "adviser", "staff", "someone", "complain", "speak to", "talk to", "live")) {
            return new Reply("I'll connect you with a member of staff. Open the Live agent tab and send them a message.",
                    List.of(new Action("Chat with an agent", "LIVE_AGENT", "")));
        }
        if (any(m, "balance", "how much", "funds")) return balance(customerId);
        if (any(m, "history", "transaction", "recent", "last payment", "spent", "statement", "credit", "debit", "money in", "money out")) {
            return recent(customerId);
        }
        if (any(m, "transfer", "send money", "send", "pay ", "payment")) {
            return new Reply("To send money: open Transfer, pick the account to pay from, enter the 8-digit destination account number "
                    + "and the amount, then press Send money. The amount leaves your account (a debit) and arrives in theirs (a credit) straight away. "
                    + "Tip: tell me e.g. \"send 25 to 20000002\" and I'll fill the form in for you.",
                    List.of(new Action("Open Transfer", "NAVIGATE", "/transfer")));
        }
        if (any(m, "card", "loan", "mortgage", "overdraft", "limit", "block", "lost", "stolen", "fraud", "password", "close my account")) {
            return new Reply("I can't help with that one directly - it needs a member of staff. Please start a live chat and they'll sort it out.",
                    List.of(new Action("Chat with an agent", "LIVE_AGENT", "")));
        }
        if (any(m, "hello", "hi", "hey", "help", "start", "what can you")) {
            return new Reply("Hello! I can show your balances and recent activity, explain how to send money, "
                    + "or connect you with a person. What would you like to do?", MENU);
        }
        return new Reply("Sorry, I didn't understand that. Here's what I can help with:", MENU);
    }

    private Reply transferReply(String amount, String toAccount) {
        String path = "/transfer?to=" + toAccount + (amount == null ? "" : "&amount=" + amount);
        String what = amount == null ? "a transfer" : "a transfer of £" + amount;
        return new Reply("I've set up " + what + " to account " + toAccount + ". I can't send money myself - open the form, check the details "
                + "and press Send money to confirm.", List.of(new Action("Review transfer", "NAVIGATE", path)));
    }

    private Reply balance(Long customerId) {
        List<AccountResponse> list = accounts.myAccounts(customerId);
        if (list.isEmpty()) return new Reply("You don't have any accounts yet.", List.of());
        StringBuilder sb = new StringBuilder("Here are your balances:");
        BigDecimal total = BigDecimal.ZERO;
        for (AccountResponse a : list) {
            sb.append("\n• ").append(a.accountNumber()).append(" (").append(a.type().name().toLowerCase(Locale.ROOT)).append("): ").append(money(a.balance()));
            if (!"ACTIVE".equals(a.status())) sb.append(" [").append(a.status().toLowerCase(Locale.ROOT)).append("]");
            total = total.add(a.balance());
        }
        if (list.size() > 1) sb.append("\nTotal: ").append(money(total));
        return new Reply(sb.toString(), List.of(new Action("Send money", "NAVIGATE", "/transfer"),
                new Action("Full history", "NAVIGATE", "/history")));
    }

    private Reply recent(Long customerId) {
        List<HistoryEntry> list = accounts.recent(customerId);
        if (list.isEmpty()) return new Reply("There are no transactions on your accounts yet.", List.of());
        StringBuilder sb = new StringBuilder("Your latest transactions:");
        for (HistoryEntry e : list) {
            sb.append("\n• ").append(DAY.format(e.occurredAt())).append("  ")
              .append(e.type() == com.calderbridge.banking.accounts.BankTransaction.Type.CREDIT ? "+" : "-").append(money(e.amount()))
              .append("  ").append(e.description());
        }
        return new Reply(sb.toString(), List.of(new Action("See all history", "NAVIGATE", "/history")));
    }

    private static boolean any(String m, String... words) {
        for (String w : words) {
            // short words ("hi", "pay") must match whole words so "which" or "payday" don't trigger them
            if (w.length() <= 3 ? Pattern.compile("\\b" + Pattern.quote(w) + "\\b").matcher(m).find() : m.contains(w)) return true;
        }
        return false;
    }

    private static String money(BigDecimal v) { return NumberFormat.getCurrencyInstance(Locale.UK).format(v); }
}
