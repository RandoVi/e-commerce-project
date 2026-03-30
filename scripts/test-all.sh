#!/bin/bash
# Run consolidated tests for both frontend and backend, displaying detailed results
# Provides comprehensive test statistics and detailed output analysis
# Usage: ./test-all.sh [backend|frontend|all|unit]
#
# Modes:
#  unit      - run unit tests for backend (mvn test) and frontend (jest)
#  backend   - run backend unit + integration tests (mvn verify)
#  frontend  - run frontend tests only
#  all       - run backend unit tests and frontend tests (default)


SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
BACKEND_DIR="$PROJECT_DIR/backend"
FRONTEND_DIR="$PROJECT_DIR/frontend"

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
MAGENTA='\033[0;35m'
BOLD='\033[1m'
DIM='\033[2m'
NC='\033[0m'

# Test results storage
declare -a BACKEND_STATS
declare -a FRONTEND_STATS
BACKEND_STATUS=""
FRONTEND_STATUS=""
BACKEND_TOTAL_TESTS=0
BACKEND_PASSED_TESTS=0
FRONTEND_TOTAL_TESTS=0
FRONTEND_PASSED_TESTS=0
BACKEND_PASSED=0
FRONTEND_SKIPPED=0

# Functions
print_header() {
	echo -e ""
	echo -e "${BLUE}${BOLD}╔════════════════════════════════════════════════════════════════╗${NC}"
	echo -e "${BLUE}${BOLD}║  $1${NC}"
	echo -e "${BLUE}${BOLD}╚════════════════════════════════════════════════════════════════╝${NC}"
	echo -e ""
}

print_section() {
	echo -e "\n${BOLD}▶ $1${NC}"
}

print_success() {
	echo -e "${GREEN}✓${NC} $1"
}

print_error() {
	echo -e "${RED}✗${NC} $1"
}

print_warning() {
	echo -e "${YELLOW}⚠${NC} $1"
}

print_info() {
	echo -e "${BLUE}ℹ${NC} $1"
}

print_stat() {
	echo -e "${CYAN}  $1${NC}"
}

print_detail() {
	echo -e "${DIM}    └─ $1${NC}"
}


print_divider() {
	   echo -e "${DIM}────────────────────────────────────────────────────────────────${NC}"
}

# ================= MAIN LOGIC =================


run_backend_tests() {
	print_section "Running backend tests (Maven)"
	pushd "$BACKEND_DIR" > /dev/null
	# Choose mvn goal depending on BACKEND_RUN_MODE
	if [ "$BACKEND_RUN_MODE" = "verify" ]; then
		MVN_CMD=(mvn verify)
	else
		MVN_CMD=(mvn test)
	fi
	# Capture Maven output
	"${MVN_CMD[@]}" | tee backend-test-output.log
	local status=${PIPESTATUS[0]}
	# Parse results
	BACKEND_TOTAL_TESTS=$(grep -Eo 'Tests run: [0-9]+' backend-test-output.log | awk '{sum+=$3} END{print sum+0}')
	BACKEND_FAILURES=$(grep -Eo 'Failures: [0-9]+' backend-test-output.log | awk '{sum+=$2} END{print sum+0}')
	BACKEND_ERRORS=$(grep -Eo 'Errors: [0-9]+' backend-test-output.log | awk '{sum+=$2} END{print sum+0}')
	BACKEND_SKIPPED=$(grep -Eo 'Skipped: [0-9]+' backend-test-output.log | awk '{sum+=$2} END{print sum+0}')
	BACKEND_FAILED_TESTS=$(awk '/Failed tests:/{flag=1;next}/^$/{flag=0}flag' backend-test-output.log | tr -d '\r')

	# Compute passed tests for backend (avoid negative results)
	BACKEND_PASSED=$(( ${BACKEND_TOTAL_TESTS:-0} - ${BACKEND_FAILURES:-0} - ${BACKEND_ERRORS:-0} - ${BACKEND_SKIPPED:-0} ))
	if [ "$BACKEND_PASSED" -lt 0 ]; then
		BACKEND_PASSED=0
	fi

	# Collect backend test source files (to double-check what's available)
	if [ -d src/test/java ]; then
		BACKEND_TEST_FILES=$(find src/test/java -type f -name '*Test*.java' -print 2>/dev/null | sed 's|^src/test/java/||')
	else
		BACKEND_TEST_FILES=""
	fi

	# Collect surefire-reports executed testcases (if present)
	if [ -d target/surefire-reports ]; then
		BACKEND_TESTS_EXECUTED=$(grep -h "<testcase" target/surefire-reports/*.xml 2>/dev/null | sed -n 's/.*classname="\([^"]*\)".*/\1/p' | sort -u)
	else
		BACKEND_TESTS_EXECUTED=""
	fi
	popd > /dev/null
	if [ $status -eq 0 ]; then
		print_success "Backend tests passed"
	else
		print_error "Backend tests failed"
	fi
	return $status
}


run_frontend_tests() {
	print_section "Running frontend tests (pnpm test)"
	JEST_OUTPUT="$PROJECT_DIR/frontend-jest-results.json"
	rm -f "$JEST_OUTPUT" "$PROJECT_DIR/frontend-test-output.log"
	# Invoke the local Jest binary (preferred) or fall back to npx so flags are passed directly
	if [ -x "$FRONTEND_DIR/node_modules/.bin/jest" ]; then
		(cd "$FRONTEND_DIR" && "$FRONTEND_DIR/node_modules/.bin/jest" --json --outputFile="$JEST_OUTPUT") | tee "$PROJECT_DIR/frontend-test-output.log"
		local status=${PIPESTATUS[0]}
	else
		(cd "$FRONTEND_DIR" && npx jest --json --outputFile="$JEST_OUTPUT") | tee "$PROJECT_DIR/frontend-test-output.log"
		local status=${PIPESTATUS[0]}
	fi
	# Prefer parsing the Jest JSON output (more reliable). Fallback to grepping the console log when JSON isn't available.
	if [ -f "$JEST_OUTPUT" ]; then
		if command -v node >/dev/null 2>&1; then
			FRONTEND_TOTAL_TESTS=$(node -e "const fs=require('fs'); const j=JSON.parse(fs.readFileSync('$JEST_OUTPUT','utf8')||'{}'); console.log(j.numTotalTests||0)")
			FRONTEND_PASSED=$(node -e "const fs=require('fs'); const j=JSON.parse(fs.readFileSync('$JEST_OUTPUT','utf8')||'{}'); console.log(j.numPassedTests||0)")
			FRONTEND_FAILED=$(node -e "const fs=require('fs'); const j=JSON.parse(fs.readFileSync('$JEST_OUTPUT','utf8')||'{}'); console.log(j.numFailedTests||0)")
			FRONTEND_FAILED_TESTS=$(node -e "const fs=require('fs'); const j=JSON.parse(fs.readFileSync('$JEST_OUTPUT','utf8')||'{}'); (j.testResults||[]).filter(r=>r.status==='failed').map(r=>r.name).join('\\n')")
			# Compute skipped tests for frontend (total - passed - failed)
			FRONTEND_SKIPPED=$(( ${FRONTEND_TOTAL_TESTS:-0} - ${FRONTEND_PASSED:-0} - ${FRONTEND_FAILED:-0} ))
			if [ "$FRONTEND_SKIPPED" -lt 0 ]; then
				FRONTEND_SKIPPED=0
			fi
		else
			# Fallback to grepping the console output
			FRONTEND_TOTAL_TESTS=$(grep -Eo 'Tests: +[0-9]+ total' "$PROJECT_DIR/frontend-test-output.log" | awk '{sum+=$2} END{print sum+0}')
			FRONTEND_FAILED=$(grep -Eo 'Tests: +[0-9]+ failed' "$PROJECT_DIR/frontend-test-output.log" | awk '{sum+=$2} END{print sum+0}')
			FRONTEND_PASSED=$(grep -Eo 'Tests: +[0-9]+ passed' "$PROJECT_DIR/frontend-test-output.log" | awk '{sum+=$2} END{print sum+0}')
			FRONTEND_FAILED_TESTS=$(awk '/Test Suites:.*failed/{flag=1;next}/^$/{flag=0}flag' "$PROJECT_DIR/frontend-test-output.log" | tr -d '\\r')
		fi
	else
		# No JSON file produced; fall back to grepping console output
		FRONTEND_TOTAL_TESTS=$(grep -Eo 'Tests: +[0-9]+ total' "$PROJECT_DIR/frontend-test-output.log" | awk '{sum+=$2} END{print sum+0}')
		FRONTEND_FAILED=$(grep -Eo 'Tests: +[0-9]+ failed' "$PROJECT_DIR/frontend-test-output.log" | awk '{sum+=$2} END{print sum+0}')
		FRONTEND_PASSED=$(grep -Eo 'Tests: +[0-9]+ passed' "$PROJECT_DIR/frontend-test-output.log" | awk '{sum+=$2} END{print sum+0}')
		FRONTEND_FAILED_TESTS=$(awk '/Test Suites:.*failed/{flag=1;next}/^$/{flag=0}flag' "$PROJECT_DIR/frontend-test-output.log" | tr -d '\\r')
		# Compute skipped for fallback case as well
		FRONTEND_SKIPPED=$(( ${FRONTEND_TOTAL_TESTS:-0} - ${FRONTEND_PASSED:-0} - ${FRONTEND_FAILED:-0} ))
		if [ "$FRONTEND_SKIPPED" -lt 0 ]; then
			FRONTEND_SKIPPED=0
		fi
	fi

	# Collect frontend test files available (to double-check what's available)
	FRONTEND_TEST_FILES=$(find "$FRONTEND_DIR" -type f \( -name '*.test.*' -o -name '*.spec.*' \) -print 2>/dev/null | sed "s|$FRONTEND_DIR/||")

	# Try to collect tests mentioned in Jest output (if any)
	FRONTEND_TESTS_MENTIONED=$(grep -Eo "^\s*● .*" "$PROJECT_DIR/frontend-test-output.log" 2>/dev/null | sed 's/^\s*● //g' | sort -u)
	if [ $status -eq 0 ]; then
		print_success "Frontend tests passed"
	else
		print_error "Frontend tests failed"
	fi
	return $status
}


print_summary() {
	echo -e "\n${MAGENTA}${BOLD}==================== TEST SUMMARY ====================${NC}"
	echo -e "${CYAN}Backend:${NC}"
	echo -e "  Total:   ${BOLD}${BACKEND_TOTAL_TESTS}${NC}  Passed: ${GREEN}${BACKEND_PASSED}${NC}  Failures: ${RED}${BACKEND_FAILURES}${NC}  Errors: ${RED}${BACKEND_ERRORS}${NC}  Skipped: ${YELLOW}${BACKEND_SKIPPED}${NC}"
	if [ "$BACKEND_FAILED_TESTS" != "" ]; then
		echo -e "  ${RED}Failed tests:${NC}\n$BACKEND_FAILED_TESTS"
	fi
	echo -e "${CYAN}Frontend:${NC}"
	echo -e "  Total:   ${BOLD}${FRONTEND_TOTAL_TESTS}${NC}  Passed: ${GREEN}${FRONTEND_PASSED}${NC}  Failed: ${RED}${FRONTEND_FAILED}${NC}  Skipped: ${YELLOW}${FRONTEND_SKIPPED}${NC}"
	if [ "$FRONTEND_FAILED_TESTS" != "" ]; then
		echo -e "  ${RED}Failed tests:${NC}\n$FRONTEND_FAILED_TESTS"
	fi
	echo -e "${MAGENTA}${BOLD}======================================================${NC}\n"
}

main() {
	print_header "I Love Shopping — Full Test Suite"

	# Determine run mode from first arg
	# Default: run backend unit tests and frontend tests
	RUN_BACKEND=true
	RUN_FRONTEND=true
	BACKEND_RUN_MODE="test"  # 'test' -> mvn test, 'verify' -> mvn verify

	case "$1" in
		unit)
			BACKEND_RUN_MODE="test"
			RUN_BACKEND=true
			RUN_FRONTEND=true
			;;
		backend)
			BACKEND_RUN_MODE="verify"
			RUN_BACKEND=true
			RUN_FRONTEND=false
			;;
		backend-unit)
			BACKEND_RUN_MODE="test"
			RUN_BACKEND=true
			RUN_FRONTEND=false
			;;
		frontend)
			RUN_BACKEND=false
			RUN_FRONTEND=true
			;;
		all|"")
			BACKEND_RUN_MODE="test"
			RUN_BACKEND=true
			RUN_FRONTEND=true
			;;
		*)
			print_warning "Unknown mode '$1'"
			echo "Usage: $0 [unit|backend|backend-unit|frontend|all]"
			exit 2
			;;
	esac

	if [ "$RUN_BACKEND" = true ]; then
		run_backend_tests
		backend_status=$?
	else
		backend_status=0
	fi
	print_divider
	if [ "$RUN_FRONTEND" = true ]; then
		run_frontend_tests
		frontend_status=$?
	else
		frontend_status=0
	fi
	print_divider

	# Print discovered/available test files right before the summary so user can double-check
	print_section "Discovered test files"
	print_info "Backend test source files (src/test/java):"
	if [ -n "$BACKEND_TEST_FILES" ]; then
		while IFS= read -r f; do
			print_detail "$f"
		done <<< "$BACKEND_TEST_FILES"
	else
		print_warning "No backend test source files found."
	fi
	if [ -n "$BACKEND_TESTS_EXECUTED" ]; then
		print_info "Backend testcases recorded by surefire-reports (executed):"
		while IFS= read -r f; do
			print_detail "$f"
		done <<< "$BACKEND_TESTS_EXECUTED"
	fi

	print_info "Frontend test files (project):"
	if [ -n "$FRONTEND_TEST_FILES" ]; then
		while IFS= read -r f; do
			print_detail "$f"
		done <<< "$FRONTEND_TEST_FILES"
	else
		print_warning "No frontend test files found."
	fi
	if [ -n "$FRONTEND_TESTS_MENTIONED" ]; then
		print_info "Frontend tests mentioned in Jest output (if any):"
		while IFS= read -r f; do
			print_detail "$f"
		done <<< "$FRONTEND_TESTS_MENTIONED"
	fi
	print_summary
	if [ $backend_status -eq 0 ] && [ $frontend_status -eq 0 ]; then
		print_success "All tests passed!"
		exit 0
	else
		print_error "Some tests failed. See summary above."
		exit 1
	fi
}

main "$@"
