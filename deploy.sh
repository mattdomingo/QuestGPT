#!/bin/bash

# Configuration
SESSION_NAME="questgpt"
BACKEND_PORT=8080
FRONTEND_PORT=3000
# Authenticated tunnel (uses ~/.ssh/id_rsa by default)
TUNNEL_CMD="ssh -o StrictHostKeyChecking=no -R 80:localhost"

echo "Starting QuestGPT Deployment..."

# 1. Check if session exists and kill it
tmux kill-session -t $SESSION_NAME 2>/dev/null

# 2. Create new detached session
tmux new-session -d -s $SESSION_NAME

# 3. Window 0: Database (Docker)
tmux rename-window -t $SESSION_NAME:0 'database'
tmux send-keys -t $SESSION_NAME:0 'docker compose up' C-m

# 4. Window 1: Backend
tmux new-window -t $SESSION_NAME -n 'backend'
# Wait for DB to be ready (simple sleep)
tmux send-keys -t $SESSION_NAME:1 'sleep 5 && cd backend && export SPRING_PROFILES_ACTIVE=dev && java -jar backend-0.0.1-SNAPSHOT.jar' C-m

# 5. Window 2: Backend Tunnel (Port 8080)
tmux new-window -t $SESSION_NAME -n 'be-tunnel'
# Using authenticated localhost.run (assumes ~/.ssh/id_rsa is registered)
tmux send-keys -t $SESSION_NAME:2 "$TUNNEL_CMD:$BACKEND_PORT localhost.run" C-m

# 6. Window 3: Frontend
tmux new-window -t $SESSION_NAME -n 'frontend'
tmux send-keys -t $SESSION_NAME:3 'cd frontend && npm start' C-m

# 7. Window 4: Frontend Tunnel (Port 3000)
tmux new-window -t $SESSION_NAME -n 'fe-tunnel'
# Using authenticated localhost.run (assumes ~/.ssh/id_rsa is registered)
tmux send-keys -t $SESSION_NAME:4 "$TUNNEL_CMD:$FRONTEND_PORT localhost.run" C-m

echo "Deployment started in tmux session '$SESSION_NAME'!"
echo "---------------------------------------------------"
echo "To view logs and get URLs:"
echo "  tmux attach -t $SESSION_NAME"
echo ""
echo "To detach (leave running):"
echo "  Press 'Ctrl+B' then 'd'"
echo "---------------------------------------------------"

