#!/bin/bash

# Script to automate load testing execution
# Runs tests for all strategies and thread counts

set -e

STRATEGIES=("NO_LOCK" "OPTIMISTIC" "REDIS")
THREADS=(100 500 1000)
BASE_URL="http://localhost:8080"
RESULTS_DIR="./jmeter/results"
JMETER_HOME="/path/to/apache-jmeter-5.6"

# Colors for output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo "========================================"
echo "Flash Sale Load Testing Script"
echo "========================================"
echo ""

# Create results directory
mkdir -p $RESULTS_DIR

# Function to reset stock via admin API
reset_stock() {
    echo -e "${YELLOW}Resetting stock to 10000...${NC}"
    curl -s -X POST $BASE_URL/api/v1/admin/reset \
        -H "Content-Type: application/json" \
        -d '{"productId":1,"stock":10000}' > /dev/null

    if [ $? -eq 0 ]; then
        echo -e "${GREEN}Stock reset complete${NC}"
    else
        echo -e "${RED}Failed to reset stock${NC}"
        exit 1
    fi

    sleep 3
}

# Function to verify consistency
verify_consistency() {
    local strategy=$1
    local threads=$2

    echo -e "${YELLOW}Verifying consistency...${NC}"

    # Query database for consistency check
    PGPASSWORD=admin123 psql -h localhost -U admin -d flashsale -t -c \
        "SELECT
            10000 - (SELECT stock FROM products WHERE id=1) as expected_sold,
            (SELECT COUNT(*) FROM orders WHERE product_id=1) as actual_sold,
            ABS(10000 - (SELECT stock FROM products WHERE id=1) -
                (SELECT COUNT(*) FROM orders WHERE product_id=1)) as discrepancy;" \
        > $RESULTS_DIR/${strategy}_${threads}_consistency.txt

    cat $RESULTS_DIR/${strategy}_${threads}_consistency.txt
}

# Function to run JMeter test
run_jmeter_test() {
    local strategy=$1
    local threads=$2
    local jmx_file="./jmeter/scenarios/flash-sale-test-${threads}.jmx"
    local timestamp=$(date +%Y%m%d_%H%M%S)
    local result_file="$RESULTS_DIR/${strategy}_${threads}_${timestamp}"

    echo -e "${YELLOW}Running JMeter test...${NC}"
    echo "  Strategy: $strategy"
    echo "  Threads: $threads"
    echo "  JMX File: $jmx_file"

    $JMETER_HOME/bin/jmeter -n -t $jmx_file \
        -Jstrategy=$strategy \
        -l ${result_file}.jtl \
        -e -o ${result_file}_report

    if [ $? -eq 0 ]; then
        echo -e "${GREEN}Test completed successfully${NC}"
    else
        echo -e "${RED}Test failed${NC}"
        exit 1
    fi
}

# Main test execution loop
for strategy in "${STRATEGIES[@]}"; do
    for thread in "${THREADS[@]}"; do
        echo ""
        echo "========================================"
        echo -e "${GREEN}Test: $strategy with $thread threads${NC}"
        echo "========================================"
        echo ""

        # Reset stock before each test
        reset_stock

        # Run JMeter test
        run_jmeter_test $strategy $thread

        # Verify consistency
        verify_consistency $strategy $thread

        echo ""
        echo -e "${GREEN}Test complete. Waiting 10s before next test...${NC}"
        sleep 10
    done
done

echo ""
echo "========================================"
echo -e "${GREEN}All tests completed!${NC}"
echo "========================================"
echo "Results saved in: $RESULTS_DIR"
echo ""