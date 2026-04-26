-- Baseline schema for British Auction RFQ System.

CREATE TABLE users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    email           VARCHAR(160) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    name            VARCHAR(160) NOT NULL,
    role            VARCHAR(16)  NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    CONSTRAINT chk_users_role CHECK (role IN ('BUYER','SUPPLIER'))
) ENGINE=InnoDB;

CREATE TABLE rfqs (
    id                       BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference_id             VARCHAR(64)  NOT NULL UNIQUE,
    name                     VARCHAR(255) NOT NULL,
    buyer_id                 BIGINT       NOT NULL,
    bid_start_at             DATETIME(6)  NOT NULL,
    bid_close_at             DATETIME(6)  NOT NULL,
    original_bid_close_at    DATETIME(6)  NOT NULL,
    forced_bid_close_at      DATETIME(6)  NOT NULL,
    pickup_date              DATE         NULL,
    status                   VARCHAR(16)  NOT NULL,
    british_auction_enabled  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at               DATETIME(6)  NOT NULL,
    CONSTRAINT fk_rfqs_buyer FOREIGN KEY (buyer_id) REFERENCES users(id),
    CONSTRAINT chk_rfqs_status CHECK (status IN ('DRAFT','ACTIVE','CLOSED','FORCE_CLOSED'))
) ENGINE=InnoDB;

CREATE INDEX ix_rfqs_status_close ON rfqs(status, bid_close_at);
CREATE INDEX ix_rfqs_status_forced ON rfqs(status, forced_bid_close_at);

CREATE TABLE auction_configs (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id                      BIGINT NOT NULL UNIQUE,
    trigger_window_minutes      INT    NOT NULL,
    extension_duration_minutes  INT    NOT NULL,
    CONSTRAINT fk_ac_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE,
    CONSTRAINT chk_ac_window  CHECK (trigger_window_minutes > 0),
    CONSTRAINT chk_ac_ext     CHECK (extension_duration_minutes > 0)
) ENGINE=InnoDB;

CREATE TABLE auction_config_triggers (
    auction_config_id BIGINT      NOT NULL,
    trigger_type      VARCHAR(32) NOT NULL,
    PRIMARY KEY (auction_config_id, trigger_type),
    CONSTRAINT fk_act_cfg   FOREIGN KEY (auction_config_id) REFERENCES auction_configs(id) ON DELETE CASCADE,
    CONSTRAINT chk_act_type CHECK (trigger_type IN ('BID_RECEIVED','ANY_RANK_CHANGE','L1_RANK_CHANGE'))
) ENGINE=InnoDB;

CREATE TABLE bids (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id                BIGINT         NOT NULL,
    supplier_id           BIGINT         NOT NULL,
    carrier_name          VARCHAR(160)   NOT NULL,
    freight_charges       DECIMAL(14,2)  NOT NULL,
    origin_charges        DECIMAL(14,2)  NOT NULL,
    destination_charges   DECIMAL(14,2)  NOT NULL,
    total_amount          DECIMAL(14,2)  NOT NULL,
    transit_time_hours    INT            NOT NULL,
    quote_validity_until  DATETIME(6)    NOT NULL,
    submitted_at          DATETIME(6)    NOT NULL,
    CONSTRAINT fk_bids_rfq      FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_bids_supplier FOREIGN KEY (supplier_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE INDEX ix_bids_rfq_supplier_time ON bids(rfq_id, supplier_id, submitted_at DESC);
CREATE INDEX ix_bids_rfq_total        ON bids(rfq_id, total_amount);

CREATE TABLE auction_extensions (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id              BIGINT       NOT NULL,
    triggered_by_bid_id BIGINT       NULL,
    trigger_reason      VARCHAR(64)  NOT NULL,
    extended_from       DATETIME(6)  NOT NULL,
    extended_to         DATETIME(6)  NOT NULL,
    created_at          DATETIME(6)  NOT NULL,
    CONSTRAINT fk_ax_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_ax_bid FOREIGN KEY (triggered_by_bid_id) REFERENCES bids(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE INDEX ix_ax_rfq_created ON auction_extensions(rfq_id, created_at DESC);

CREATE TABLE activity_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id          BIGINT       NOT NULL,
    event_type      VARCHAR(32)  NOT NULL,
    actor_user_id   BIGINT       NULL,
    description     VARCHAR(500) NOT NULL,
    metadata_json   TEXT         NULL,
    created_at      DATETIME(6)  NOT NULL,
    CONSTRAINT fk_al_rfq   FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_al_actor FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_al_event CHECK (event_type IN ('BID_SUBMITTED','EXTENSION','EXTENSION_SKIPPED','ACTIVATED','CLOSED','FORCE_CLOSED','RFQ_CREATED'))
) ENGINE=InnoDB;

CREATE INDEX ix_al_rfq_created ON activity_logs(rfq_id, created_at DESC);
