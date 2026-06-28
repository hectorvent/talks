#!/usr/bin/env bash
# =============================================================================
# 30-terraform.sh — provision infra on Floci.
#   ./30-terraform.sh ecr    → phase A: init + create the ECR repo only
#   ./30-terraform.sh full   → phase B: apply everything (uses the pushed image)
# Terraform-first; on failure for ECS / event-source-mapping, falls back to CLI.
# =============================================================================
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/lib.sh"
TF_DIR="$SCRIPT_DIR/terraform"
PHASE="${1:-full}"

tf() { terraform -chdir="$TF_DIR" "$@"; }

# ── Phase A: just the registry, so we can push before ECS starts ─────────────
if [[ "$PHASE" == "ecr" ]]; then
  step "Terraform init"
  tf init -input=false >/dev/null
  ok "initialized"
  step "Terraform apply — ECR repository (phase A)"
  tf apply -auto-approve -input=false -target=aws_ecr_repository.app
  ok "ECR repository ready"
  exit 0
fi

# ── Phase B: everything else ─────────────────────────────────────────────────
IMAGE_URL=""
[[ -f "$SCRIPT_DIR/build/image_url.txt" ]] && IMAGE_URL="$(cat "$SCRIPT_DIR/build/image_url.txt")"

step "Terraform apply — full stack (phase B)"
if tf apply -auto-approve -input=false -var "image_url=${IMAGE_URL}"; then
  ok "Terraform applied the full stack"
  exit 0
fi

# ── Fallback: TF couldn't fully apply (likely ECS or ESM) → use the CLI ───────
warn "Terraform apply failed — attempting CLI fallback for ESM + ECS."

# Event source mapping (SQS → Lambda)
QUEUE_URL="$(aws sqs get-queue-url --queue-name "$TX_QUEUE" --query QueueUrl --output text)"
QUEUE_ARN="$(aws sqs get-queue-attributes --queue-url "$QUEUE_URL" \
  --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)"
if ! aws lambda list-event-source-mappings --function-name "$LAMBDA_NAME" \
      --query 'EventSourceMappings[0].UUID' --output text 2>/dev/null | grep -q .; then
  step "CLI: create event source mapping"
  aws lambda create-event-source-mapping \
    --event-source-arn "$QUEUE_ARN" --function-name "$LAMBDA_NAME" --batch-size 1
  ok "ESM created"
fi

# ECS: register task definition + create cluster/service
IMAGE_URL="${IMAGE_URL:-$(cat "$SCRIPT_DIR/build/image_url.txt" 2>/dev/null || true)}"
[[ -z "$IMAGE_URL" ]] && fail "No image_url available for ECS fallback. Run 20-build-push-image.sh."

step "CLI: register ECS task definition + service"
aws ecs create-cluster --cluster-name "$ECS_CLUSTER" >/dev/null 2>&1 || true

TASKDEF_JSON="$(cat <<JSON
{
  "family": "$ECS_SERVICE",
  "networkMode": "bridge",
  "requiresCompatibilities": ["EC2"],
  "containerDefinitions": [{
    "name": "$ECS_SERVICE",
    "image": "$IMAGE_URL",
    "essential": true,
    "memory": 512,
    "portMappings": [{ "containerPort": $APP_PORT, "hostPort": $APP_PORT, "protocol": "tcp" }],
    "environment": [
      { "name": "AWS_ENDPOINT_URL", "value": "http://host.docker.internal:4566" },
      { "name": "AWS_REGION", "value": "$AWS_DEFAULT_REGION" },
      { "name": "AWS_ACCESS_KEY_ID", "value": "test" },
      { "name": "AWS_SECRET_ACCESS_KEY", "value": "test" },
      { "name": "TX_QUEUE", "value": "$TX_QUEUE" },
      { "name": "TX_TABLE", "value": "$TX_TABLE" },
      { "name": "RECEIPTS_BUCKET", "value": "$RECEIPTS_BUCKET" }
    ]
  }]
}
JSON
)"
aws ecs register-task-definition --cli-input-json "$TASKDEF_JSON" >/dev/null
aws ecs create-service \
  --cluster "$ECS_CLUSTER" --service-name "$ECS_SERVICE" \
  --task-definition "$ECS_SERVICE" --desired-count 1 --launch-type EC2 \
  >/dev/null 2>&1 \
  || aws ecs update-service --cluster "$ECS_CLUSTER" --service "$ECS_SERVICE" \
       --task-definition "$ECS_SERVICE" --desired-count 1 >/dev/null
ok "ECS service created via CLI"
