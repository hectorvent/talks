#!/usr/bin/env bash
# =============================================================================
# 99-teardown.sh — destroy infra, stop Floci, prune spawned containers.
# =============================================================================
set -uo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/lib.sh"

step "Terraform destroy"
terraform -chdir="$SCRIPT_DIR/terraform" destroy -auto-approve -input=false \
  -var "image_url=$(cat "$SCRIPT_DIR/build/image_url.txt" 2>/dev/null || echo '')" \
  || warn "terraform destroy reported errors (continuing)."

# Prune the helpers + every container Floci spawned BEFORE compose down, so the
# floci_default network has no remaining attachments and can be removed cleanly.
step "Pruning Floci-spawned containers (ECR registry / Lambda / ECS tasks) + port forwarder"
docker rm -f fraud-app-proxy fraud-app-host 2>/dev/null || true   # socat forwarder + any fallback app
for pat in "floci-ecr-registry" "floci-FraudCheck" "floci-ecs" "${ECS_SERVICE}"; do
  docker ps -aq --filter "name=${pat}" | xargs -r docker rm -f 2>/dev/null || true
done
docker ps -aq --filter "ancestor=*${ECR_REPO}*" | xargs -r docker rm -f 2>/dev/null || true

step "Stopping Floci"
docker compose -f "$SCRIPT_DIR/docker-compose.yml" down || true
docker network rm floci_default 2>/dev/null || true   # safety net if anything kept it alive

step "Removing local build artifacts"
rm -rf "$SCRIPT_DIR/build" "$SCRIPT_DIR/data"
rm -rf "$SCRIPT_DIR/terraform/.terraform" "$SCRIPT_DIR/terraform"/terraform.tfstate*

ok "Teardown complete."
