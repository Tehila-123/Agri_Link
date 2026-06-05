#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# AgriLink Microservices — Endpoint Test Runner
# Requires: npm install -g newman
# Run:  chmod +x run-tests.sh && ./run-tests.sh
# ─────────────────────────────────────────────────────────────────────────────

set -e

COLLECTION="./AgriLink-Microservices.postman_collection.json"
GATEWAY="http://localhost:8080"

echo ""
echo "========================================"
echo "  AgriLink Endpoint Tests via Newman"
echo "========================================"
echo "  Gateway: $GATEWAY"
echo ""

# Check Newman is installed
if ! command -v newman &> /dev/null; then
  echo "ERROR: Newman not found."
  echo "Install with: npm install -g newman"
  exit 1
fi

# Check Gateway is reachable
echo "Checking API Gateway at $GATEWAY..."
if ! curl -sf "$GATEWAY/api/products" > /dev/null 2>&1; then
  echo ""
  echo "WARNING: Gateway not responding at $GATEWAY"
  echo "Make sure all services are running (see STARTUP.md)"
  echo ""
  read -p "Continue anyway? (y/N): " confirm
  [[ "$confirm" =~ ^[Yy]$ ]] || exit 0
fi

echo ""
echo "Running tests..."
echo ""

newman run "$COLLECTION" \
  --env-var "baseUrl=$GATEWAY" \
  --reporters cli,junit \
  --reporter-junit-export newman-results.xml \
  --delay-request 200 \
  --color on

echo ""
echo "Results saved to: newman-results.xml"
