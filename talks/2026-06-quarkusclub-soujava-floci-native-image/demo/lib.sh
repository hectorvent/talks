#!/usr/bin/env bash
# =============================================================================
# lib.sh — shared helpers + env for the Floci fraud-detection demo
# Sourced by every numbered script. Not meant to be run directly.
# =============================================================================

# ── AWS / Floci env (host side) ──────────────────────────────────────────────
# The host CLI + Terraform talk to Floci on localhost. Code running INSIDE a
# Floci-spawned container (Lambda, ECS task) must use host.docker.internal —
# that is injected separately via Terraform env, never from here.
export AWS_DEFAULT_REGION="${AWS_DEFAULT_REGION:-us-east-1}"
export AWS_REGION="${AWS_REGION:-us-east-1}"
export AWS_ACCESS_KEY_ID="${AWS_ACCESS_KEY_ID:-test}"
export AWS_SECRET_ACCESS_KEY="${AWS_SECRET_ACCESS_KEY:-test}"
export AWS_ENDPOINT_URL="${AWS_ENDPOINT_URL:-http://localhost:4566}"

# ── Resource names (single source of truth for all scripts) ──────────────────
export FLOCI_ENDPOINT="${AWS_ENDPOINT_URL}"
export TX_QUEUE="${TX_QUEUE:-transactions}"
export TX_TABLE="${TX_TABLE:-transactions}"
export RECEIPTS_BUCKET="${RECEIPTS_BUCKET:-fraud-receipts}"
export LAMBDA_NAME="${LAMBDA_NAME:-FraudCheck}"
export ECR_REPO="${ECR_REPO:-fraud-app}"
export ECS_CLUSTER="${ECS_CLUSTER:-fraud-demo}"
export ECS_SERVICE="${ECS_SERVICE:-fraud-app}"
export APP_PORT="${APP_PORT:-8080}"
export IMAGE_TAG="${IMAGE_TAG:-latest}"

# ── Colors ───────────────────────────────────────────────────────────────────
BOLD='\033[1m'; DIM='\033[2m'
CYAN='\033[0;36m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'
NC='\033[0m'

# ── Output helpers ───────────────────────────────────────────────────────────
step() { echo -e "\n${BOLD}${CYAN}▶ $*${NC}"; }
ok()   { echo -e "${GREEN}✔ $*${NC}"; }
warn() { echo -e "${YELLOW}⚠ $*${NC}"; }
info() { echo -e "  ${DIM}$*${NC}"; }
fail() { echo -e "${RED}✖ $*${NC}"; exit 1; }
sep()  { echo -e "${DIM}────────────────────────────────────────────────────${NC}"; }

# ── Wait for the Floci control plane to answer ───────────────────────────────
wait_for_floci() {
  local max_wait="${1:-30}" waited=0
  until curl -sf "${FLOCI_ENDPOINT}/_floci/health" > /dev/null 2>&1; do
    if [[ $waited -ge $max_wait ]]; then
      fail "Floci did not become healthy within ${max_wait}s. Check: docker compose logs"
    fi
    info "waiting for Floci... (${waited}s)"
    sleep 2
    waited=$((waited + 2))
  done
  ok "Floci is healthy at ${FLOCI_ENDPOINT}"
}
