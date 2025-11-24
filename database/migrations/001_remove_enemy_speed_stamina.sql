-- Migration: Remove unused speed and stamina columns from enemies table
-- Date: 2024-11-24
-- Reason: Refactored Enemy entity to remove unused fields (speed and stamina)
--         These fields were never used in combat mechanics
-- Related files: Enemy.java, FightService.java

USE questgpt;

-- Check if columns exist before dropping (makes migration idempotent)
SET @exist_speed := (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = 'questgpt' 
    AND TABLE_NAME = 'enemies' 
    AND COLUMN_NAME = 'speed'
);

SET @exist_stamina := (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = 'questgpt' 
    AND TABLE_NAME = 'enemies' 
    AND COLUMN_NAME = 'stamina'
);

-- Drop speed column if it exists
SET @sql_speed := IF(@exist_speed > 0, 
    'ALTER TABLE enemies DROP COLUMN speed;', 
    'SELECT "Column speed does not exist, skipping" AS message;'
);
PREPARE stmt FROM @sql_speed;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Drop stamina column if it exists
SET @sql_stamina := IF(@exist_stamina > 0, 
    'ALTER TABLE enemies DROP COLUMN stamina;', 
    'SELECT "Column stamina does not exist, skipping" AS message;'
);
PREPARE stmt FROM @sql_stamina;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'Migration 001_remove_enemy_speed_stamina.sql completed successfully' AS status;

