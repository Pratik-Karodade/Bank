# Spec: Customer Onboarding (Calderbridge Bank)

**Status:** Implemented (v0.1.0, extended through v0.3.0) · **Scope:** branches, customers, notes, CSV import, read-only React UI.
**Added in v0.2.0 (see section 10):** customer/admin login, statements, internal transfers, admin views of accounts, cards and loans. **Still out of scope:** loan origination/approval, external payments, bureau integration.

## 1. Layout
```
backend/   Spring Boot 3.5.4, Java 21, Maven, H2, Flyway, JPA (ddl-auto=validate), springdoc 2.9.0, commons-csv
frontend/  React 19, React Router 7, TypeScript, Vite (dev proxy /api -> $API_TARGET or :8081)
docs/specs/customer-onboarding.md
```
Flow: React page → `src/api/bank.ts` (only module using `fetch`) → `/api` → controller → service → repository → H2.

## 2. Database (H2, Flyway)
`V1__schema.sql` (tables, indexes, sequence) and `V2__seed_data.sql` (**synthetic**: 18 branches, 150 customers `CUST-00001..00150`, 1–4 notes each; the first 40 customers have large deposits to stress exact-decimal totals; every 9th customer carries a fictional restricted screening note).
Default URL is in-memory (`jdbc:h2:mem:calderbridge`), so data resets on restart; `H2_URL` overrides.

| Table | Key columns |
|---|---|
| `branch` | `branch_ref` (unique, `BR-0001`), `name`, `town`, `region` (NORTH_WEST, NORTH_EAST, YORKSHIRE, MIDLANDS, WALES, SCOTLAND), `sort_code`, `opened_on` |
| `customer` | `customer_ref` (unique), `branch_id` FK NOT NULL, names, `national_insurance_number` (indexed, not DB-unique), `date_of_birth`, `email`, `phone`, `opening_deposit DECIMAL(12,2)`, `status` (ONBOARDING, ACTIVE, DORMANT, CLOSED), `sanctions_screening_note` (**restricted**), `onboarded_at`, `last_contacted_at` |
| `customer_note` | `customer_id` FK NOT NULL (cascade delete), `type` (BRANCH_VISIT, PHONE_CALL, EMAIL, KYC_CHECK), `subject`, `detail` ≤2000, `occurred_at` |
| sequence `customer_ref_seq` | starts at 151; allocates import references without collisions |

Money is `BigDecimal` / `DECIMAL` everywhere. Timestamps are UTC `Instant` (`TIMESTAMP WITH TIME ZONE`).

## 3. API (`/api`, JSON unless noted)
| Method & path | Result |
|---|---|
| GET `/branches` | 200 `BranchResponse[]`, sorted by name; includes `customerCount`, `totalOnDeposit` (one grouped SQL aggregate) |
| GET `/branches/{ref}` | 200 or 404 `BRANCH_NOT_FOUND` |
| GET `/branches/{ref}/customers` | 200 `CustomerSummaryResponse[]` (by last, first name) |
| GET `/customers?page=0&size=20&status=` | 200 `PageResponse`; sorted last name, first name; `page>=0`, `1<=size<=100` |
| GET `/customers/search?q=` | case-insensitive substring of first name, last name or email; `q` required, ≤100 chars |
| GET `/customers/{ref}` | 200 `CustomerDetailResponse` or 404 `CUSTOMER_NOT_FOUND` |
| PUT `/customers/{ref}` | body `{firstName,lastName,email,phone?,status?}`; omitted status keeps existing; returns summary |
| GET `/customers/{ref}/notes` | newest first (`occurredAt` desc) |
| POST `/customers/{ref}/notes` | body `{type,subject,detail?,occurredAt?}` → 201; `occurredAt` defaults to now |
| POST `/customers/import` | `Content-Type: text/csv` raw body → `text/plain` report |

**Shapes.** `CustomerSummaryResponse`: customerRef, firstName, lastName, email, phone, openingDeposit, status, branchRef, branchName. `CustomerDetailResponse`: customerRef, firstName, lastName, email, phone, openingDeposit, status, onboardedAt, lastContactedAt, `branch{branchRef,name}`. `BranchResponse`: branchRef, name, town, region, sortCode, openedOn, customerCount, totalOnDeposit. `NoteResponse`: id, type, subject, detail, occurredAt. `PageResponse`: items, page, size, totalElements, totalPages.

**Errors** (always JSON): `{"error":"CUSTOMER_NOT_FOUND|BRANCH_NOT_FOUND|IMPORT_FORMAT_INVALID","message":"…"}` (404/404/400) and `{"error":"VALIDATION_FAILED","fields":{"name":"reason"}}` (400) for bean validation, invalid enum values, malformed JSON, bad paging params and missing parameters.

**Validation.** firstName/lastName required ≤80; email required, valid, ≤160; phone ≤40; note subject required ≤200; detail ≤2000; note type must be a `NoteType`.

## 4. Business rules
1. The detail endpoint returns an explicit DTO. NI number, date of birth and the sanctions screening note are **never** serialized (verified by test).
2. Branch totals are exact `DECIMAL` sums computed in SQL (fixes ONB-309 float defect). Responses have scale 2.
3. A note moves `lastContactedAt` forward only; backdated notes never move it backwards.
4. New customers (import) start `ONBOARDING`. No automatic status transitions exist.
5. Audit: SLF4J logger `BANK_AUDIT` (`LIST|VIEW|CREATE|UPDATE|IMPORT`). It is application logging, not an immutable actor-attributed trail.

## 5. CSV import
Raw RFC 4180 body (quoted fields supported, max 5000 rows). Required headers (case-insensitive): `branch_ref, first_name, last_name, national_insurance_number, email`; optional `phone, opening_deposit`. Missing header, empty or unparsable file → 400 `IMPORT_FORMAT_INVALID`.
Per row, in order: names required → NI normalised (strip non-alphanumerics, uppercase) and format-checked → email valid → phone ≤40 → deposit non-negative, ≤2 decimals → branch exists. Failures are **rejected**. A duplicate NI within the file or already in the DB is **skipped**. Otherwise a customer is created (`CUST-%05d` from the sequence, lowercase email, status ONBOARDING).
Response: `Import complete.` then `created=N`, `skipped=N`, `rejected=N` and one `Row L: rejected|skipped - reason` line per problem (line numbers include the header). No row is silently dropped; NI numbers are never echoed.

## 6. Security
Superseded by section 10: the open mode and HTTP Basic users were removed; every `/api` route except `/api/auth/**` now requires a session.

## 7. Frontend
- Routes: `/` customers list, `/customers/:customerRef` detail. Header with brand link and Customers nav.
- List: heading, labelled search box, Search/Clear, status filter (Everyone, Onboarding, Active, Dormant, Closed), table (Name `last, first` linked, Branch, Opening deposit, Status badge). First load = page 0, size 20. Filter change and search reset to page 0. Search shows unpaginated matches and hides the status filter. Previous/Next + "Page x of y" when `totalPages > 1`. Loading, empty and error states. Aborted requests never overwrite state.
- Detail: back link; name; branch + ref; email (mailto), phone, deposit, status, onboarded and last-contacted dates; branch summary (customer count, total deposit; failure is non-fatal); notes list (type, date, subject, detail) with empty state; distinct "not found" message on 404.
- Formatting: GBP/`en-GB` money, `dd/mm/yyyy` dates, `—` for missing. No edit, note-creation or import UI.
- Styling: plain CSS, restrained branch-operations look, responsive below 40rem.

## 8. Acceptance tests (implemented in `backend/src/test/.../ApiIntegrationTest`, run on real H2 + Flyway)
Branches (18, sorted, totals equal SQL `SUM` per branch) · unknown branch 404 · default page (0/20/150/8) · status filter and invalid status/size → 400 · case-insensitive search · detail omits restricted fields and 404 · PUT keeps omitted status, rejects invalid input without partial update · notes newest-first, backdated note keeps `lastContactedAt`, invalid type 400 · import counts (created/skipped/rejected), quoted CSV, missing header and empty body → 400. Plus `BranchServiceTest` for the exact-decimal regression.
Not automated: browser UI behaviour (verified only via build + proxied API smoke test), secured-mode role checks.

## 9. Known limitations / future work
- No frontend tests; no Testcontainers (H2 only; SQL uses H2 syntax such as `NEXT VALUE FOR`, so switching DBs needs migration changes).
- Secured mode has no UI login and only two static users.
- Import is single-transaction and synchronous.
- Lending (applications, stages, credit score, ≥£50,000 sign-off, immutable stage audit) is **not implemented**; it needs `docs/specs/loan-origination.md` with approved stage graph, product catalogue, in-flight definition, credit-score source and manager-grade definition first.

## 10. Authentication, accounts, transfers (v0.2.0)
**Auth.** `POST /api/auth/login {username,password,role: USER|ADMIN}` → 200 `{username,role,customerRef?,displayName}`; wrong password, unknown user or wrong portal all return the same 401 `INVALID_CREDENTIALS`; 429 `TOO_MANY_ATTEMPTS` after 5 failures. `GET /api/auth/me`, `POST /api/auth/logout`. Cookie session, CSRF cookie `XSRF-TOKEN` echoed as `X-XSRF-TOKEN` on writes (login is exempt). Table `app_user` (role USER links to exactly one customer; ADMIN to none). Demo users are created by `UserBootstrap` when the table is empty.

**Access.** `/api/me/**` USER only (customer id taken from the session, never the request). `/api/admin/**`, `/api/customers/**`, `/api/branches/**`, Swagger: ADMIN only. Anonymous 401, wrong role 403.

**Data (V3).** `account` (8-digit number, CURRENT/SAVINGS, balance ≥ 0, ACTIVE/CLOSED), `bank_transaction` (CREDIT/DEBIT, amount > 0, `balance_after`, `transfer_ref`), `card` (**last four digits only**, limit, balance), `loan` (product, principal, outstanding, rate, term, status). Seed: current account per customer (20000001..), savings for every 3rd, a card for every 2nd, a loan for every 5th; balances equal the sum of seeded transactions (tested).

| API | Result |
|---|---|
| GET `/api/me/accounts` | own accounts |
| GET `/api/me/accounts/{no}/transactions?from&to&page&size` | statement, newest first; someone else's account = 404 |
| POST `/api/me/transfers {fromAccount,toAccount,amount,reference?}` | receipt; errors `ACCOUNT_NOT_FOUND` 404, `DESTINATION_NOT_FOUND`/`SAME_ACCOUNT`/`INSUFFICIENT_FUNDS`/`ACCOUNT_NOT_ACTIVE` 422, `VALIDATION_FAILED` 400 (amount ≥ 0.01, ≤ 2 dp) |
| GET `/api/admin/accounts` `/cards` `/loans` `?page&size` | paged, with customer ref and name |

**Transfer rules.** One transaction; both rows locked `FOR UPDATE` in id order; balance read after the lock; no overdraft; writes a DEBIT and a CREDIT sharing `transfer_ref`.

**Frontend.** `/login` (two tabs), customer: `/accounts`, `/accounts/:no`, `/transfer`; admin: `/admin/accounts|cards|loans`, `/customers`. Route guards are UX only; the server enforces access.

**Limitations.** No idempotency key on transfers (a double click can send twice; the button is disabled while sending). Transfers are internal only, no limits or fraud checks. Login throttling is in-memory and per node. No password change/reset, MFA or audit of logins. Admins cannot change data via the new views. Customers cannot see their own cards or loans.

## 11. Transaction history, chatbot, live support chat (v0.3.0)
**History.** `GET /api/me/transactions?type=CREDIT|DEBIT&from&to&page&size` lists every transaction across all of the customer's accounts, newest first (`HistoryEntry`: id, accountNumber, type, amount, balanceAfter, description, counterparty, transferRef, occurredAt). A transfer appears as a DEBIT for the sender and a CREDIT for the receiver (written in one DB transaction, see section 10). `GET /api/admin/transactions` (same filters) is the bank-wide ledger with customer ref and name. Invalid `type` = 400 `VALIDATION_FAILED`.

**Chatbot.** `POST /api/me/chatbot {message ≤500}` → `{reply, actions[{label, kind NAVIGATE|ASK|LIVE_AGENT, target}]}`. Rule-based keyword matching (no external AI service). Answers balance and recent-transactions questions from the caller's own data only, explains transfers, and routes card/loan/fraud/"talk to a person" requests to live chat. "send 25 to 20000002" returns a NAVIGATE action to `/transfer?to=20000002&amount=25` that **pre-fills** the form; the bot never moves money, the customer confirms on the form.

**Live support chat (V4: `support_conversation`, `support_message`).** One OPEN conversation per customer at a time (row-locked on create). Sender is CUSTOMER, ADMIN or SYSTEM (queue / closed notices). Delivery is HTTP polling with an `after=<last message id>` cursor (UI: 2.5 s customer, 2 s thread, 4 s inbox; paused while the tab is hidden), so a poll returns only new rows.

| API | Result |
|---|---|
| GET `/api/me/support?after=` | `{conversationId, status, agent, messages}` for the customer's latest conversation (nulls if none) |
| POST `/api/me/support/messages {body ≤1000}` | 201; opens a new conversation if the latest is closed or absent |
| POST `/api/me/support/close` | 204; customer ends the chat |
| GET `/api/admin/support/conversations?status=OPEN\|CLOSED` | inbox, most recently active first, with `waitingForAgent` |
| GET `/api/admin/support/conversations/{id}?after=` | transcript; unknown id 404 `CONVERSATION_NOT_FOUND` |
| POST `/api/admin/support/conversations/{id}/messages` | 201; closed chat = 422 `CONVERSATION_CLOSED` |
| POST `/api/admin/support/conversations/{id}/close` | 204 |

Customers can only reach their own conversation (id comes from the session). **Frontend:** `/history`, `/admin/transactions`, `/admin/support`, and a floating "Help" widget (Assistant / Live agent tabs) for customers. **Limitations:** polling not WebSocket/SSE (up to ~2.5 s latency); no typing indicators, read receipts, staff assignment/transfer or transcript retention policy; any admin can answer any chat; the chatbot has no memory or free-text understanding beyond keywords. Tests: `HistoryChatbotSupportTest`.
