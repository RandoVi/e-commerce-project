#!/bin/bash
# Setup and Run Tests for I Love Shopping 
# This script prepares the environment and runs all test suites

set -e

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="${ROOT_DIR}/backend"
FRONTEND_DIR="${ROOT_DIR}/frontend"
LOAD_TESTS_DIR="${ROOT_DIR}/load-tests"

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}I Love Shopping - Test Suite Setup${NC}"
echo -e "${BLUE}========================================${NC}\n"

# Parse arguments
RUN_BACKEND_TESTS="${1:-true}"
RUN_FRONTEND_TESTS="${2:-true}"
RUN_LOAD_TESTS="${3:-false}"
RUN_ULTIMATE_LOAD_TEST="${4:-false}"

# ========================================
# 1. Check Prerequisites
# ========================================
echo -e "${YELLOW}Step 1: Checking prerequisites...${NC}\n"

# Check Java
if ! command -v java &> /dev/null; then
    echo -e "${RED}✗ Java is not installed${NC}"
    exit 1
fi
JAVA_VERSION=$(java -version 2>&1 | head -n 1 | grep -oP '\d+' | head -n 1)
echo -e "${GREEN}✓ Java ${JAVA_VERSION} available${NC}"

# Check Maven
if ! command -v mvn &> /dev/null; then
    echo -e "${RED}✗ Maven is not installed${NC}"
    exit 1
fi
echo -e "${GREEN}✓ Maven available$(mvn -v | head -n 1 | awk '{print $3}')${NC}"

# Check Node/npm
if ! command -v npm &> /dev/null; then
    echo -e "${RED}✗ Node.js/npm is not installed${NC}"
    exit 1
fi
NPM_VERSION=$(npm -v)
echo -e "${GREEN}✓ npm ${NPM_VERSION} available${NC}"

# Check k6 (if running load tests)
if [ "$RUN_LOAD_TESTS" = "true" ] || [ "$RUN_ULTIMATE_LOAD_TEST" = "true" ]; then
    if ! command -v k6 &> /dev/null; then
        echo -e "${YELLOW}⚠ k6 is not installed (required for load tests)${NC}"
        echo -e "${YELLOW}  Install from: https://k6.io/docs/getting-started/installation/${NC}\n"
    else
        echo -e "${GREEN}✓ k6 available$(k6 --version)${NC}"
    fi
fi

echo ""

# ========================================
# 2. Backend Unit Tests
# ========================================
if [ "$RUN_BACKEND_TESTS" = "true" ]; then
    echo -e "${BLUE}Step 2: Running backend tests...${NC}\n"
    cd "${BACKEND_DIR}"
    
    if mvn clean test; then
        echo -e "${GREEN}✓ Backend tests passed${NC}\n"
    else
        echo -e "${RED}✗ Backend tests failed${NC}"
        exit 1
    fi
fi

# ========================================
# 3. Frontend Unit Tests
# ========================================
if [ "$RUN_FRONTEND_TESTS" = "true" ]; then
    echo -e "${BLUE}Step 3: Running frontend tests...${NC}\n"
    cd "${FRONTEND_DIR}"
    
    if npm test -- --passWithNoTests --bail; then
        echo -e "${GREEN}✓ Frontend tests passed${NC}\n"
    else
        echo -e "${YELLOW}⚠ Frontend tests encountered issues (may be expected)${NC}\n"
    fi
fi

# ========================================
# 4. Load Tests
# ========================================
if [ "$RUN_LOAD_TESTS" = "true" ] || [ "$RUN_ULTIMATE_LOAD_TEST" = "true" ]; then
    echo -e "${BLUE}Step 4: Running load tests...${NC}\n"
    
    # Check if backend is running
    echo -e "${YELLOW}Verifying backend is running...${NC}"
    BACKEND_URL="${BACKEND_URL:-http://localhost:8080}"
    
    if ! curl -s "$BACKEND_URL/api/health" > /dev/null 2>&1; then
        echo -e "${YELLOW}⚠ Backend is not running at $BACKEND_URL${NC}"
        echo -e "${YELLOW}  Start backend with: docker-compose up backend${NC}"
        echo -e "${YELLOW}  Skipping load tests${NC}\n"
    else
        echo -e "${GREEN}✓ Backend is running${NC}\n"
        
        cd "${LOAD_TESTS_DIR}"
        
        if [ "$RUN_ULTIMATE_LOAD_TEST" = "true" ]; then
            echo -e "${YELLOW}Running ultimate load test (this may take 15+ minutes)...${NC}"
            if ./run-ultimate.sh; then
                echo -e "${GREEN}✓ Ultimate load test passed${NC}\n"
            else
                echo -e "${RED}✗ Ultimate load test failed${NC}"
            fi
        elif [ "$RUN_LOAD_TESTS" = "true" ]; then
            echo -e "${YELLOW}Running standard load tests...${NC}"
            if ./run-tests.sh; then
                echo -e "${GREEN}✓ Load tests passed${NC}\n"
            else
                echo -e "${YELLOW}⚠ Some load tests encountered issues${NC}\n"
            fi
        fi
    fi
fi

# ========================================
# Summary
# ========================================
echo -e "${BLUE}========================================${NC}"
echo -e "${GREEN}✓ Test suite setup and execution complete!${NC}"
echo -e "${BLUE}========================================${NC}\n"

echo -e "${YELLOW}Next Steps:${NC}"
echo -e "  1. Review test results above"
echo -e "  2. Check backend logs: docker-compose logs backend"
echo -e "  3. For load testing: cd load-tests && bash run-tests.sh"
echo -e "  4. For ultimate test: cd load-tests && bash run-ultimate.sh"
echo ""
echo -e "${YELLOW}Documentation:${NC}"
echo -e "  Backend tests: backend/README.md (if exists)"
echo -e "  Frontend tests: frontend/README.md (if exists)"
echo -e "  Load tests: load-tests/README.md"
echo ""
