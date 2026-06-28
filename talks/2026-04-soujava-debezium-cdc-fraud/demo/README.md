# Demo: Real-Time Fraud Detection (Debezium + PostgreSQL CDC)

Goal: clone this repo and watch live fraud detection in under five minutes.

A Quarkus app captures inserts on the `transfers` table directly from the PostgreSQL WAL using the Debezium Embedded Engine, then streams fraud alerts to a dashboard over Server-Sent Events. No Kafka required.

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

Postgres credentials are baked into `docker-compose.yml` and `src/main/resources/application.properties` for the demo:

- user `debezium`, password `debezium`, database `frauddb`, port `5432`

These are throwaway demo values. Do not reuse them anywhere real.

## Run it

```bash
# 1. Start PostgreSQL 17 with logical replication enabled
docker compose up -d

# 2. Run the app in Quarkus dev mode (Flyway migrations run at startup)
mvn quarkus:dev

# 3. Open the dashboard
open http://localhost:8080
```

From the dashboard:

- **Create Random Persons** seed test subjects.
- **Start Simulator** generate live transaction traffic.
- **Live Fraud Feed** watch alerts appear in real time.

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

## Troubleshooting

- App cannot connect to Postgres: confirm the container is healthy with `docker compose ps`.
- Port 5432 or 8080 in use: stop the conflicting process, or change the port in `docker-compose.yml` / `application.properties`.
- No alerts appear: confirm the simulator is started from the dashboard and that `mvn quarkus:dev` shows no errors.
- CDC offsets: the app clears its CDC offsets on startup so every run begins from a clean state.

## How it works

See [PROJECT.md](PROJECT.md) for architecture notes and a map of the source layout.
