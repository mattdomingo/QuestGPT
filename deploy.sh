#!/bin/bash

# Configuration
SESSION_NAME="questgpt"
BACKEND_PORT=8080
FRONTEND_PORT=3000
# Authenticated tunnel (uses ~/.ssh/id_rsa by default)
# Use ControlPath=none to ensure multiple distinct connections (and distinct URLs)
TUNNEL_CMD="ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o ControlPath=none -R 80:localhost"

echo "Starting QuestGPT Deployment..."

# 0. Check for Backend JAR
if [ ! -f "backend/backend-0.0.1-SNAPSHOT.jar" ]; then
    echo "Error: Backend JAR not found!"
    echo "Please upload it from your laptop using:"
    echo "scp build/libs/backend-0.0.1-SNAPSHOT.jar <user>@<host>:~/Project_01/backend/"
    exit 1
fi

# 1. Check if session exists and kill it
tmux kill-session -t $SESSION_NAME 2>/dev/null
echo "Stopped previous session (if any)."

# 2. Create new detached session
tmux new-session -d -s $SESSION_NAME

# 3. Window 0: Database (Docker)
tmux rename-window -t $SESSION_NAME:0 'database'
tmux send-keys -t $SESSION_NAME:0 'docker compose up' C-m
echo "Starting Database..."

# 4. Window 1: Backend Tunnel (Port 8080)
# Start tunnels EARLY so you can get the URL quickly
tmux new-window -t $SESSION_NAME -n 'be-tunnel'
<<<<<<< HEAD
# Use authenticated tunnel for Backend (Stable URL)
=======
>>>>>>> 0398a29 (VM: configs)
tmux send-keys -t $SESSION_NAME:1 "$TUNNEL_CMD:$BACKEND_PORT localhost.run" C-m
echo "Starting Backend Tunnel..."

# 5. Window 2: Frontend Tunnel (Port 3000)
tmux new-window -t $SESSION_NAME -n 'fe-tunnel'
<<<<<<< HEAD
# Force ANONYMOUS tunnel for Frontend to get a DIFFERENT URL (ignore local keys)
# We use "nokey" user explicitly and point IdentityFile to /dev/null
tmux send-keys -t $SESSION_NAME:2 "ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o IdentityFile=/dev/null -R 80:localhost:$FRONTEND_PORT nokey@localhost.run" C-m
=======
tmux send-keys -t $SESSION_NAME:2 "$TUNNEL_CMD:$FRONTEND_PORT localhost.run" C-m
>>>>>>> 0398a29 (VM: configs)
echo "Starting Frontend Tunnel..."

# 6. Window 3: Backend
tmux new-window -t $SESSION_NAME -n 'backend'
# Wait for DB to be ready (simple sleep)
tmux send-keys -t $SESSION_NAME:3 'sleep 5 && cd backend && export SPRING_PROFILES_ACTIVE=dev && java -jar backend-0.0.1-SNAPSHOT.jar' C-m
echo "Starting Backend..."

# 7. Window 4: Frontend
tmux new-window -t $SESSION_NAME -n 'frontend'
# Start frontend (will pick up current .env)
# Install dependencies if missing, then start
tmux send-keys -t $SESSION_NAME:4 'cd frontend && [ ! -d "node_modules" ] && npm install; DANGEROUSLY_DISABLE_HOST_CHECK=true npm start' C-m
echo "Starting Frontend..."

echo "---------------------------------------------------"
echo "Deployment running in tmux session '$SESSION_NAME'!"
echo "---------------------------------------------------"
echo "NEXT STEPS:"
echo "1. Run 'tmux attach -t $SESSION_NAME'"
echo "2. Check Window 1 (be-tunnel) for the Backend URL"
echo "3. Update frontend/.env with REACT_APP_API_URL=<BackendURL>/api"
echo "4. Go to Window 4 (frontend), Ctrl+C, and run 'HOST=0.0.0.0 DANGEROUSLY_DISABLE_HOST_CHECK=true npm start' again to pick up the change."
echo "---------------------------------------------------"
echo "To detach: Press 'Ctrl+B' then 'd'"

