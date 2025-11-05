#!/bin/bash

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Database connection details
CONTAINER="questgpt-mysql"
DB_USER="root"
DB_PASS="1234"
DB_NAME="questgpt"

echo -e "${RED}╔════════════════════════════════════════════╗${NC}"
echo -e "${RED}║     QuestGPT Database Cleaner              ║${NC}"
echo -e "${RED}║     ⚠️  WARNING: DESTRUCTIVE OPERATION     ║${NC}"
echo -e "${RED}╚════════════════════════════════════════════╝${NC}\n"

# Check if container is running
if ! docker ps | grep -q $CONTAINER; then
    echo -e "${RED}Error: MySQL container '$CONTAINER' is not running${NC}"
    exit 1
fi

# Function to run MySQL query
run_query() {
    docker exec $CONTAINER mysql -u$DB_USER -p$DB_PASS $DB_NAME -e "$1" 2>/dev/null
}

# Show current table counts
echo -e "${YELLOW}Current database state:${NC}"
run_query "
SELECT 'game_sessions' as Table_Name, COUNT(*) as Row_Count FROM game_sessions
UNION ALL SELECT 'enemies', COUNT(*) FROM enemies
UNION ALL SELECT 'battle_events', COUNT(*) FROM battle_events
UNION ALL SELECT 'shop_events', COUNT(*) FROM shop_events
UNION ALL SELECT 'items', COUNT(*) FROM items
UNION ALL SELECT 'item_stats', COUNT(*) FROM item_stats
UNION ALL SELECT 'signals', COUNT(*) FROM signals;
"
echo ""

# Confirmation prompt
echo -e "${RED}⚠️  This will DELETE ALL DATA from all tables!${NC}"
echo -e "${YELLOW}This action cannot be undone.${NC}\n"
read -p "Are you sure you want to continue? (type 'yes' to confirm): " confirmation

if [ "$confirmation" != "yes" ]; then
    echo -e "\n${GREEN}Operation cancelled. No data was deleted.${NC}"
    exit 0
fi

echo -e "\n${BLUE}Clearing all tables...${NC}\n"

# Disable foreign key checks, truncate all tables, re-enable foreign key checks
run_query "
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE battle_events;
TRUNCATE TABLE shop_events;
TRUNCATE TABLE items;
TRUNCATE TABLE enemies;
TRUNCATE TABLE game_sessions;
TRUNCATE TABLE item_stats;
TRUNCATE TABLE signals;

SET FOREIGN_KEY_CHECKS = 1;
"

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ All tables have been cleared successfully!${NC}\n"
    
    # Show new counts (should all be 0)
    echo -e "${YELLOW}New database state:${NC}"
    run_query "
    SELECT 'game_sessions' as Table_Name, COUNT(*) as Row_Count FROM game_sessions
    UNION ALL SELECT 'enemies', COUNT(*) FROM enemies
    UNION ALL SELECT 'battle_events', COUNT(*) FROM battle_events
    UNION ALL SELECT 'shop_events', COUNT(*) FROM shop_events
    UNION ALL SELECT 'items', COUNT(*) FROM items
    UNION ALL SELECT 'item_stats', COUNT(*) FROM item_stats
    UNION ALL SELECT 'signals', COUNT(*) FROM signals;
    "
    echo ""
    echo -e "${GREEN}Database is now empty and ready for testing! 🎮${NC}"
else
    echo -e "${RED}✗ Error clearing tables. Please check the database.${NC}"
    exit 1
fi

echo -e "\n${BLUE}╔════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║           Operation Complete               ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════╝${NC}"

