CREATE TABLE transfers (
    id             BIGSERIAL        PRIMARY KEY,
    person_id      BIGINT           NOT NULL REFERENCES persons(id),
    amount         NUMERIC(15, 2)   NOT NULL,
    currency       VARCHAR(3)       NOT NULL DEFAULT 'USD',
    location       VARCHAR(100)     NOT NULL,
    latitude       DOUBLE PRECISION NOT NULL,
    longitude      DOUBLE PRECISION NOT NULL,
    transferred_at TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    status         VARCHAR(20)      NOT NULL DEFAULT 'COMPLETED'
);

CREATE INDEX idx_transfers_person_id      ON transfers(person_id);
CREATE INDEX idx_transfers_transferred_at ON transfers(transferred_at DESC);
