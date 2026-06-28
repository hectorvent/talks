# 24 Milliseconds: What a Local Cloud Taught Me About Native Java

**Event + Date:** Quarkus Club and SouJava (single session streamed to both communities), June 2026

## Abstract

A GraalVM native-image case study using Floci, a local AWS emulator, as the real-world subject. A local cloud is a dependency you start thousands of times, so startup time and idle memory are the product, not vanity metrics. We walk through what native image actually costs and buys when the workload is a cloud SDK (one of the most dynamic things you can hand a static binary), and close on Testcontainers so the room has something to run that night.

Reference numbers (June 2026): Floci AWS at ~24 ms cold start, ~13 MiB idle RAM, ~90 MB image, 52 services, 1,968 compatibility tests, versus LocalStack Community at ~3.3 s start, ~143 MiB idle, ~1.0 GB image.

## Slides

[slides/index.html](slides/index.html) (reveal.js deck). Original hand-rolled deck: [slides/original.html](slides/original.html).

## Recording

Not yet available.

## Demo

[./demo](demo) "Floci Bank" live fraud-detection demo: a Quarkus app on a real ECS container, a Python Lambda scoring transactions, DynamoDB and S3, all on Floci and provisioned by Terraform.

## Stack

- GraalVM native image
- Floci (local AWS emulator)
- Quarkus (Java 21) on ECS
- Python Lambda, SQS, DynamoDB, S3
- Terraform
- Docker / Docker Compose
- Testcontainers

## Resources

- Speaker outline and live-demo script: [resources/TALK.md](resources/TALK.md)
