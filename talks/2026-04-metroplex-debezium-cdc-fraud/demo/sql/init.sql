-- ============================================================
--  Fraud Detection Demo — Database Initialization
--  PostgreSQL is already configured with wal_level=logical
--  via docker-compose command flags.
-- ============================================================

-- Transfers table
CREATE TABLE IF NOT EXISTS transfers (
    id             BIGSERIAL        PRIMARY KEY,
    account_id     VARCHAR(36)      NOT NULL,
    amount         NUMERIC(15, 2)   NOT NULL,
    currency       CHAR(3)          NOT NULL DEFAULT 'USD',
    location       VARCHAR(100)     NOT NULL,
    latitude       DOUBLE PRECISION NOT NULL,
    longitude      DOUBLE PRECISION NOT NULL,
    transferred_at TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    status         VARCHAR(20)      NOT NULL DEFAULT 'COMPLETED'
);

-- Grant replication privileges to our user
ALTER ROLE debezium REPLICATION LOGIN;

-- Create publication for the pgoutput plugin.
-- Debezium will use this publication name in its connector config.
-- We scope it to the transfers table only (not FOR ALL TABLES)
-- to avoid capturing internal catalog changes.
CREATE PUBLICATION dbz_pub FOR TABLE transfers;
