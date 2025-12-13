#!/bin/bash

# Apply Database Migrations Script
# This script applies all pending database migrations in order

set -e  # Exit on error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${YELLOW}=== QuestGPT Database Migration Tool ===${NC}\n"

# Check if MySQL is running
if ! docker ps | grep -q mysql; then
    echo -e "${RED}Error: MySQL container is not running${NC}"
    echo "Please start your services with: docker-compose up -d"
    exit 1
fi

# Get MySQL container name
CONTAINER=$(docker ps --format '{{.Names}}' | grep mysql)

if [ -z "$CONTAINER" ]; then
    echo -e "${RED}Error: Could not find MySQL container${NC}"
    exit 1
fi

echo -e "${GREEN}Found MySQL container: ${CONTAINER}${NC}\n"

# Get the directory where this script is located and find project root
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [[ "$SCRIPT_DIR" == */scripts ]]; then
    PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
else
    PROJECT_ROOT="$SCRIPT_DIR"
fi

# Directory containing migration files
MIGRATION_DIR="${PROJECT_ROOT}/database/migrations"

# Check if migration directory exists
if [ ! -d "$MIGRATION_DIR" ]; then
    echo -e "${RED}Error: Migration directory not found: ${MIGRATION_DIR}${NC}"
    exit 1
fi

# Count migration files
MIGRATION_COUNT=$(ls -1 ${MIGRATION_DIR}/*.sql 2>/dev/null | wc -l)

if [ "$MIGRATION_COUNT" -eq 0 ]; then
    echo -e "${YELLOW}No migration files found in ${MIGRATION_DIR}${NC}"
    exit 0
fi

echo -e "${YELLOW}Found ${MIGRATION_COUNT} migration file(s)${NC}\n"

# Apply each migration in order
for migration in ${MIGRATION_DIR}/*.sql; do
    if [ -f "$migration" ]; then
        filename=$(basename "$migration")
        echo -e "${YELLOW}Applying migration: ${filename}${NC}"
        
        # Execute migration using docker exec
        if docker exec -i ${CONTAINER} mysql -uroot -p1234 questgpt < "$migration"; then
            echo -e "${GREEN}✓ Successfully applied: ${filename}${NC}\n"
        else
            echo -e "${RED}✗ Failed to apply: ${filename}${NC}"
            exit 1
        fi
    fi
done

echo -e "${GREEN}=== All migrations applied successfully ===${NC}"
echo -e "${YELLOW}Note: Restart your backend application to see changes${NC}"

