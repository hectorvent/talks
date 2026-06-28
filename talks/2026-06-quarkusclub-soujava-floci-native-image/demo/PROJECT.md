# Floci Bank — Fraud Detection Demo · Presenter Guide

A live, audience-interactive demo that runs **entirely on Floci** (local AWS
emulator). Attendees open a web app, create a throwaway account, and push bank
transactions. A Python **Lambda** scores each one for fraud and writes results to
**DynamoDB** + **S3**; everyone watches a shared **board** update in real time.
The web app itself is a **Quarkus** service running as a **real ECS container**
on Floci, with all infrastructure provisioned by **Terraform**.

```
Browser ─(/api)─▶ Quarkus app  (ECS container on Floci)
                       │ SQS sendMessage
                       ▼
                    SQS queue ──event source mapping──▶ Lambda (Python, 4 fraud rules)
                                                            │            │
                                                            ▼            ▼
                                                        DynamoDB       S3 receipts
                                                        (the board)
Board ─poll /api/board (2s)─▶ Quarkus Scan(DynamoDB)
```

---

## 1. Prerequisites

- **Docker Desktop** (running) — Floci spawns real Lambda + ECS containers via the Docker socket.
- **aws** CLI v2, **terraform** (≥ 1.5), **jq**, **curl**.
- **Java 21 + Maven** are *not* required on the host — the app image builds Maven inside Docker. (Install them only if you want `quarkus dev` locally.)
- A tunnel tool you already use: **cloudflared** or **ngrok** (for audience access).
- The `floci/floci:latest` image (the compose file pulls it).

> **Endpoint duality (the one thing to remember):** the host (CLI + Terraform)
> talks to Floci at `http://localhost:4566`. Code *inside* a Floci-spawned
> container (the Lambda, the ECS app) must reach Floci at
> `http://host.docker.internal:4566`. This is already wired in the task
> definition and Lambda env — just don't "fix" it.

---

## 2. One-command startup

```bash
cd demo/fraud
./00-run-all.sh
```

What it does (≈ 2–3 min, mostly the first image build):

1. `docker compose up -d` + waits for Floci health.
2. **10** — zips the Python Lambda (`build/fraud-lambda.zip`).
3. **30 ecr** — Terraform init + creates the ECR repo (phase A).
4. **20** — builds the Quarkus image and pushes it to Floci's ECR.
5. **30 full** — Terraform applies the rest: S3, SQS, DynamoDB, IAM, Lambda +
   **event source mapping**, ECS cluster/task/service, log groups.
6. **40** — makes the app reachable on `http://localhost:8080` and waits for health.
7. Sends a **canary** transaction to pre-warm the SQS→Lambda path.

It prints the local URL (default **http://localhost:8080**) and a tunnel hint.

> **About ECS + the host port (validated behavior).** Floci runs the Quarkus app
> as a **real ECS container pulled from its ECR registry**, and on current Floci
> builds it **publishes the task's host port directly**: the container comes up as
> `0.0.0.0:8080->8080`, so `http://localhost:8080` hits the ECS task with nothing
> in between. `40-wait-healthy.sh` detects this and you're done.
>
> Older Floci builds (≤ 1.5.27) did **not** publish the ECS host port. For those,
> the script automatically falls back to a tiny **`socat` port-forwarder**
> (`fraud-app-proxy`) that publishes `localhost:8080` and proxies to the ECS task,
> and if no ECS task appears at all, to running the image host-published as
> `fraud-app-host`. Either way the ECS container stays the actual server and you
> do nothing by hand.

---

## 3. Tunnel it to the audience

You run the tunnel yourself; the app uses **relative** API paths, so nothing
else needs to change.

```bash
cloudflared tunnel --url http://localhost:8080
# or
ngrok http 8080
```

Share the public hostname (QR code on a slide works great). Project the **Live
board** tab on the big screen.

---

## 4. Live walkthrough (with on-cue fraud triggers)

Open the app, **Live board** tab on the projector. Have the audience open the
tunnel URL on their phones.

1. **Normal payment.** Create account → `$50`, **New York** → within a few
   seconds a green **OK** row appears. (Proves SQS → Lambda → DynamoDB → board.)
2. **High amount** → submit `$9,000` → **FRAUD · high_amount**.
3. **Blocklisted location** (your reliable, force-on-cue trigger) → any amount,
   city **Pyongyang** or **Tehran** → **FRAUD · blocklisted_location**.
   *The blocklist is env-tunable (`BLOCKLIST` on the Lambda) if you want a
   different city.*
4. **Impossible travel** → as one account, submit **New York**, then immediately
   **Tokyo** → **FRAUD · impossible_travel** (the reason shows the implied km/h).
5. **Velocity** → hammer Submit **6+ times in under a minute** as one account →
   **FRAUD · velocity**.
6. **Show the artifact** → the receipt is in S3:
   ```bash
   aws --endpoint-url=http://localhost:4566 s3 ls s3://fraud-receipts/receipts/ --recursive
   aws --endpoint-url=http://localhost:4566 s3 cp \
     s3://fraud-receipts/receipts/<userId>/<txId>.json -
   ```

Talking point: *"Every service here — SQS, Lambda, DynamoDB, S3, ECS, ECR —
is running locally on Floci. No AWS account, no cloud bill, real Docker
containers, provisioned by the same Terraform you'd use against real AWS."*

---

## 5. The four fraud rules (what to say)

| Rule | Trigger | Default |
|------|---------|---------|
| `high_amount` | amount over a threshold | `> $5,000` |
| `blocklisted_location` | city in a high-risk set | Pyongyang, Tehran |
| `impossible_travel` | distance/time implies an impossible speed vs the user's previous tx | `> 900 km/h` |
| `velocity` | too many tx from one user in a short window | `> 5 in 60s` |

All are env vars on the Lambda (`HIGH_AMOUNT`, `BLOCKLIST`, `SPEED_KMH`,
`VELOCITY_MAX`, `VELOCITY_WINDOW_S`) — tune them in `terraform/variables.tf` or
with `aws lambda update-function-configuration`.

---

## 6. Verifying behind the scenes

```bash
export AWS_ENDPOINT_URL=http://localhost:4566 AWS_ACCESS_KEY_ID=test AWS_SECRET_ACCESS_KEY=test AWS_DEFAULT_REGION=us-east-1

aws dynamodb scan --table-name transactions            # the board's source of record
aws lambda list-event-source-mappings --function-name FraudCheck   # State=Enabled
aws logs tail /aws/lambda/FraudCheck --since 5m        # [OK]/[FRAUD] log lines
docker ps                                              # the Quarkus ECS container, publishing 8080
```

---

## 7. Troubleshooting

- **App not reachable on :8080.** On current Floci the ECS task publishes the port
  directly — check `docker ps | grep ecs.*fraud-app` shows `0.0.0.0:8080->8080`. If
  it shows only `8080/tcp` (older Floci that doesn't publish), `40-wait-healthy.sh`
  falls back to a `fraud-app-proxy` (socat) forwarder; re-run `./40-wait-healthy.sh`
  to (re)create it. Hit the ECS task on Floci's network to prove it's alive:
  ```bash
  ECS=$(docker ps --format '{{.Names}}' | grep ecs.*fraud-app)
  docker run --rm --network floci_default curlimages/curl -s http://$ECS:8080/q/health
  ```
- **Verdicts never appear (board stays empty of OK/FRAUD).** The event source
  mapping isn't firing. Verify it exists and is `Enabled`
  (`aws lambda list-event-source-mappings --function-name FraudCheck`), send a
  test message, then `aws logs tail /aws/lambda/FraudCheck`. The first message
  after startup can take ~5–10s.
- **Connection refused inside the Lambda/app.** Endpoint duality — the container
  must use `host.docker.internal:4566`, not `localhost`. It's set in the task
  def and Lambda env; don't change it.
- **Lambda/ECS containers don't spawn.** The Docker socket mount is missing —
  confirm `/var/run/docker.sock` is in `docker-compose.yml`.
- **`docker push` to ECR fails.** Floci's registry may be open (login optional)
  or need an insecure-registries entry in Docker Desktop for the registry host
  printed by `20-build-push-image.sh`.
- **Terraform can't apply ECS/ESM.** `30-terraform.sh full` automatically falls
  back to `aws` CLI for the event source mapping and the ECS task/service.

---

## 8. Teardown

```bash
./99-teardown.sh
```

Destroys the Terraform stack, stops Floci, prunes the spawned Lambda/ECS
containers, and removes local `build/` + `data/`. Re-running `./00-run-all.sh`
starts clean.
