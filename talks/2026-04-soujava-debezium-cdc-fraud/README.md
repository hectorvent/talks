# Don't Ask, Don't Poll: Just React to Your Database

**Event + Date:** SouJava, April 2026

## Abstract

Polling a database for changes is slow and wasteful. This talk shows how to capture inserts straight from the PostgreSQL Write-Ahead Log (WAL) using the Debezium Embedded Engine inside a Quarkus app, with no Kafka in the path. We build a live fraud-detection dashboard that reacts to transfers in sub-second time, applying two rules: high-amount transfers and impossible-travel between locations.

## Slides

[hectorvent.dev/presentations/2026-debezium-java](https://hectorvent.dev/presentations/2026-debezium-java/)

## Recording

Not yet available.

## Demo

[./demo](demo) full Quarkus project: start Postgres, run the app, watch the live fraud feed.

## Stack

- Java 17
- Quarkus 3.15.1
- Debezium Embedded 3.0.7.Final
- PostgreSQL 17 (logical replication)
- Maven
- Docker / Docker Compose

## Related

This builds on the plain-Java console version presented at Postgres MetroPlex Dallas: [../2026-04-metroplex-debezium-cdc-fraud](../2026-04-metroplex-debezium-cdc-fraud).
