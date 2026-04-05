#!/usr/bin/env bash

set -euo pipefail

BACKEND_URL="${BASE_URL:-http://localhost:8080}"
TESTS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RESULTS_DIR="${TESTS_DIR}/results"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
RUN_DIR="${RESULTS_DIR}/${TIMESTAMP}"

GENERIC_TEST="${TESTS_DIR}/platform-critical-load-test.js"
BREAKPOINT_TEST="${TESTS_DIR}/max-concurrency-breakpoint-test.js"

GENERIC_SUMMARY="${RUN_DIR}/platform-critical-summary.json"
BREAKPOINT_SUMMARY="${RUN_DIR}/max-concurrency-summary.json"
GENERIC_LOG="${RUN_DIR}/platform-critical.log"
BREAKPOINT_LOG="${RUN_DIR}/max-concurrency.log"
REPORT_FILE="${RUN_DIR}/load-test-report.md"

EXPECTED_NORMAL_TPS="${EXPECTED_NORMAL_TPS:-10}"
EXPECTED_PEAK_TPS="${EXPECTED_PEAK_TPS:-20}"
BREAKPOINT_MS="${BREAKPOINT_MS:-5000}"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

MONITOR_PID=""
BACKEND_CONTAINER=""
ACTIVE_STATS_FILE=""

metric_value() {
    local file="$1"
    local metric="$2"
    local key="$3"

    jq -r --arg metric "$metric" --arg key "$key" '
        if .metrics[$metric].values[$key] != null then .metrics[$metric].values[$key]
        elif .metrics[$metric][$key] != null then .metrics[$metric][$key]
        else 0 end
    ' "$file" 2>/dev/null
}

find_backend_container() {
    if ! command -v docker >/dev/null 2>&1; then
        return
    fi

    if [ -n "${BACKEND_CONTAINER:-}" ]; then
        return
    fi

    local detected
    detected="$(docker ps --format '{{.Names}}' | grep -E 'backend' | head -n 1 || true)"
    BACKEND_CONTAINER="$detected"
}

start_resource_monitor() {
    local stats_file="$1"
    ACTIVE_STATS_FILE="$stats_file"

    find_backend_container
    if [ -z "$BACKEND_CONTAINER" ] || ! command -v docker >/dev/null 2>&1; then
        return
    fi

    echo "timestamp,cpu_percent,mem_percent" > "$stats_file"
    (
        while true; do
            local sample
            sample="$(docker stats --no-stream --format '{{.CPUPerc}},{{.MemPerc}}' "$BACKEND_CONTAINER" 2>/dev/null || true)"
            if [ -n "$sample" ]; then
                local cpu mem
                cpu="$(echo "$sample" | cut -d',' -f1 | tr -d '%')"
                mem="$(echo "$sample" | cut -d',' -f2 | tr -d '%')"
                echo "$(date -u +%Y-%m-%dT%H:%M:%SZ),${cpu:-0},${mem:-0}" >> "$stats_file"
            fi
            sleep 2
        done
    ) &
    MONITOR_PID="$!"
}

stop_resource_monitor() {
    if [ -n "${MONITOR_PID:-}" ]; then
        kill "$MONITOR_PID" >/dev/null 2>&1 || true
        wait "$MONITOR_PID" 2>/dev/null || true
        MONITOR_PID=""
    fi
}

stats_peak() {
    local file="$1"
    local column="$2"
    if [ ! -f "$file" ]; then
        echo "0"
        return
    fi

    awk -F',' -v col="$column" 'NR>1 { if ($col+0 > max) max=$col+0 } END { printf "%.2f", max+0 }' "$file"
}

stats_first_over_90() {
    local file="$1"
    if [ ! -f "$file" ]; then
        echo ""
        return
    fi

    awk -F',' 'NR>1 && (($2+0)>=90 || ($3+0)>=90) { print $0; exit }' "$file"
}

cleanup() {
    stop_resource_monitor
}
trap cleanup EXIT

echo -e "${BLUE}=====================================================${NC}"
echo -e "${BLUE}I Love Shopping - Consolidated Load Test Runner${NC}"
echo -e "${BLUE}=====================================================${NC}"

echo -e "\n${YELLOW}Validating backend connectivity...${NC}"
if ! curl -s "$BACKEND_URL/api/products?page=0&size=1" >/dev/null 2>&1; then
    echo -e "${RED}✗ Backend not responding at $BACKEND_URL${NC}"
    exit 1
fi
echo -e "${GREEN}✓ Backend reachable at $BACKEND_URL${NC}"

echo -e "\n${YELLOW}Checking k6 and jq prerequisites...${NC}"
if ! command -v k6 >/dev/null 2>&1; then
    echo -e "${RED}✗ k6 is not installed${NC}"
    exit 1
fi
if ! command -v jq >/dev/null 2>&1; then
    echo -e "${RED}✗ jq is required for report generation${NC}"
    exit 1
fi
echo -e "${GREEN}✓ k6 and jq are installed${NC}"

mkdir -p "$RUN_DIR"

echo -e "\n${BLUE}Running Test 1/2: Platform Critical Load Test${NC}"
start_resource_monitor "${RUN_DIR}/platform-critical-docker-stats.csv"
set +e
BASE_URL="$BACKEND_URL" \
EXPECTED_NORMAL_TPS="$EXPECTED_NORMAL_TPS" \
EXPECTED_PEAK_TPS="$EXPECTED_PEAK_TPS" \
AUTH_EMAIL="${AUTH_EMAIL:-}" \
AUTH_PASSWORD="${AUTH_PASSWORD:-}" \
k6 run --summary-export "$GENERIC_SUMMARY" "$GENERIC_TEST" | tee "$GENERIC_LOG"
GENERIC_EXIT=$?
set -e
stop_resource_monitor

echo -e "\n${BLUE}Running Test 2/2: Max Concurrency Breakpoint Test${NC}"
start_resource_monitor "${RUN_DIR}/max-concurrency-docker-stats.csv"
set +e
BASE_URL="$BACKEND_URL" \
BREAKPOINT_MS="$BREAKPOINT_MS" \
k6 run --summary-export "$BREAKPOINT_SUMMARY" "$BREAKPOINT_TEST" | tee "$BREAKPOINT_LOG"
BREAKPOINT_EXIT=$?
set -e
stop_resource_monitor

if [ ! -f "$GENERIC_SUMMARY" ] || [ ! -f "$BREAKPOINT_SUMMARY" ]; then
    echo -e "${RED}✗ Missing summary exports; cannot build report${NC}"
    exit 1
fi

GEN_REQ_P90="$(metric_value "$GENERIC_SUMMARY" "http_req_duration" "p(90)")"
GEN_REQ_P95="$(metric_value "$GENERIC_SUMMARY" "http_req_duration" "p(95)")"
GEN_FAIL_RATE="$(metric_value "$GENERIC_SUMMARY" "http_req_failed" "rate")"
GEN_TX_RATE="$(metric_value "$GENERIC_SUMMARY" "transactions" "rate")"
GEN_TX_SUCCESS="$(metric_value "$GENERIC_SUMMARY" "transaction_success" "rate")"
GEN_HTTP_RATE="$(metric_value "$GENERIC_SUMMARY" "http_reqs" "rate")"

BP_REQ_P95="$(metric_value "$BREAKPOINT_SUMMARY" "http_req_duration" "p(95)")"
BP_REQ_P99="$(metric_value "$BREAKPOINT_SUMMARY" "http_req_duration" "p(99)")"
BP_REQ_MAX="$(metric_value "$BREAKPOINT_SUMMARY" "http_req_duration" "max")"
BP_FAIL_RATE="$(metric_value "$BREAKPOINT_SUMMARY" "http_req_failed" "rate")"
BP_TX_RATE="$(metric_value "$BREAKPOINT_SUMMARY" "transactions" "rate")"
BP_TX_SUCCESS="$(metric_value "$BREAKPOINT_SUMMARY" "transaction_success" "rate")"
BP_SAFE_USERS="$(metric_value "$BREAKPOINT_SUMMARY" "safe_concurrency_users" "max")"
BP_ACTIVE_USERS="$(metric_value "$BREAKPOINT_SUMMARY" "active_concurrency_users" "max")"
BP_HTTP_RATE="$(metric_value "$BREAKPOINT_SUMMARY" "http_reqs" "rate")"

GEN_CPU_PEAK="$(stats_peak "${RUN_DIR}/platform-critical-docker-stats.csv" 2)"
GEN_MEM_PEAK="$(stats_peak "${RUN_DIR}/platform-critical-docker-stats.csv" 3)"
BP_CPU_PEAK="$(stats_peak "${RUN_DIR}/max-concurrency-docker-stats.csv" 2)"
BP_MEM_PEAK="$(stats_peak "${RUN_DIR}/max-concurrency-docker-stats.csv" 3)"

GEN_FIRST_90="$(stats_first_over_90 "${RUN_DIR}/platform-critical-docker-stats.csv")"
BP_FIRST_90="$(stats_first_over_90 "${RUN_DIR}/max-concurrency-docker-stats.csv")"

SLA_2S_STATUS="FAIL"
if awk "BEGIN {exit !($GEN_REQ_P90 <= 2000)}"; then SLA_2S_STATUS="PASS"; fi

CONCURRENCY_50_STATUS="FAIL"
if awk "BEGIN {exit !($BP_SAFE_USERS >= 50)}"; then CONCURRENCY_50_STATUS="PASS"; fi

TPS_10_STATUS="FAIL"
if awk "BEGIN {exit !($GEN_TX_RATE >= 10)}"; then TPS_10_STATUS="PASS"; fi

SUCCESS_98_STATUS="FAIL"
if awk "BEGIN {exit !(($GEN_TX_SUCCESS * 100) >= 98)}"; then SUCCESS_98_STATUS="PASS"; fi

ERROR_5_STATUS="FAIL"
if awk "BEGIN {exit !(($GEN_FAIL_RATE * 100) < 5)}"; then ERROR_5_STATUS="PASS"; fi

cat > "$REPORT_FILE" <<EOF
# Consolidated Load Test Report (${TIMESTAMP})

## Test Scope

- Test 1: \'platform-critical-load-test.js\' (generic critical flows)
- Test 2: \'max-concurrency-breakpoint-test.js\' (max safe concurrency before > ${BREAKPOINT_MS}ms)
- Backend URL: ${BACKEND_URL}

## Fulfillment Summary

| Requirement | Result | Evidence |
|---|---|---|
| 90% of requests within 2 seconds | ${SLA_2S_STATUS} | p90 latency=${GEN_REQ_P90}ms |
| Supports at least 50 concurrent users | ${CONCURRENCY_50_STATUS} | max safe users before >${BREAKPOINT_MS}ms=${BP_SAFE_USERS} |
| Throughput at least 10 TPS during peak | ${TPS_10_STATUS} | tx throughput=${GEN_TX_RATE} tx/s |
| 98% transactions successful under high traffic | ${SUCCESS_98_STATUS} | success rate=$(awk "BEGIN {printf \"%.2f\", $GEN_TX_SUCCESS*100}")% |
| Error rate less than 5% | ${ERROR_5_STATUS} | error rate=$(awk "BEGIN {printf \"%.2f\", $GEN_FAIL_RATE*100}")% |

## Transaction Throughput

- Generic test transaction throughput: ${GEN_TX_RATE} tx/s
- Generic test HTTP throughput: ${GEN_HTTP_RATE} req/s
- Breakpoint test transaction throughput: ${BP_TX_RATE} tx/s
- Breakpoint test HTTP throughput: ${BP_HTTP_RATE} req/s

## Expected Throughput Profile

- Normal operating conditions target: ${EXPECTED_NORMAL_TPS} tx/s
- Expected peak load target: ${EXPECTED_PEAK_TPS} tx/s
- Observed generic throughput: ${GEN_TX_RATE} tx/s

## Latency and Concurrency Breakpoint

- Generic test p90 latency: ${GEN_REQ_P90}ms
- Generic test p95 latency: ${GEN_REQ_P95}ms
- Breakpoint test p95 latency: ${BP_REQ_P95}ms
- Breakpoint test p99 latency: ${BP_REQ_P99}ms
- Breakpoint test max latency: ${BP_REQ_MAX}ms
- Maximum concurrent users before response times exceed ${BREAKPOINT_MS}ms: ${BP_SAFE_USERS}
- Maximum observed concurrent users: ${BP_ACTIVE_USERS}

## Resource Pressure (CPU / Memory)

- Platform-critical peak CPU: ${GEN_CPU_PEAK}%
- Platform-critical peak memory: ${GEN_MEM_PEAK}%
- Max-concurrency peak CPU: ${BP_CPU_PEAK}%
- Max-concurrency peak memory: ${BP_MEM_PEAK}%
- First sample where CPU or memory exceeded 90% (platform-critical): ${GEN_FIRST_90:-not reached}
- First sample where CPU or memory exceeded 90% (max-concurrency): ${BP_FIRST_90:-not reached}

## Performance Bottlenecks

- Backend processing pressure indicator (generic p95): ${GEN_REQ_P95}ms
- Backend processing pressure indicator (breakpoint p95): ${BP_REQ_P95}ms
- Failure pressure indicator (generic error rate): $(awk "BEGIN {printf \"%.2f\", $GEN_FAIL_RATE*100}")%
- Failure pressure indicator (breakpoint error rate): $(awk "BEGIN {printf \"%.2f\", $BP_FAIL_RATE*100}")%

## Raw Artifacts

- Generic summary JSON: ${GENERIC_SUMMARY}
- Breakpoint summary JSON: ${BREAKPOINT_SUMMARY}
- Generic run log: ${GENERIC_LOG}
- Breakpoint run log: ${BREAKPOINT_LOG}

EOF

echo -e "\n${BLUE}=====================================================${NC}"
echo -e "${BLUE}Load Test Execution Summary${NC}"
echo -e "${BLUE}=====================================================${NC}"
echo -e "Platform-critical exit code: ${GENERIC_EXIT}"
echo -e "Max-concurrency exit code:  ${BREAKPOINT_EXIT}"
echo -e "Report: ${REPORT_FILE}"

if [ "$GENERIC_EXIT" -ne 0 ] || [ "$BREAKPOINT_EXIT" -ne 0 ]; then
    echo -e "${YELLOW}One or more tests failed threshold checks. Review report + logs.${NC}"
    exit 1
fi

echo -e "${GREEN}All consolidated load tests completed successfully.${NC}"
