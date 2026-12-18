package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.*;
import com.calderbridge.banking.onboarding.repository.*;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import org.apache.commons.csv.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerImportService {
    private static final List<String> REQUIRED =
            List.of("branch_ref", "first_name", "last_name", "national_insurance_number", "email");
    private static final Pattern NI = Pattern.compile("^[A-CEGHJ-PR-TW-Z][A-CEGHJ-NPR-TW-Z][0-9]{6}[A-D]$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Set<String> BAD_NI_PREFIXES = Set.of("BG", "GB", "NK", "KN", "TN", "NT", "ZZ");
    static final int MAX_ROWS = 5000;

    private final BranchRepository branches;
    private final CustomerRepository customers;
    private final BankAuditLogger audit;

    public CustomerImportService(BranchRepository branches, CustomerRepository customers, BankAuditLogger audit) {
        this.branches = branches;
        this.customers = customers;
        this.audit = audit;
    }

    /** Row-level failures are counted and reported; only a bad file as a whole throws. */
    @Transactional
    public String importCsv(String csv) {
        if (csv == null || csv.isBlank()) throw new ImportFormatException("The uploaded file was empty");
        int created = 0, skipped = 0, rejected = 0;
        List<String> problems = new ArrayList<>();
        Set<String> seenNi = new HashSet<>();

        try (CSVParser parser = CSVFormat.RFC4180.builder().setHeader().setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true).setTrim(true).setAllowMissingColumnNames(false)
                .build().parse(new StringReader(csv))) {
            Map<String, String> headerMap = new HashMap<>();
            for (String h : parser.getHeaderNames()) headerMap.put(h.trim().toLowerCase(Locale.ROOT), h);
            List<String> missing = REQUIRED.stream().filter(r -> !headerMap.containsKey(r)).toList();
            if (!missing.isEmpty()) throw new ImportFormatException("Missing required column(s): " + String.join(", ", missing));

            int rows = 0;
            for (CSVRecord rec : parser) {
                if (++rows > MAX_ROWS) throw new ImportFormatException("Too many rows (max " + MAX_ROWS + ")");
                long line = rec.getRecordNumber() + 1; // +1 for header
                Map<String, String> row = new HashMap<>();
                headerMap.forEach((k, orig) -> row.put(k, rec.isSet(orig) ? rec.get(orig) : ""));
                try {
                    Outcome o = processRow(row, seenNi);
                    switch (o.kind) {
                        case CREATED -> created++;
                        case SKIPPED -> { skipped++; problems.add("Row " + line + ": skipped - " + o.reason); }
                        case REJECTED -> { rejected++; problems.add("Row " + line + ": rejected - " + o.reason); }
                    }
                } catch (RuntimeException ex) {
                    rejected++;
                    problems.add("Row " + line + ": rejected - unexpected error (" + ex.getClass().getSimpleName() + ")");
                }
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw new ImportFormatException("The file is not valid CSV");
        }

        audit.importRun(created, skipped, rejected);
        StringBuilder sb = new StringBuilder("Import complete.\n")
                .append("created=").append(created).append('\n')
                .append("skipped=").append(skipped).append('\n')
                .append("rejected=").append(rejected).append('\n');
        problems.forEach(p -> sb.append(p).append('\n'));
        return sb.toString();
    }

    private enum Kind { CREATED, SKIPPED, REJECTED }
    private record Outcome(Kind kind, String reason) {}

    private Outcome processRow(Map<String, String> row, Set<String> seenNi) {
        String first = row.get("first_name"), last = row.get("last_name");
        if (first.isBlank() || last.isBlank()) return rej("first_name and last_name are required");
        if (first.length() > 80 || last.length() > 80) return rej("name too long");

        String ni = row.get("national_insurance_number").replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (ni.isEmpty()) return rej("national_insurance_number is required");
        if (!NI.matcher(ni).matches() || BAD_NI_PREFIXES.contains(ni.substring(0, 2))) return rej("invalid national insurance number");

        String email = row.get("email").toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(email).matches() || email.length() > 160) return rej("invalid email");

        String phone = row.getOrDefault("phone", "");
        if (phone.length() > 40) return rej("phone too long");

        BigDecimal deposit = BigDecimal.ZERO.setScale(2);
        String dep = row.getOrDefault("opening_deposit", "");
        if (!dep.isBlank()) {
            try {
                deposit = new BigDecimal(dep);
            } catch (NumberFormatException e) { return rej("invalid opening_deposit"); }
            if (deposit.signum() < 0 || deposit.scale() > 2 || deposit.precision() - deposit.scale() > 10)
                return rej("opening_deposit must be a non-negative amount with at most 2 decimals");
            deposit = deposit.setScale(2);
        }

        Optional<Branch> branch = branches.findByBranchRef(row.get("branch_ref"));
        if (branch.isEmpty()) return rej("unknown branch_ref");

        if (!seenNi.add(ni)) return new Outcome(Kind.SKIPPED, "duplicate national insurance number in file");
        if (customers.existsByNationalInsuranceNumber(ni)) return new Outcome(Kind.SKIPPED, "customer already exists");

        String ref = String.format("CUST-%05d", customers.nextCustomerSequence());
        customers.save(new Customer(ref, branch.get(), first, last, ni, email, phone.isBlank() ? null : phone, deposit));
        return new Outcome(Kind.CREATED, null);
    }

    private static Outcome rej(String reason) { return new Outcome(Kind.REJECTED, reason); }
}
