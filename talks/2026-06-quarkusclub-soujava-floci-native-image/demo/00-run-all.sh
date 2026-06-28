#!/usr/bin/env bash
# =============================================================================
# 00-run-all.sh — bring up the whole Floci fraud-detection demo end to end.
#   Floci → build Lambda → ECR (phase A) → build+push image → full apply → wait
# =============================================================================
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/lib.sh"

echo -e "
${BOLD}╔══════════════════════════════════════════════╗
║     Floci · Bank Fraud-Detection Demo        ║
║  UI → SQS → Lambda → DynamoDB + S3 (on ECS)  ║
╚══════════════════════════════════════════════╝${NC}
"

# ── 0. Start Floci ────────────────────────────────────────────────────────────
step "Starting Floci (docker compose)"
mkdir -p "$SCRIPT_DIR/data" "$SCRIPT_DIR/build"
docker compose -f "$SCRIPT_DIR/docker-compose.yml" up -d
wait_for_floci 30

# ── 1. Package the Lambda ─────────────────────────────────────────────────────
bash "$SCRIPT_DIR/10-build-lambda.sh"

# ── 2. Terraform phase A: ECR repo ────────────────────────────────────────────
bash "$SCRIPT_DIR/30-terraform.sh" ecr

# ── 3. Build & push the Quarkus image ─────────────────────────────────────────
bash "$SCRIPT_DIR/20-build-push-image.sh"

# ── 4. Terraform phase B: everything else ─────────────────────────────────────
bash "$SCRIPT_DIR/30-terraform.sh" full

# ── 5. Wait for the app (don't abort the summary if it's slow) ────────────────
HEALTHY=0
if bash "$SCRIPT_DIR/40-wait-healthy.sh"; then HEALTHY=1; fi
APP_URL="$(cat "$SCRIPT_DIR/build/app_url.txt" 2>/dev/null || echo "http://localhost:${APP_PORT}")"

# ── 6. Canary transaction to pre-warm the SQS→Lambda path ─────────────────────
if [[ "$HEALTHY" == "1" ]]; then
  step "Sending a canary transaction (pre-warm)"
  UID_JSON="$(curl -sf -X POST "$APP_URL/api/users" -H 'Content-Type: application/json' -d '{"name":"canary"}' || true)"
  CANARY_USER="$(printf '%s' "$UID_JSON" | sed -n 's/.*"userId":"\([^"]*\)".*/\1/p')"
  if [[ -n "$CANARY_USER" ]]; then
    curl -sf -X POST "$APP_URL/api/transactions" -H 'Content-Type: application/json' \
      -d "{\"userId\":\"$CANARY_USER\",\"amount\":42,\"city\":\"New York\"}" >/dev/null || true
    ok "Canary sent — the first real verdict should now be fast."
  fi
fi

# ── 7. Summary ────────────────────────────────────────────────────────────────
sep
echo -e "
${BOLD}${GREEN}╔══════════════════════════════════════════════╗
║                 Demo is up!                  ║
╚══════════════════════════════════════════════╝${NC}

  ${CYAN}App (local):${NC}     ${APP_URL}
  ${CYAN}Board:${NC}           ${APP_URL}  → 'Live board' tab
  ${CYAN}Floci endpoint:${NC}  http://localhost:4566
  ${CYAN}SQS queue:${NC}       ${TX_QUEUE}
  ${CYAN}DynamoDB table:${NC}  ${TX_TABLE}
  ${CYAN}S3 bucket:${NC}       ${RECEIPTS_BUCKET}
  ${CYAN}Lambda:${NC}          ${LAMBDA_NAME}

  ${BOLD}Expose it to the audience with your own tunnel:${NC}
    ${DIM}cloudflared tunnel --url ${APP_URL}
    # or: ngrok http ${APP_PORT}${NC}

  ${DIM}Tear down:  ./99-teardown.sh${NC}
"
[[ "$HEALTHY" == "1" ]] || warn "App wasn't healthy yet — see 40-wait-healthy output above for the escape hatch."
