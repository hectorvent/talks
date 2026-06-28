#!/usr/bin/env bash
# =============================================================================
# 20-build-push-image.sh — build the Quarkus image and push it to Floci ECR
# Requires the ECR repository to already exist (Terraform phase A).
# Exports IMAGE_URL (repo:tag) for the caller / phase B.
# =============================================================================
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/lib.sh"

step "Building & pushing the Quarkus app image"

# Resolve the ECR repository URI from Floci.
REPO_URI="$(aws ecr describe-repositories \
  --repository-names "$ECR_REPO" \
  --query 'repositories[0].repositoryUri' --output text 2>/dev/null || true)"

if [[ -z "$REPO_URI" || "$REPO_URI" == "None" ]]; then
  fail "ECR repo '$ECR_REPO' not found. Run Terraform phase A first (30-terraform.sh ecr)."
fi
REGISTRY="${REPO_URI%%/*}"
IMAGE_URL="${REPO_URI}:${IMAGE_TAG}"
info "repository: $REPO_URI"
info "registry:   $REGISTRY"

# Log in to the Floci registry (registry:2 behind ECR).
step "Logging in to the registry"
aws ecr get-login-password 2>/dev/null \
  | docker login --username AWS --password-stdin "$REGISTRY" 2>/dev/null \
  || warn "docker login failed/!needed — continuing (Floci registry is often open)."

step "Building image (this runs the Maven build inside Docker)"
docker build -t "$IMAGE_URL" "$SCRIPT_DIR/app"
ok "Built $IMAGE_URL"

step "Pushing image"
docker push "$IMAGE_URL"
ok "Pushed $IMAGE_URL"

# Surface the pushed reference to the caller.
echo "$IMAGE_URL" > "$SCRIPT_DIR/build/image_url.txt"
export IMAGE_URL
