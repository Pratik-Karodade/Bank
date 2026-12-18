CREATE TABLE branch (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  branch_ref  VARCHAR(16)  NOT NULL,
  name        VARCHAR(200) NOT NULL,
  town        VARCHAR(80),
  region      VARCHAR(20)  NOT NULL,
  sort_code   VARCHAR(8),
  opened_on   DATE,
  created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT uk_branch_ref UNIQUE (branch_ref)
);

CREATE TABLE customer (
  id                        BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_ref              VARCHAR(16)   NOT NULL,
  branch_id                 BIGINT        NOT NULL,
  first_name                VARCHAR(80)   NOT NULL,
  last_name                 VARCHAR(80)   NOT NULL,
  national_insurance_number VARCHAR(16),
  date_of_birth             DATE,
  email                     VARCHAR(160)  NOT NULL,
  phone                     VARCHAR(40),
  opening_deposit           DECIMAL(12,2) NOT NULL,
  status                    VARCHAR(20)   NOT NULL,
  sanctions_screening_note  VARCHAR(500),
  onboarded_at              TIMESTAMP(6) WITH TIME ZONE,
  last_contacted_at         TIMESTAMP(6) WITH TIME ZONE,
  created_at                TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT uk_customer_ref UNIQUE (customer_ref),
  CONSTRAINT fk_customer_branch FOREIGN KEY (branch_id) REFERENCES branch (id)
);
CREATE INDEX idx_customer_last_name ON customer (last_name);
CREATE INDEX idx_customer_branch    ON customer (branch_id);
CREATE INDEX idx_customer_status    ON customer (status);
CREATE INDEX idx_customer_ni        ON customer (national_insurance_number);

CREATE TABLE customer_note (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT        NOT NULL,
  type        VARCHAR(20)   NOT NULL,
  subject     VARCHAR(200)  NOT NULL,
  detail      VARCHAR(2000),
  occurred_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT fk_note_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE
);
CREATE INDEX idx_note_customer ON customer_note (customer_id);
CREATE INDEX idx_note_occurred ON customer_note (occurred_at);

-- Collision-free customer reference allocation (seed uses CUST-00001..00150).
CREATE SEQUENCE customer_ref_seq START WITH 151 INCREMENT BY 1;
