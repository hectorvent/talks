# Fraud Detection Demo — Embedded Debezium + PostgreSQL

Real-time fraud detection demo using **Debezium Embedded Engine** and **PostgreSQL**. This project demonstrates how to capture database changes (CDC) directly from the PostgreSQL Write-Ahead Log (WAL) without requiring a full Kafka infrastructure.

Presented at the **Dallas/Fort Worth Postgres** meetup (April 2026).

## 🚀 Overview

This application monitors a `transfers` table in PostgreSQL and applies real-time fraud detection rules as soon as new records are inserted.

- **Engine:** Debezium Embedded (3.0.7.Final)
- **Database:** PostgreSQL 17 (Logical Replication enabled)
- **Logic:** Java 17 + Jackson for CDC payload parsing.

### Fraud Detection Rules
1.  **High Amount:** Flags any transfer exceeding **$10,000**.
2.  **Impossible Travel:** Flags accounts that appear in different geographic locations too quickly (calculated at speeds > **900 km/h**).

## 🛠️ Setup & Running

### 1. Start PostgreSQL
The included `docker-compose.yml` starts a PostgreSQL instance with the necessary WAL configuration (`wal_level=logical`).

```bash
docker compose up -d
```

### 2. Run the Demo
The main application starts the Debezium engine and a simulator that generates both normal and fraudulent traffic.

```bash
mvn exec:java
```

### 3. Presentation Slides
The project presentation [here](https://hectorvent.dev/presentation/2026-debezium).

## 🏗️ Project Structure

- `src/main/java/dev/hectorvent/fraud/Main.java`: Entry point for the engine and simulator.
- `src/main/java/dev/hectorvent/fraud/engine/CdcEngine.java`: Configures and manages the Debezium Embedded Engine.
- `src/main/java/dev/hectorvent/fraud/fraud/`: Contains the `FraudDetector` and the specific rule implementations.
- `sql/init.sql`: Database schema and initial replication setup.

## 💡 Key Features

- **No Kafka Required:** Uses Debezium's embedded mode for simple, single-process deployments.
- **Sub-second Latency:** Changes are detected as soon as they are committed to the WAL.
- **Zero Schema Changes:** No `updated_at` columns or triggers needed.
- **Automatic Reset:** For demo purposes, the application clears its offset and schema history files on startup.

---
**Speaker:** Hector Ventura  
**Website:** [hectorvent.dev](https://hectorvent.dev)
