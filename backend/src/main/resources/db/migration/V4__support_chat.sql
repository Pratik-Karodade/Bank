-- Live support chat between a customer and bank staff (admins).
CREATE TABLE support_conversation (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id    BIGINT       NOT NULL,
  status         VARCHAR(8)   NOT NULL,
  assigned_admin VARCHAR(40),
  created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  updated_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT fk_conv_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
  CONSTRAINT ck_conv_status CHECK (status IN ('OPEN','CLOSED'))
);
CREATE INDEX idx_conv_customer ON support_conversation (customer_id, id);
CREATE INDEX idx_conv_status ON support_conversation (status, updated_at);

CREATE TABLE support_message (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT        NOT NULL,
  sender          VARCHAR(8)    NOT NULL,
  sender_name     VARCHAR(80)   NOT NULL,
  body            VARCHAR(1000) NOT NULL,
  sent_at         TIMESTAMP(6) WITH TIME ZONE NOT NULL,
  CONSTRAINT fk_msg_conv FOREIGN KEY (conversation_id) REFERENCES support_conversation (id),
  CONSTRAINT ck_msg_sender CHECK (sender IN ('CUSTOMER','ADMIN','SYSTEM'))
);
CREATE INDEX idx_msg_conv ON support_message (conversation_id, id);
