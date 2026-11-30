-- RoamClear Oracle schema: CDR store, tariffs, reconciliation output.
-- Matches the JPA entities in backend/ (ddl-auto=validate against this DDL).

CREATE TABLE tariffs (
    id              NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    visited_carrier VARCHAR2(16)  NOT NULL,
    service         VARCHAR2(8)   NOT NULL,   -- VOICE | SMS | DATA
    unit            VARCHAR2(16)  NOT NULL,   -- PER_MIN | PER_MSG | PER_MB
    rate_eur        NUMBER(10,4)  NOT NULL,
    effective_from  DATE          NOT NULL,
    CONSTRAINT uq_tariff_carrier_service UNIQUE (visited_carrier, service)
);

CREATE TABLE cdrs (
    id               NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    record_id        VARCHAR2(32)  NOT NULL,
    imsi             VARCHAR2(32),
    msisdn           VARCHAR2(32),
    home_carrier     VARCHAR2(16)  NOT NULL,
    visited_carrier  VARCHAR2(16)  NOT NULL,
    service          VARCHAR2(8)   NOT NULL,
    ts               TIMESTAMP     NOT NULL,
    settlement_month VARCHAR2(7)   NOT NULL,  -- yyyy-MM
    duration_sec     NUMBER(12)    DEFAULT 0,
    volume_kb        NUMBER(12)    DEFAULT 0,
    dest_country     VARCHAR2(64),
    amount_eur       NUMBER(12,2)  DEFAULT 0,
    rated            NUMBER(1)     DEFAULT 0  -- 1 = rated, 0 = no tariff found
);

-- Fast lookups and settlement rollups.
CREATE UNIQUE INDEX idx_cdr_record_id    ON cdrs (record_id);
CREATE INDEX idx_cdr_carrier_month       ON cdrs (home_carrier, visited_carrier, settlement_month);
CREATE INDEX idx_cdr_service_month       ON cdrs (service, settlement_month);

CREATE TABLE discrepancies (
    id           NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    run_id       VARCHAR2(16)  NOT NULL,
    type         VARCHAR2(24)  NOT NULL,      -- AMOUNT_MISMATCH | UNKNOWN_RECORD | DUPLICATE_RECORD | UNRATED
    record_id    VARCHAR2(32)  NOT NULL,
    expected_eur NUMBER(12,2),
    actual_eur   NUMBER(12,2),
    note         VARCHAR2(512),
    created_at   TIMESTAMP DEFAULT SYSTIMESTAMP
);
CREATE INDEX idx_disc_run ON discrepancies (run_id);

-- Staging table for partner settlement statements fed to pkg_settlement.flag_discrepancies.
CREATE TABLE stg_statement (
    record_id  VARCHAR2(32)  NOT NULL,
    amount_eur NUMBER(12,2)  NOT NULL
);
