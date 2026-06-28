# Demo: Floci Bank (live fraud detection on a local AWS)

Goal: clone this repo and run the full demo in under five minutes (first run is mostly a one-time image build).

A Quarkus web app runs as a real ECS container on Floci (a local AWS emulator). Attendees push bank transactions; a Python Lambda scores each for fraud and writes to DynamoDB and S3; a shared board updates live. All infrastructure is provisioned by Terraform.

```
Browser -> Quarkus app (ECS on Floci) -> SQS -> Lambda (4 fraud rules) -> DynamoDB + S3
```

## Prerequisites

Pinned versions used for this talk:

- Docker Desktop (running) Floci spawns real Lambda and ECS containers via the Docker socket
- AWS CLI v2
- Terraform 1.5 or newer
- jq and curl
- A tunnel tool for audience access: cloudflared or ngrok (optional, demo only)

Java 21 and Maven are NOT required on the host: the app image builds Maven inside Docker. Install them only if you want to run `quarkus dev` locally.

Check your versions:

```bash
docker info
aws --version
terraform version
jq --version
```

## Environment variables and credentials

No real cloud account or credentials are needed. Everything runs against Floci locally.

One thing to know (already wired, do not change):

- The host (CLI and Terraform) talks to Floci at `http://localhost:4566`.
- Code inside a Floci-spawned container (the Lambda, the ECS app) reaches Floci at `http://host.docker.internal:4566`.

The compose file pulls the `floci/floci:nightly` image and mounts the Docker socket plus a local `./data` state dir (gitignored, ships clean).

## Run it

```bash
# From this demo folder
./00-run-all.sh
```

What it does (about 2 to 3 minutes, mostly the first image build):

1. `docker compose up -d` and waits for Floci health.
2. Zips the Python Lambda (`build/fraud-lambda.zip`).
3. Builds and pushes the Quarkus app image.
4. Runs Terraform to provision SQS, Lambda, ECS, DynamoDB, and S3.
5. Waits for the app to be healthy and prints its URL.

Open the printed app URL in a browser, create a throwaway account, and push transactions. Watch the board update as the Lambda flags fraud.

## Teardown

```bash
./99-teardown.sh        # tears down Terraform and stops Floci
docker compose down -v  # also wipes Floci state
```

## Troubleshooting and full walkthrough

See [PROJECT.md](PROJECT.md) for the presenter guide: tunnel setup, the four fraud rules, on-cue fraud triggers, behind-the-scenes verification, and a detailed troubleshooting section.

## Note on generated content

The vendored demo contains source only. These are regenerated when you run it and are gitignored: `data/` (Floci state), `terraform/.terraform/` and `*.tfstate`, `app/target/`, and `build/`.
