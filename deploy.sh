#!/bin/bash

# Configuration
SESSION_NAME="questgpt"
BACKEND_PORT=8080
FRONTEND_PORT=3000

# SSH key paths for localhost.run (each gives a unique persistent URL)
BACKEND_SSH_KEY="$HOME/.ssh/localhost_backend"   # Register with second email
FRONTEND_SSH_KEY="$HOME/.ssh/id_ed25519"         # Your default key (or change to specific key)

# SSH options
SSH_OPTS="-o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o ControlPath=none -o ServerAliveInterval=60"

echo "Starting QuestGPT Deployment..."

# Verify SSH keys exist
if [ ! -f "$BACKEND_SSH_KEY" ]; then
    echo "❌ Error: Backend SSH key not found at $BACKEND_SSH_KEY"
    echo "   Generate it with: ssh-keygen -t ed25519 -f $BACKEND_SSH_KEY"
    echo "   Then register at: https://localhost.run/register/"
    exit 1
fi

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
rm -f /tmp/be_tunnel_output.txt /tmp/fe_tunnel_output.txt

# 2. Create new detached session
tmux new-session -d -s $SESSION_NAME

# 3. Window 0: Database (Docker)
tmux rename-window -t $SESSION_NAME:0 'database'
tmux send-keys -t $SESSION_NAME:0 'docker compose up' C-m
echo "Starting Database..."

# 4. Window 1: Backend Tunnel (Port 8080)
# Use dedicated SSH key for persistent backend URL
tmux new-window -t $SESSION_NAME -n 'be-tunnel'
tmux send-keys -t $SESSION_NAME:1 "ssh $SSH_OPTS -i $BACKEND_SSH_KEY -R 80:localhost:$BACKEND_PORT localhost.run 2>&1 | tee /tmp/be_tunnel_output.txt" C-m
echo "Starting Backend Tunnel (persistent URL)..."

# 5. Window 2: Frontend Tunnel (Port 3000)
# Use dedicated SSH key for persistent frontend URL
tmux new-window -t $SESSION_NAME -n 'fe-tunnel'
tmux send-keys -t $SESSION_NAME:2 "ssh $SSH_OPTS -i $FRONTEND_SSH_KEY -R 80:localhost:$FRONTEND_PORT localhost.run 2>&1 | tee /tmp/fe_tunnel_output.txt" C-m
echo "Starting Frontend Tunnel (persistent URL)..."

# 6. Wait for tunnel URLs to be available
echo ""
echo "Waiting for tunnel URLs (up to 30 seconds)..."
WAIT_COUNT=0
MAX_WAIT=30

while [ $WAIT_COUNT -lt $MAX_WAIT ]; do
    sleep 1
    WAIT_COUNT=$((WAIT_COUNT + 1))
    
    # Try to extract URLs from output files (check for .lhr.life first, then .localhost.run)
    if [ -f /tmp/be_tunnel_output.txt ]; then
        BE_TUNNEL_URL=$(grep -oE 'https://[a-zA-Z0-9.-]+\.lhr\.life' /tmp/be_tunnel_output.txt 2>/dev/null | head -1)
        if [ -z "$BE_TUNNEL_URL" ]; then
            BE_TUNNEL_URL=$(grep -oE 'https://[a-zA-Z0-9.-]+\.localhost\.run' /tmp/be_tunnel_output.txt 2>/dev/null | head -1)
        fi
    fi
    
    if [ -f /tmp/fe_tunnel_output.txt ]; then
        FE_TUNNEL_URL=$(grep -oE 'https://[a-zA-Z0-9.-]+\.lhr\.life' /tmp/fe_tunnel_output.txt 2>/dev/null | head -1)
        if [ -z "$FE_TUNNEL_URL" ]; then
            FE_TUNNEL_URL=$(grep -oE 'https://[a-zA-Z0-9.-]+\.localhost\.run' /tmp/fe_tunnel_output.txt 2>/dev/null | head -1)
        fi
    fi
    
    # Check if we have both URLs and they're DIFFERENT
    if [ -n "$BE_TUNNEL_URL" ] && [ -n "$FE_TUNNEL_URL" ]; then
        if [ "$BE_TUNNEL_URL" != "$FE_TUNNEL_URL" ]; then
            echo ""
            echo "✓ Got unique tunnel URLs!"
            break
        fi
    fi
    
    printf "."
done
echo ""

# Verify we got different URLs
if [ -n "$BE_TUNNEL_URL" ] && [ -n "$FE_TUNNEL_URL" ]; then
    if [ "$BE_TUNNEL_URL" = "$FE_TUNNEL_URL" ]; then
        echo ""
        echo "❌ ERROR: Both tunnels got the same URL: $BE_TUNNEL_URL"
        echo "   Make sure you're using two different SSH keys registered with localhost.run"
        echo ""
    else
        echo "Backend URL:  $BE_TUNNEL_URL"
        echo "Frontend URL: $FE_TUNNEL_URL"
        
        # Create/update frontend .env with the backend URL
        echo "REACT_APP_API_URL=${BE_TUNNEL_URL}/api" > frontend/.env
        echo ""
        echo "✓ Updated frontend/.env with backend URL"
    fi
else
    echo ""
    echo "⚠️  Could not auto-detect tunnel URLs."
    echo "Check the tunnel windows manually:"
    echo "  tmux attach -t $SESSION_NAME"
    echo "  Window 1 = be-tunnel, Window 2 = fe-tunnel"
    echo ""
    echo "Once you have the backend URL, run:"
    echo "  echo 'REACT_APP_API_URL=https://YOUR-BACKEND-URL/api' > frontend/.env"
    echo "  Then restart the frontend in Window 4"
fi

# 7. Window 3: Backend
# Use 'vm' profile for VM deployment:
#   - MySQL: localhost:53336 (as mapped in docker-compose.yml)
#   - Ollama LLM: localhost:11434 (direct, no tunnel needed!)
tmux new-window -t $SESSION_NAME -n 'backend'
tmux send-keys -t $SESSION_NAME:3 'sleep 5 && cd backend && export SPRING_PROFILES_ACTIVE=vm && export DB_HOST=localhost && export DB_PORT=53336 && export DB_NAME=questgpt && export DB_USER=root && export DB_PASS=1234 && java -jar backend-0.0.1-SNAPSHOT.jar' C-m
echo ""
echo "Starting Backend (VM profile - direct localhost connections)..."

# 8. Window 4: Frontend
tmux new-window -t $SESSION_NAME -n 'frontend'
tmux send-keys -t $SESSION_NAME:4 'sleep 10 && cd frontend && [ ! -d "node_modules" ] && npm install; HOST=0.0.0.0 DANGEROUSLY_DISABLE_HOST_CHECK=true npm start' C-m
echo "Starting Frontend (will start after .env is ready)..."

echo ""
echo "==================================================="
if [ -n "$FE_TUNNEL_URL" ] && [ -n "$BE_TUNNEL_URL" ] && [ "$BE_TUNNEL_URL" != "$FE_TUNNEL_URL" ]; then
    echo "  🎮 QuestGPT Deployment Started!"
    echo "==================================================="
    echo ""
    echo "  Frontend (persistent): $FE_TUNNEL_URL"
    echo "  Backend (persistent):  $BE_TUNNEL_URL"
    echo ""
    echo "  Wait ~15 seconds for services to start, then visit:"
    echo "  👉 $FE_TUNNEL_URL"
else
    echo "  QuestGPT Deployment Started"
    echo "==================================================="
    echo "  Check tunnel windows for URLs"
fi
echo ""
echo "  To view logs: tmux attach -t $SESSION_NAME"
echo "  To detach:    Ctrl+B then d"
echo "  To switch windows: Ctrl+B then 0-4"
echo "==================================================="
