#!/usr/bin/env bash
# =============================================================================
# 40-wait-healthy.sh — expose the ECS app on a host port and wait for health.
#
# Floci runs the Quarkus app as a REAL ECS container, but (as of the tested
# build, 1.5.27) it does NOT publish the task's hostPort to the host — the task
# is reachable only on Floci's `floci_default` Docker network. So we:
#   1) give the ECS task a brief chance on localhost:$APP_PORT (future-proof),
#   2) otherwise start a tiny `socat` forwarder that publishes localhost:$APP_PORT
#      and proxies straight to the ECS task container. The ECS task stays the
#      actual server — we only bridge the port for your tunnel.
#   3) only if no ECS task exists at all, fall back to running the image directly.
# Writes the reachable base URL to build/app_url.txt.
# =============================================================================
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/lib.sh"

PROXY="fraud-app-proxy"     # tiny socat port-forwarder → the ECS task
FALLBACK="fraud-app-host"   # full app, only if ECS produced no task
probe() { curl -sf "http://localhost:${APP_PORT}/q/health" >/dev/null 2>&1; }

ecs_container() {
  docker ps --format '{{.Names}}' | grep -iE "ecs.*${ECS_SERVICE}|^${ECS_SERVICE}" | head -1
}

step "Waiting for the app to become reachable on the host"

# Phase 1 — maybe a future Floci publishes the ECS host port directly.
for _ in $(seq 1 6); do
  if probe; then
    echo "http://localhost:${APP_PORT}" > "$SCRIPT_DIR/build/app_url.txt"
    ok "App is healthy at http://localhost:${APP_PORT} (ECS published the port)"
    exit 0
  fi
  sleep 3
done

# Phase 2 — find the ECS task container and forward to it.
ECS=""
for _ in $(seq 1 10); do
  ECS="$(ecs_container || true)"
  [[ -n "$ECS" ]] && break
  info "waiting for the ECS task container to appear..."
  sleep 3
done

if [[ -n "$ECS" ]]; then
  info "ECS task container: $ECS"
  docker pull alpine/socat >/dev/null 2>&1 || true
  docker rm -f "$PROXY" >/dev/null 2>&1 || true
  docker run -d --name "$PROXY" -p "${APP_PORT}:${APP_PORT}" --network floci_default \
    alpine/socat "tcp-listen:${APP_PORT},fork,reuseaddr" "tcp-connect:${ECS}:${APP_PORT}" >/dev/null
  ok "Forwarding localhost:${APP_PORT} → ${ECS}:${APP_PORT} (the ECS task is the server)"
else
  # Phase 3 — no ECS task at all; run the image host-published as a last resort.
  local_img="$(cat "$SCRIPT_DIR/build/image_url.txt" 2>/dev/null || true)"
  [[ -z "$local_img" ]] && fail "No ECS task and no image to fall back to."
  warn "No ECS task found — running the image host-published as a fallback."
  docker rm -f "$FALLBACK" >/dev/null 2>&1 || true
  docker run -d --name "$FALLBACK" -p "${APP_PORT}:${APP_PORT}" --network floci_default \
    -e AWS_ENDPOINT_URL=http://host.docker.internal:4566 \
    -e TX_QUEUE="$TX_QUEUE" -e TX_TABLE="$TX_TABLE" -e RECEIPTS_BUCKET="$RECEIPTS_BUCKET" \
    "$local_img" >/dev/null
fi

step "Waiting for health on localhost:${APP_PORT}"
for i in $(seq 1 30); do
  if probe; then
    echo "http://localhost:${APP_PORT}" > "$SCRIPT_DIR/build/app_url.txt"
    ok "App is healthy at http://localhost:${APP_PORT}"
    exit 0
  fi
  info "waiting for app... (${i}x3s)"
  sleep 3
done

warn "App did not become healthy. Check: docker ps   |   docker logs ${PROXY}"
exit 1
