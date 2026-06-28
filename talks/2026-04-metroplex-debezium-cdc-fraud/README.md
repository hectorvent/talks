# Real-Time Data Streaming with Postgres & Debezium

**Event + Date:** Postgres MetroPlex Dallas, April 2026

## Abstract

Capture inserts straight from the PostgreSQL Write-Ahead Log (WAL) using the Debezium Embedded Engine, with no Kafka and no schema changes. This is a plain-Java console demo: a simulator generates normal and fraudulent transfers, and the engine reacts in sub-second time, applying two rules: high-amount transfers and impossible-travel between locations.

## Slides

[hectorvent.dev/presentations/2026-debezium](https://hectorvent.dev/presentations/2026-debezium/)

## Recording

Not yet available.

## Demo

[./demo](demo) plain-Java Debezium Embedded demo: start Postgres, run the engine, watch fraud alerts in the console.

## Stack

- Java 17
- Debezium Embedded 3.0.7.Final
- PostgreSQL 17 (logical replication)
- Maven (exec plugin)
- Docker / Docker Compose

## Related

A Quarkus + web-dashboard evolution of this demo was presented at SouJava: [../2026-04-soujava-debezium-cdc-fraud](../2026-04-soujava-debezium-cdc-fraud).
