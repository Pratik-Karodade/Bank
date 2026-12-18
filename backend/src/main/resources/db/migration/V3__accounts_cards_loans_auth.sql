-- Synthetic demo data. Card numbers are never stored in full: only the last four digits.

CREATE TABLE app_user (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(40)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role          VARCHAR(10)  NOT NULL,
  customer_id   BIGINT,
  CONSTRAINT uk_app_user_username UNIQUE (username),
  CONSTRAINT uk_app_user_customer UNIQUE (customer_id),
  CONSTRAINT fk_app_user_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
  CONSTRAINT ck_app_user_role CHECK (role IN ('USER','ADMIN')),
  CONSTRAINT ck_app_user_link CHECK ((role = 'USER' AND customer_id IS NOT NULL) OR (role = 'ADMIN' AND customer_id IS NULL))
);

CREATE TABLE account (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  account_number VARCHAR(8)    NOT NULL,
  customer_id    BIGINT        NOT NULL,
  type           VARCHAR(10)   NOT NULL,
  balance        DECIMAL(14,2) NOT NULL,
  status         VARCHAR(10)   NOT NULL,
  opened_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT uk_account_number UNIQUE (account_number),
  CONSTRAINT fk_account_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
  CONSTRAINT ck_account_balance CHECK (balance >= 0)
);
CREATE INDEX idx_account_customer ON account (customer_id);

CREATE TABLE bank_transaction (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  account_id   BIGINT        NOT NULL,
  type         VARCHAR(6)    NOT NULL,
  amount       DECIMAL(14,2) NOT NULL,
  balance_after DECIMAL(14,2) NOT NULL,
  description  VARCHAR(200)  NOT NULL,
  counterparty VARCHAR(8),
  transfer_ref VARCHAR(36),
  occurred_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT fk_tx_account FOREIGN KEY (account_id) REFERENCES account (id),
  CONSTRAINT ck_tx_amount CHECK (amount > 0),
  CONSTRAINT ck_tx_type CHECK (type IN ('CREDIT','DEBIT'))
);
CREATE INDEX idx_tx_account_time ON bank_transaction (account_id, occurred_at);

CREATE TABLE card (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  card_ref     VARCHAR(16)   NOT NULL,
  customer_id  BIGINT        NOT NULL,
  last4        VARCHAR(4)    NOT NULL,
  network      VARCHAR(12)   NOT NULL,
  credit_limit DECIMAL(12,2) NOT NULL,
  balance      DECIMAL(12,2) NOT NULL,
  status       VARCHAR(12)   NOT NULL,
  expires_on   DATE          NOT NULL,
  CONSTRAINT uk_card_ref UNIQUE (card_ref),
  CONSTRAINT fk_card_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
);
CREATE INDEX idx_card_customer ON card (customer_id);

CREATE TABLE loan (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  loan_ref      VARCHAR(16)   NOT NULL,
  customer_id   BIGINT        NOT NULL,
  product       VARCHAR(12)   NOT NULL,
  principal     DECIMAL(14,2) NOT NULL,
  outstanding   DECIMAL(14,2) NOT NULL,
  interest_rate DECIMAL(5,2)  NOT NULL,
  term_months   INT           NOT NULL,
  status        VARCHAR(12)   NOT NULL,
  started_on    DATE          NOT NULL,
  CONSTRAINT uk_loan_ref UNIQUE (loan_ref),
  CONSTRAINT fk_loan_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
);
CREATE INDEX idx_loan_customer ON loan (customer_id);

-- Current account for every customer (8-digit numbers 20000001..).
INSERT INTO account (account_number, customer_id, type, balance, status, opened_at)
SELECT CAST(20000000 + c.id AS VARCHAR), c.id, 'CURRENT', c.opening_deposit + 1372.50,
       CASE WHEN c.status = 'CLOSED' THEN 'CLOSED' ELSE 'ACTIVE' END, c.created_at
FROM customer c;

-- Savings account for every third customer.
INSERT INTO account (account_number, customer_id, type, balance, status, opened_at)
SELECT CAST(30000000 + c.id AS VARCHAR), c.id, 'SAVINGS', CAST(1000 + c.id * 10 AS DECIMAL(14,2)),
       CASE WHEN c.status = 'CLOSED' THEN 'CLOSED' ELSE 'ACTIVE' END, c.created_at
FROM customer c WHERE MOD(c.id, 3) = 0;

-- Statement history. Current accounts: balance = opening deposit + 1500.00 - 42.50 - 85.00.
INSERT INTO bank_transaction (account_id, type, amount, balance_after, description, occurred_at)
SELECT a.id, 'CREDIT', c.opening_deposit, c.opening_deposit, 'Opening deposit', TIMESTAMP WITH TIME ZONE '2025-01-02 09:00:00+00'
FROM account a JOIN customer c ON c.id = a.customer_id WHERE a.type = 'CURRENT';
INSERT INTO bank_transaction (account_id, type, amount, balance_after, description, occurred_at)
SELECT a.id, 'CREDIT', 1500.00, c.opening_deposit + 1500.00, 'Salary - Example Employer Ltd', TIMESTAMP WITH TIME ZONE '2025-02-01 09:00:00+00'
FROM account a JOIN customer c ON c.id = a.customer_id WHERE a.type = 'CURRENT';
INSERT INTO bank_transaction (account_id, type, amount, balance_after, description, occurred_at)
SELECT a.id, 'DEBIT', 42.50, c.opening_deposit + 1457.50, 'Card purchase - Supermarket', TIMESTAMP WITH TIME ZONE '2025-02-03 12:30:00+00'
FROM account a JOIN customer c ON c.id = a.customer_id WHERE a.type = 'CURRENT';
INSERT INTO bank_transaction (account_id, type, amount, balance_after, description, occurred_at)
SELECT a.id, 'DEBIT', 85.00, c.opening_deposit + 1372.50, 'Direct debit - Utilities', TIMESTAMP WITH TIME ZONE '2025-02-05 06:00:00+00'
FROM account a JOIN customer c ON c.id = a.customer_id WHERE a.type = 'CURRENT';
INSERT INTO bank_transaction (account_id, type, amount, balance_after, description, occurred_at)
SELECT a.id, 'CREDIT', a.balance, a.balance, 'Opening deposit', TIMESTAMP WITH TIME ZONE '2025-01-02 09:00:00+00'
FROM account a WHERE a.type = 'SAVINGS';

-- Credit cards for every second customer.
INSERT INTO card (card_ref, customer_id, last4, network, credit_limit, balance, status, expires_on)
SELECT 'CARD-' || LPAD(CAST(c.id AS VARCHAR), 5, '0'), c.id,
       LPAD(CAST(MOD(c.id * 7919, 10000) AS VARCHAR), 4, '0'),
       CASE WHEN MOD(c.id, 4) = 0 THEN 'VISA' ELSE 'MASTERCARD' END,
       CAST(1000 + MOD(c.id, 10) * 500 AS DECIMAL(12,2)),
       CAST(MOD(c.id * 131, 900) AS DECIMAL(12,2)),
       CASE WHEN c.status = 'CLOSED' THEN 'CANCELLED' WHEN MOD(c.id, 17) = 0 THEN 'BLOCKED' ELSE 'ACTIVE' END,
       DATE '2028-06-30'
FROM customer c WHERE MOD(c.id, 2) = 0;

-- Loans for every fifth customer.
INSERT INTO loan (loan_ref, customer_id, product, principal, outstanding, interest_rate, term_months, status, started_on)
SELECT 'LOAN-' || LPAD(CAST(c.id AS VARCHAR), 5, '0'), c.id,
       CASE MOD(c.id, 3) WHEN 0 THEN 'PERSONAL' WHEN 1 THEN 'CAR' ELSE 'MORTGAGE' END,
       CASE MOD(c.id, 3) WHEN 2 THEN CAST(150000 AS DECIMAL(14,2)) ELSE CAST(5000 + MOD(c.id, 10) * 2500 AS DECIMAL(14,2)) END,
       CASE WHEN MOD(c.id, 10) = 0 THEN CAST(0 AS DECIMAL(14,2))
            WHEN MOD(c.id, 3) = 2 THEN CAST(120000 AS DECIMAL(14,2))
            ELSE CAST(3000 + MOD(c.id, 10) * 1000 AS DECIMAL(14,2)) END,
       CAST(3.5 + MOD(c.id, 6) * 0.5 AS DECIMAL(5,2)),
       CASE MOD(c.id, 3) WHEN 2 THEN 300 WHEN 1 THEN 60 ELSE 36 END,
       CASE WHEN MOD(c.id, 10) = 0 THEN 'PAID_OFF' WHEN MOD(c.id, 15) = 0 THEN 'IN_ARREARS' ELSE 'ACTIVE' END,
       DATE '2024-03-01'
FROM customer c WHERE MOD(c.id, 5) = 0;
