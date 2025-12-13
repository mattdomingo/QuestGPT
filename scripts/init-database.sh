#!/bin/bash
# Script to initialize the database after docker compose up
# Run this on the VM after starting the MySQL container

echo "Waiting for MySQL to be ready (10 seconds)..."
sleep 10

echo "Initializing database schema..."
docker exec -i questgpt-mysql mysql -u root -p1234 << 'EOF'
CREATE DATABASE IF NOT EXISTS questgpt;
USE questgpt;

CREATE TABLE IF NOT EXISTS signals (
  id INT AUTO_INCREMENT PRIMARY KEY,
  message VARCHAR(255) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO signals (message) VALUES ('first seed'), ('second seed');
EOF

echo ""
echo "Database initialization complete!"
echo "Verifying tables..."

docker exec -i questgpt-mysql mysql -u root -p1234 -e "USE questgpt; SHOW TABLES; SELECT * FROM signals;"

echo ""
echo "Setup complete! You can now connect your backend to this database."

