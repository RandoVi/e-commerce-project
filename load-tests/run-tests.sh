#!/bin/bash

# Load Testing Suite for dot-com-retail
# This script runs all k6 load test scenarios and generates a performance report

set -e
set -o pipefail

BACKEND_URL="${BASE_URL:-http://localhost:8080}"
TESTS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUTPUT_DIR="${TESTS_DIR}/results"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}Dot-Com-Retail Load Testing Suite${NC}"
echo -e "${BLUE}========================================${NC}"

# Check if backend is running
echo -e "\n${YELLOW}Checking backend connectivity...${NC}"
if ! curl -s "$BACKEND_URL/api/products?page=0&size=1" > /dev/null 2>&1; then
    echo -e "${RED}✗ Backend not responding at $BACKEND_URL${NC}"
    echo -e "${YELLOW}Please ensure backend is running: mvn spring-boot:run${NC}"
    exit 1
fi
echo -e "${GREEN}✓ Backend is running${NC}"

# Check if k6 is installed
echo -e "\n${YELLOW}Checking k6 installation...${NC}"
if ! command -v k6 &> /dev/null; then
    echo -e "${RED}✗ k6 is not installed${NC}"
    echo -e "${YELLOW}Install k6: https://k6.io/docs/getting-started/installation/${NC}"
    echo -e "${YELLOW}Or run via Docker: docker run -i grafana/k6 run - < test.js${NC}"
    exit 1
fi
echo -e "${GREEN}✓ k6 is installed ($(k6 version))${NC}"

# Create output directory
mkdir -p "$OUTPUT_DIR"
echo -e "\n${YELLOW}Results will be saved to: $OUTPUT_DIR${NC}"

# Consolidated test scenarios
declare -a SCENARIOS=(
    "smoke-test"
    "guest-checkout-e2e"
    "authenticated-checkout-e2e"
    "rate-limiting-validation"
    "threshold-breakpoint-test"
)

declare -a SCENARIO_NAMES=(
    "🚦 Smoke Test"
    "👤 Guest Checkout E2E"
    "🔐 Authenticated Checkout E2E"
    "🛡️  Rate Limiting Validation"
    "📈 5s Breakpoint Threshold"
)

# Optionally include the ultimate load test (heavy) by setting RUN_ULTIMATE=1
if [ "${RUN_ULTIMATE:-0}" = "1" ]; then
    SCENARIOS+=("ultimate-load-test")
    SCENARIO_NAMES+=("💥 Ultimate Load Test")
fi

TOTAL_TESTS=${#SCENARIOS[@]}
PASSED_TESTS=0
FAILED_TESTS=0

echo -e "\n${BLUE}Running ${TOTAL_TESTS} test scenarios...${NC}\n"

# Run each test scenario
for i in "${!SCENARIOS[@]}"; do
    SCENARIO="${SCENARIOS[$i]}"
    SCENARIO_NAME="${SCENARIO_NAMES[$i]}"
    TEST_FILE="${TESTS_DIR}/${SCENARIO}.js"
    
    echo -e "${BLUE}═══════════════════════════════════════${NC}"
    echo -e "Test $(($i + 1))/$TOTAL_TESTS: $SCENARIO_NAME"
    echo -e "${BLUE}═══════════════════════════════════════${NC}"
    
    if [ ! -f "$TEST_FILE" ]; then
        echo -e "${RED}✗ Test file not found: $TEST_FILE${NC}"
        FAILED_TESTS=$((FAILED_TESTS + 1))
        continue
    fi

    OUTPUT_FILE="${OUTPUT_DIR}/${SCENARIO}_${TIMESTAMP}.json"
    
    RUN_LOG=$(mktemp)
    if BASE_URL="$BACKEND_URL" k6 run --summary-export "$OUTPUT_FILE" "$TEST_FILE" 2>&1 | tee "$RUN_LOG"; then
        echo -e "${GREEN}✓ Test passed: $SCENARIO_NAME${NC}"
        PASSED_TESTS=$((PASSED_TESTS + 1))
        
        # Extract key metrics
        if command -v jq &> /dev/null; then
            echo -e "\n${YELLOW}Summary Metrics:${NC}"
            echo "  Requests: $(jq '.metrics.http_reqs.values.count' "$OUTPUT_FILE" 2>/dev/null || jq '.metrics.http_reqs.value' "$OUTPUT_FILE" 2>/dev/null || echo 'N/A')"
            echo "  Throughput: $(jq '.metrics.http_reqs.values.rate' "$OUTPUT_FILE" 2>/dev/null || echo 'N/A') req/s"
            echo "  Success Rate: $(jq '.metrics.http_req_failed.values.passes' "$OUTPUT_FILE" 2>/dev/null || echo 'N/A')"
        fi
    else
        echo -e "${RED}✗ Test failed: $SCENARIO_NAME${NC}"
        FAILED_TESTS=$((FAILED_TESTS + 1))
        rm -f "$OUTPUT_FILE"
    fi

    rm -f "$RUN_LOG"
    
    echo ""
done

# Generate summary report
echo -e "\n${BLUE}═══════════════════════════════════════${NC}"
echo -e "${BLUE}Test Summary${NC}"
echo -e "${BLUE}═══════════════════════════════════════${NC}"
echo -e "Total Tests: ${TOTAL_TESTS}"
echo -e "${GREEN}Passed: ${PASSED_TESTS}${NC}"
echo -e "${RED}Failed: ${FAILED_TESTS}${NC}"

if [ $FAILED_TESTS -eq 0 ]; then
    echo -e "\n${GREEN}✓ All tests passed!${NC}"
else
    echo -e "\n${RED}✗ Some tests failed${NC}"
fi

echo -e "\n${YELLOW}Test results saved to: $OUTPUT_DIR${NC}"

# Generate HTML report if jq is available
if command -v jq &> /dev/null; then
    echo -e "\n${YELLOW}Aggregating results...${NC}"
    
    SUMMARY_FILES=("${OUTPUT_DIR}"/*_"${TIMESTAMP}".json)
    if [ -f "${SUMMARY_FILES[0]}" ]; then
        COMBINED_FILE="${OUTPUT_DIR}/combined_${TIMESTAMP}.json"
        jq -s '.' "${SUMMARY_FILES[@]}" > "$COMBINED_FILE"
        echo -e "${GREEN}✓ Combined metrics: $COMBINED_FILE${NC}"
    else
        echo -e "${YELLOW}No scenario summary files found to combine.${NC}"
    fi
fi

echo -e "\n${GREEN}Load testing complete!${NC}\n"
