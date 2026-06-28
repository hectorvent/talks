# Demo: Real-Time Fraud Detection (Debezium + PostgreSQL CDC)

Goal: clone this repo and watch live fraud detection in the console in under five minutes.

A plain-Java app captures inserts on the `transfers` table directly from the PostgreSQL WAL using the Debezium Embedded Engine, then prints fraud alerts as they happen. No Kafka, no web server.

## Prerequisites

Pinned versions used for this talk:

- Java 17 (Temurin 17)
- Maven 3.9.x
- Docker with Docker Compose v2 (running)

Check your versions:

```bash
java -version
mvn -version
docker compose version
```

## Environment variables

None required. No cloud account or credentials are needed; everything runs locally.

Postgres credentials are baked into `docker-compose.yml` and `sql/init.sql` for the demo:

- user `debezium`, password `debezium`, database `frauddb`, port `5432`

These are throwaway demo values. Do not reuse them anywhere real.

## Run it

```bash
# 1. Start PostgreSQL 17 with logical replication (schema loads from sql/init.sql)
docker compose up -d

# 2. Run the engine + transaction simulator
mvn exec:java
```

The simulator generates normal and fraudulent transfers. Fraud alerts print to the console in real time. Stop with Ctrl+C.

## Fraud rules

1. **High Amount:** flags any transfer over $10,000.
2. **Impossible Travel:** flags an account seen in two locations too fast to be real (> 900 km/h).

## Stop and reset

```bash
# Stop the app with Ctrl+C, then tear down Postgres
docker compose down

# Wipe Postgres data (fresh start)
docker compose down -v
```

The app also clears its Debezium offset and schema-history files on startup, so each run begins clean.

## Troubleshooting

- App cannot connect to Postgres: confirm the container is healthy with `docker compose ps`.
- Port 5432 in use: stop the conflicting process, or change the mapped port in `docker-compose.yml`.
- No output: confirm `docker compose up -d` finished and `mvn exec:java` shows the engine starting.

## How it works

See [PROJECT.md](PROJECT.md) for architecture notes and a map of the source layout.
