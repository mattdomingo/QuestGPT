-- Add healing purchase count columns to game_sessions

ALTER TABLE game_sessions 
ADD COLUMN heal_purchase_count INT NOT NULL DEFAULT 0,
ADD COLUMN stamina_purchase_count INT NOT NULL DEFAULT 0;

