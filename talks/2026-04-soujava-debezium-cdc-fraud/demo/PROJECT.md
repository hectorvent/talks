# Fraud Detection Demo — Embedded Debezium + PostgreSQL

Real-time fraud detection demo using **Quarkus**, **Debezium Embedded Engine**, and **PostgreSQL**. This project demonstrates how to capture database changes (CDC) directly from the PostgreSQL Write-Ahead Log (WAL) and react to them instantly in a modern web dashboard.

Presented at **Java Dominicano** (April 2026).

## 🚀 Overview

This application monitors a `transfers` table in PostgreSQL and applies real-time fraud detection rules as soon as new records are inserted. Unlike traditional polling, this uses the Postgres WAL to "push" events to the application with sub-second latency.

- **Frontend:** Modern HTML5 Dashboard with Server-Sent Events (SSE).
- **Backend:** Quarkus 3.15+ (Java 17).
- **CDC Engine:** Debezium Embedded (3.0.7.Final).
- **Database:** PostgreSQL 17 (Logical Replication enabled).

### Fraud Detection Rules
1.  **High Amount:** Flags any transfer exceeding **$10,000**.
2.  **Impossible Travel:** Flags accounts that appear in different geographic locations too quickly (calculated at speeds > **900 km/h**).

## 🛠️ Setup & Running

### 1. Start Infrastructure
Start the PostgreSQL instance with logical replication enabled:

```bash
docker compose up -d
```

### 2. Run the Application
Start the application in Quarkus development mode:

```bash
mvn quarkus:dev
```

### 3. Access the Dashboard
Once started, open your browser and navigate to:
**[http://localhost:8080](http://localhost:8080)**

From the dashboard, you can:
- **Create Random Persons**: Add new test subjects to the database.
- **Start/Stop Simulator**: Generate real-time transaction traffic.
- **Live Fraud Feed**: Watch as the system detects fraudulent patterns instantly.

### 4. Presentation Slides
The project presentation can be found [here](https://hectorvent.dev/presentation/2026-debezium-java).

## 🏗️ Project Structure

- `src/main/java/dev/hectorvent/fraud/engine/CdcEngine.java`: Manages the Debezium Embedded Engine lifecycle within Quarkus.
- `src/main/java/dev/hectorvent/fraud/fraud/`: Contains the `FraudDetector` logic and specific rule implementations.
- `src/main/java/dev/hectorvent/fraud/sse/`: Handles real-time broadcasting of alerts to the dashboard via SSE.
- `src/main/resources/templates/`: UI templates powered by Quarkus Qute.
- `src/main/resources/db/migration/`: Flyway database schema migrations.

## 💡 Key Features

- **Reactive Live Feed**: Fraud alerts are **broadcast only** and not stored in the database, demonstrating a pure reactive stream.
- **No Kafka Required**: Uses Debezium's embedded mode for a simplified architecture suitable for low-to-medium throughput use cases.
- **Surgical CDC**: Specifically configured to listen only to `transfers` inserts via PostgreSQL publications.
- **Automatic Reset**: For demo purposes, the application clears its CDC offsets on startup to start from a clean state.

---
**Speaker:** Hector Ventura  
**Website:** [hectorvent.dev](https://hectorvent.dev)
