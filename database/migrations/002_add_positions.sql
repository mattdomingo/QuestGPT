-- Migration: Add position columns for directional combat (Safe version)
-- Adds player_position to game_sessions table
-- Adds enemy_position to enemies table
-- Both default to CENTER position
-- This version checks if columns exist before adding them

USE questgpt;

-- Add player_position to game_sessions table (if not exists)
SET @dbname = DATABASE();
SET @tablename = 'game_sessions';
SET @columnname = 'player_position';
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      (table_name = @tablename)
      AND (table_schema = @dbname)
      AND (column_name = @columnname)
  ) > 0,
  "SELECT 'Column player_position already exists' AS message",
  "ALTER TABLE game_sessions ADD COLUMN player_position VARCHAR(10) DEFAULT 'CENTER' AFTER speed"
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- Add enemy_position to enemies table (if not exists)
SET @tablename = 'enemies';
SET @columnname = 'enemy_position';
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      (table_name = @tablename)
      AND (table_schema = @dbname)
      AND (column_name = @columnname)
  ) > 0,
  "SELECT 'Column enemy_position already exists' AS message",
  "ALTER TABLE enemies ADD COLUMN enemy_position VARCHAR(10) DEFAULT 'CENTER' AFTER coins"
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- Update existing records to have CENTER position (if NULL)
UPDATE game_sessions SET player_position = 'CENTER' WHERE player_position IS NULL;
UPDATE enemies SET enemy_position = 'CENTER' WHERE enemy_position IS NULL;

SELECT 'Migration 002_add_positions.sql completed successfully' AS status;