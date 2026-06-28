CREATE TABLE fraud_alerts (
    id               BIGSERIAL        PRIMARY KEY,
    alert_type       VARCHAR(30)      NOT NULL,  -- HIGH_AMOUNT | IMPOSSIBLE_TRAVEL
    transfer_id      BIGINT           NOT NULL REFERENCES transfers(id),
    person_id        BIGINT           NOT NULL REFERENCES persons(id),
    person_name      VARCHAR(120)     NOT NULL,
    amount           NUMERIC(15, 2),
    from_location    VARCHAR(100),
    to_location      VARCHAR(100),
    distance_km      DOUBLE PRECISION,
    speed_kmh        DOUBLE PRECISION,
    elapsed_seconds  DOUBLE PRECISION,
    detail           TEXT             NOT NULL,
    detected_at      TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_fraud_alerts_detected_at ON fraud_alerts(detected_at DESC);
CREATE INDEX idx_fraud_alerts_person_id   ON fraud_alerts(person_id);
