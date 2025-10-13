-- create db and table
CREATE DATABASE IF NOT EXISTS questgpt;
USE questgpt;

CREATE TABLE IF NOT EXISTS signals (
  id INT AUTO_INCREMENT PRIMARY KEY,
  message VARCHAR(255) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- optional seed data
INSERT INTO signals (message) VALUES ('first seed'), ('second seed');

