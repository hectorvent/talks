CREATE TABLE persons (
    id         BIGSERIAL        PRIMARY KEY,
    name       VARCHAR(120)     NOT NULL,
    email      VARCHAR(200)     NOT NULL UNIQUE,
    location   VARCHAR(100)     NOT NULL,
    latitude   DOUBLE PRECISION NOT NULL,
    longitude  DOUBLE PRECISION NOT NULL,
    created_at TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);
