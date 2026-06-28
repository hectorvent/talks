#!/usr/bin/env bash
# =============================================================================
# 10-build-lambda.sh — package the Python fraud Lambda into build/fraud-lambda.zip
# =============================================================================
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/lib.sh"

step "Packaging the fraud Lambda"

# Keep the three copies of cities.json in sync from the root source of truth.
cp "$SCRIPT_DIR/cities.json" "$SCRIPT_DIR/lambda/cities.json"
cp "$SCRIPT_DIR/cities.json" "$SCRIPT_DIR/app/src/main/resources/cities.json"
info "cities.json synced to lambda/ and app/"

mkdir -p "$SCRIPT_DIR/build"
ZIP="$SCRIPT_DIR/build/fraud-lambda.zip"
rm -f "$ZIP"

cd "$SCRIPT_DIR/lambda"
zip -q -j "$ZIP" handler.py cities.json
ok "Built $ZIP ($(du -h "$ZIP" | cut -f1))"
