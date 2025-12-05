-- Migration: Add stamina columns to enemies table for combat management
-- Reason: Combat refactor - enemies now have stamina that limits their attacks
--         Enemy must rest when stamina depleted, adding strategic depth
-- Related files: Enemy.java, FightService.java

USE questgpt;

-- Add current_stamina column if it doesn't exist
SET @exist_current_stamina := (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = 'questgpt' 
    AND TABLE_NAME = 'enemies' 
    AND COLUMN_NAME = 'current_stamina'
);

SET @sql_current_stamina := IF(@exist_current_stamina = 0, 
    'ALTER TABLE enemies ADD COLUMN current_stamina INT DEFAULT 50;', 
    'SELECT "Column current_stamina already exists, skipping" AS message;'
);
PREPARE stmt FROM @sql_current_stamina;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add max_stamina column if it doesn't exist
SET @exist_max_stamina := (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = 'questgpt' 
    AND TABLE_NAME = 'enemies' 
    AND COLUMN_NAME = 'max_stamina'
);

SET @sql_max_stamina := IF(@exist_max_stamina = 0, 
    'ALTER TABLE enemies ADD COLUMN max_stamina INT DEFAULT 50;', 
    'SELECT "Column max_stamina already exists, skipping" AS message;'
);
PREPARE stmt FROM @sql_max_stamina;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Update existing enemies to have default stamina values
UPDATE enemies SET current_stamina = 50, max_stamina = 50 WHERE current_stamina IS NULL;

SELECT 'Migration 003_add_enemy_stamina.sql completed successfully' AS status;

