#!/bin/bash

# Configuration
SESSION_NAME="questgpt"
BACKEND_PORT=8080
FRONTEND_PORT=3000

# SSH key paths - use a dedicated key for backend to get a stable URL
# If no dedicated key exists, fall back to default
BACKEND_SSH_KEY="$HOME/.ssh/id_localhost_run_backend"
DEFAULT_SSH_KEY="$HOME/.ssh/id_rsa"

# Determine which key to use for backend
if [ -f "$BACKEND_SSH_KEY" ]; then
    BE_KEY_OPT="-i $BACKEND_SSH_KEY"
    echo "Using dedicated backend SSH key: $BACKEND_SSH_KEY"
else
    BE_KEY_OPT=""
    echo "Using default SSH key for backend tunnel"
    echo "TIP: Generate a dedicated key for stable backend URL:"
    echo "     ssh-keygen -t rsa -f ~/.ssh/id_localhost_run_backend -N ''"
fi

# Base tunnel command (separate connections)
TUNNEL_BASE="ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o ControlPath=none"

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

# Clean up any old tunnel URL files
rm -f /tmp/be_tunnel_url.txt /tmp/fe_tunnel_url.txt

# 2. Create new detached session
tmux new-session -d -s $SESSION_NAME

# 3. Window 0: Database (Docker)
tmux rename-window -t $SESSION_NAME:0 'database'
tmux send-keys -t $SESSION_NAME:0 'docker compose up' C-m
echo "Starting Database..."

# 4. Window 1: Backend Tunnel (Port 8080)
# Capture tunnel URL to a file for later use
tmux new-window -t $SESSION_NAME -n 'be-tunnel'
tmux send-keys -t $SESSION_NAME:1 "$TUNNEL_BASE $BE_KEY_OPT -R 80:localhost:$BACKEND_PORT localhost.run 2>&1 | tee >(grep -oE 'https://[a-zA-Z0-9.-]+\.localhost\.run' | head -1 > /tmp/be_tunnel_url.txt)" C-m
echo "Starting Backend Tunnel..."

# 5. Window 2: Frontend Tunnel (Port 3000)
# Capture tunnel URL to a file
tmux new-window -t $SESSION_NAME -n 'fe-tunnel'
tmux send-keys -t $SESSION_NAME:2 "$TUNNEL_BASE -R 80:localhost:$FRONTEND_PORT localhost.run 2>&1 | tee >(grep -oE 'https://[a-zA-Z0-9.-]+\.localhost\.run' | head -1 > /tmp/fe_tunnel_url.txt)" C-m
echo "Starting Frontend Tunnel..."

# 6. Wait for tunnel URLs to be available
echo "Waiting for tunnel URLs..."
WAIT_COUNT=0
MAX_WAIT=30
while [ ! -s /tmp/be_tunnel_url.txt ] && [ $WAIT_COUNT -lt $MAX_WAIT ]; do
    sleep 1
    WAIT_COUNT=$((WAIT_COUNT + 1))
done

if [ -s /tmp/be_tunnel_url.txt ]; then
    BE_TUNNEL_URL=$(cat /tmp/be_tunnel_url.txt)
    echo "Backend Tunnel URL: $BE_TUNNEL_URL"
    
    # Create/update frontend .env with the backend URL
    echo "REACT_APP_API_URL=${BE_TUNNEL_URL}/api" > frontend/.env
    echo "Updated frontend/.env with backend URL"
else
    echo "WARNING: Could not detect backend tunnel URL automatically."
    echo "You will need to manually update frontend/.env"
fi

# 7. Window 3: Backend
tmux new-window -t $SESSION_NAME -n 'backend'
# Wait for DB to be ready (simple sleep)
tmux send-keys -t $SESSION_NAME:3 'sleep 5 && cd backend && export SPRING_PROFILES_ACTIVE=dev && java -jar backend-0.0.1-SNAPSHOT.jar' C-m
echo "Starting Backend..."

# 8. Window 4: Frontend
tmux new-window -t $SESSION_NAME -n 'frontend'
# Give backend tunnel time to stabilize, then start frontend
tmux send-keys -t $SESSION_NAME:4 'sleep 3 && cd frontend && [ ! -d "node_modules" ] && npm install; HOST=0.0.0.0 DANGEROUSLY_DISABLE_HOST_CHECK=true npm start' C-m
echo "Starting Frontend..."

# Wait a moment for frontend tunnel
sleep 3
if [ -s /tmp/fe_tunnel_url.txt ]; then
    FE_TUNNEL_URL=$(cat /tmp/fe_tunnel_url.txt)
    echo ""
    echo "==================================================="
    echo "  🎮 QuestGPT Deployment Complete!"
    echo "==================================================="
    echo ""
    echo "  Frontend URL: $FE_TUNNEL_URL"
    echo "  Backend URL:  $BE_TUNNEL_URL"
    echo ""
    echo "  Access the game at: $FE_TUNNEL_URL"
    echo ""
    echo "==================================================="
else
    echo ""
    echo "---------------------------------------------------"
    echo "Deployment running in tmux session '$SESSION_NAME'!"
    echo "---------------------------------------------------"
    echo "Check Window 1 (be-tunnel) and Window 2 (fe-tunnel) for URLs"
fi

echo ""
echo "To view logs: tmux attach -t $SESSION_NAME"
echo "To detach: Press 'Ctrl+B' then 'd'"
echo ""

# Cleanup temp files (URLs will be regenerated on next deploy)
# Keep them for reference during this session
# rm -f /tmp/be_tunnel_url.txt /tmp/fe_tunnel_url.txt
