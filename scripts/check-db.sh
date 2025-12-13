#!/bin/bash

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
CYAN='\033[0;36m'
MAGENTA='\033[0;35m'
NC='\033[0m' # No Color

# Database connection details
CONTAINER="questgpt-mysql"
DB_USER="root"
DB_PASS="1234"
DB_NAME="questgpt"

echo -e "${BLUE}╔════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║   QuestGPT Database Full Inspector        ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════╝${NC}\n"

# Check if container is running
if ! docker ps | grep -q $CONTAINER; then
    echo -e "${RED}Error: MySQL container '$CONTAINER' is not running${NC}"
    exit 1
fi

# Function to run MySQL query
run_query() {
    docker exec $CONTAINER mysql -u$DB_USER -p$DB_PASS $DB_NAME -e "$1" 2>/dev/null
}

# Function to show table structure and data
show_table_full() {
    local table=$1
    local icon=$2
    local limit=${3:-10}
    
    echo -e "${CYAN}${icon} TABLE: ${table}${NC}"
    echo -e "${YELLOW}Structure:${NC}"
    run_query "DESCRIBE $table;"
    echo ""
    
    echo -e "${YELLOW}Data (up to ${limit} rows):${NC}"
    run_query "SELECT * FROM $table LIMIT $limit;"
    echo ""
    echo -e "${MAGENTA}────────────────────────────────────────────${NC}"
    echo ""
}

# Summary section
echo -e "${GREEN}📊 DATABASE OVERVIEW${NC}\n"

echo -e "${YELLOW}Available Tables:${NC}"
run_query "SHOW TABLES;"
echo ""

echo -e "${YELLOW}Row Counts:${NC}"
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
echo -e "${MAGENTA}════════════════════════════════════════════${NC}\n"

# Detailed table views
echo -e "${GREEN}📋 DETAILED TABLE VIEWS${NC}\n"

show_table_full "game_sessions" "🎮" 5
show_table_full "enemies" "👹" 10
show_table_full "battle_events" "⚔️" 10
show_table_full "shop_events" "🏪" 10
show_table_full "items" "🎒" 10
show_table_full "item_stats" "📦" 10
show_table_full "signals" "📡" 10

echo -e "${BLUE}╔════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║           End of Report                    ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════╝${NC}"