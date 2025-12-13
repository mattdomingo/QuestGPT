#!/bin/bash

# QuestGPT Startup Script
# This script handles SSH tunnel creation, backend startup, and frontend startup
# Supports both local Docker development and VM deployment modes

set -e  # Exit on any error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Configuration
BACKEND_PORT=8080
FRONTEND_PORT=3000
DB_PORT=3306
OLLAMA_PORT=11434
SSH_TUNNEL_PORT=3306

# Process IDs for cleanup
SSH_DB_PID=""
SSH_OLLAMA_PID=""
BACKEND_PID=""
FRONTEND_PID=""

# Function to print colored output
print_status() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Function to show usage
show_usage() {
    echo "Usage: $0 [OPTIONS]"
    echo ""
    echo "Options:"
    echo "  -m, --mode MODE     Deployment mode: 'local' or 'vm' (default: auto-detect)"
    echo "  -h, --host HOST     VM hostname for SSH tunnel (required for VM mode)"
    echo "  -u, --user USER     VM username for SSH tunnel (required for VM mode)"
    echo "  -p, --port PORT     Local port for SSH tunnel (default: 3306)"
    echo "  --help              Show this help message"
    echo ""
    echo "Examples:"
    echo "  $0                                              # Auto-detect mode"
    echo "  $0 --mode local --host vm12.cs.wisc.edu --user yournetid  # Local DB + VM LLM"
    echo "  $0 --mode vm --host vm12.cs.wisc.edu --user yournetid     # VM DB + VM LLM"
    echo ""
    echo "Local mode:"
    echo "  - Uses Docker Compose for local database"
    echo "  - Creates SSH tunnel to VM for OLLAMA/LLM (port 11434)"
    echo "  - You will be prompted for your VM password once"
    echo ""
    echo "VM mode:"
    echo "  - Creates SSH tunnels to VM database (port 3306) and OLLAMA (port 11434)"
    echo "  - You will be prompted for your VM password twice"
    echo "  - Tunnels remain open while services run"
    echo "  - Use Ctrl+C to stop all services and close tunnels"
}

# Function to cleanup processes on exit
cleanup() {
    print_status "Cleaning up processes..."
    
    if [ ! -z "$FRONTEND_PID" ]; then
        print_status "Stopping frontend (PID: $FRONTEND_PID)"
        kill $FRONTEND_PID 2>/dev/null || true
    fi
    
    if [ ! -z "$BACKEND_PID" ]; then
        print_status "Stopping backend (PID: $BACKEND_PID)"
        kill $BACKEND_PID 2>/dev/null || true
    fi
    
    if [ ! -z "$SSH_DB_PID" ]; then
        print_status "Stopping database SSH tunnel (PID: $SSH_DB_PID)"
        kill $SSH_DB_PID 2>/dev/null || true
    fi
    
    if [ ! -z "$SSH_OLLAMA_PID" ]; then
        print_status "Stopping OLLAMA SSH tunnel (PID: $SSH_OLLAMA_PID)"
        kill $SSH_OLLAMA_PID 2>/dev/null || true
    fi
    
    # Kill any processes on our ports
    print_status "Killing any remaining processes on ports $BACKEND_PORT and $FRONTEND_PORT"
    lsof -ti:$BACKEND_PORT | xargs kill 2>/dev/null || true
    lsof -ti:$FRONTEND_PORT | xargs kill 2>/dev/null || true
    
    print_success "Cleanup completed"
    exit 0
}

# Function to cleanup from previous runs
cleanup_previous_runs() {
    print_status "Cleaning up from previous runs..."
    
    # Kill any existing SSH tunnels (database and OLLAMA)
    print_status "Stopping existing SSH tunnels..."
    pkill -f "ssh.*-L.*3306" 2>/dev/null || true
    pkill -f "ssh.*-L.*3307" 2>/dev/null || true
    pkill -f "ssh.*-L.*3308" 2>/dev/null || true
    pkill -f "ssh.*-L.*11434" 2>/dev/null || true
    
    # Kill any processes on our main ports
    print_status "Killing processes on ports $BACKEND_PORT, $FRONTEND_PORT, DB ports, and OLLAMA port..."
    lsof -ti:$BACKEND_PORT | xargs kill 2>/dev/null || true
    lsof -ti:$FRONTEND_PORT | xargs kill 2>/dev/null || true
    lsof -ti:3306 | xargs kill 2>/dev/null || true
    lsof -ti:3307 | xargs kill 2>/dev/null || true
    lsof -ti:3308 | xargs kill 2>/dev/null || true
    lsof -ti:11434 | xargs kill 2>/dev/null || true
    
    # Kill any existing Gradle/Java processes for this project
    print_status "Stopping existing backend processes..."
    pkill -f "gradle.*bootRun" 2>/dev/null || true
    pkill -f "java.*backend" 2>/dev/null || true
    
    # Kill any existing npm/node processes for this project
    print_status "Stopping existing frontend processes..."
    pkill -f "npm.*start" 2>/dev/null || true
    pkill -f "react-scripts.*start" 2>/dev/null || true
    
    # Wait a moment for processes to fully terminate
    sleep 2
    
    print_success "Previous run cleanup completed"
}

# Set up signal handlers for cleanup
trap cleanup SIGINT SIGTERM EXIT #trap cleanup function for SIGINT, SIGTERM, and EXIT signals

# Function to check if port is in use
check_port() {
    local port=$1
    if lsof -Pi :$port -sTCP:LISTEN -t >/dev/null 2>&1; then
        return 0  # Port is in use
    else
        return 1  # Port is free
    fi
}

# Function to wait for service to be ready
wait_for_service() {
    local url=$1
    local service_name=$2
    local max_attempts=30
    local attempt=1
    
    print_status "Waiting for $service_name to be ready..."
    
    while [ $attempt -le $max_attempts ]; do
        if curl -s "$url" >/dev/null 2>&1; then
            print_success "$service_name is ready!"
            return 0
        fi
        
        echo -n "."
        sleep 2
        attempt=$((attempt + 1))
    done
    
    print_error "$service_name failed to start within $((max_attempts * 2)) seconds"
    return 1
}

# Function to start local Docker database
start_local_database() {
    print_status "Starting local Docker database..."
    
    if ! command -v docker &> /dev/null; then
        print_error "Docker is not installed or not in PATH"
        exit 1
    fi
    
    if ! command -v docker-compose &> /dev/null && ! docker compose version &> /dev/null; then
        print_error "Docker Compose is not installed or not in PATH"
        exit 1
    fi
    
    # Start Docker Compose
    if docker compose version &> /dev/null; then
        docker compose up -d
    else
        docker-compose up -d
    fi
    
    # Wait for database to be ready
    print_status "Waiting for database to initialize..."
    sleep 10
    
    # Initialize database if needed
    # Get the directory where this script is located
    SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
    PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
    
    if [ -f "$SCRIPT_DIR/init-database.sh" ]; then
        print_status "Initializing database schema..."
        "$SCRIPT_DIR/init-database.sh"
    elif [ -f "$PROJECT_ROOT/init-database.sh" ]; then
        print_status "Initializing database schema..."
        "$PROJECT_ROOT/init-database.sh"
    fi
    
    print_success "Local database is ready"
}

# Function to create OLLAMA SSH tunnel only
create_ollama_tunnel() {
    local host=$1
    local user=$2
    
    print_status "Creating SSH tunnel to OLLAMA on $user@$host..."
    echo ""
    print_warning "You will be prompted for your VM password"
    echo ""
    
    # Check if port is already in use
    if check_port $OLLAMA_PORT; then
        print_warning "Port $OLLAMA_PORT (OLLAMA) is already in use. Attempting to kill existing process..."
        lsof -ti:$OLLAMA_PORT | xargs kill 2>/dev/null || true
        sleep 2
    fi
    
    # Create OLLAMA SSH tunnel in background (will prompt for password)
    print_status "Creating OLLAMA tunnel on port $OLLAMA_PORT..."
    echo -e "${YELLOW}>>> Enter your VM password for OLLAMA tunnel:${NC}"
    ssh -f -N -L $OLLAMA_PORT:localhost:11434 $user@$host
    
    # Wait a moment for tunnel to establish
    sleep 3
    
    # Get the PID of the SSH process for OLLAMA tunnel
    SSH_OLLAMA_PID=$(ps aux | grep "[s]sh.*-L.*$OLLAMA_PORT" | awk '{print $2}' | head -1)
    
    # Verify OLLAMA tunnel is working
    if check_port $OLLAMA_PORT; then
        print_success "OLLAMA SSH tunnel established on port $OLLAMA_PORT (PID: $SSH_OLLAMA_PID)"
        
        # Test OLLAMA connectivity
        print_status "Testing OLLAMA connection..."
        if curl -s --max-time 5 http://localhost:11434/api/tags >/dev/null 2>&1; then
            print_success "OLLAMA is accessible and responding"
        else
            print_warning "OLLAMA tunnel created but service may not be responding"
            print_warning "LLM features will use fallback descriptions"
        fi
    else
        print_warning "Failed to establish OLLAMA SSH tunnel"
        print_warning "LLM features will use fallback descriptions"
        # Don't exit - OLLAMA is optional
    fi
    
    echo ""
    print_success "OLLAMA SSH tunnel established!"
    echo ""
}

# Function to create SSH tunnels for database and OLLAMA
create_ssh_tunnels() {
    local host=$1
    local user=$2
    local db_local_port=$3
    
    print_status "Creating SSH tunnels to $user@$host..."
    echo ""
    print_warning "You will be prompted for your VM password twice (once for each tunnel)"
    echo ""
    
    # Check if ports are already in use
    if check_port $db_local_port; then
        print_warning "Port $db_local_port (database) is already in use. Attempting to kill existing process..."
        lsof -ti:$db_local_port | xargs kill 2>/dev/null || true
        sleep 2
    fi
    
    if check_port $OLLAMA_PORT; then
        print_warning "Port $OLLAMA_PORT (OLLAMA) is already in use. Attempting to kill existing process..."
        lsof -ti:$OLLAMA_PORT | xargs kill 2>/dev/null || true
        sleep 2
    fi
    
    # Create database SSH tunnel in background (will prompt for password)
    print_status "Creating database tunnel on port $db_local_port..."
    echo -e "${YELLOW}>>> Enter your VM password for DATABASE tunnel:${NC}"
    ssh -f -N -L 127.0.0.1:$db_local_port:127.0.0.1:3306 $user@$host
    
    # Wait a moment for tunnel to establish
    sleep 3
    
    # Get the PID of the SSH process for database tunnel
    SSH_DB_PID=$(ps aux | grep "[s]sh.*-L.*127.0.0.1:$db_local_port" | awk '{print $2}' | head -1)
    
    # Verify database tunnel is working
    if check_port $db_local_port; then
        print_success "Database SSH tunnel established on port $db_local_port (PID: $SSH_DB_PID)"
    else
        print_error "Failed to establish database SSH tunnel"
        print_error "Please check your credentials and VM connectivity"
        exit 1
    fi
    
    echo ""
    # Create OLLAMA SSH tunnel in background (will prompt for password)
    print_status "Creating OLLAMA tunnel on port $OLLAMA_PORT..."
    echo -e "${YELLOW}>>> Enter your VM password for OLLAMA tunnel:${NC}"
    ssh -f -N -L $OLLAMA_PORT:localhost:11434 $user@$host
    
    # Wait a moment for tunnel to establish
    sleep 3
    
    # Get the PID of the SSH process for OLLAMA tunnel
    SSH_OLLAMA_PID=$(ps aux | grep "[s]sh.*-L.*$OLLAMA_PORT" | awk '{print $2}' | head -1)
    
    # Verify OLLAMA tunnel is working
    if check_port $OLLAMA_PORT; then
        print_success "OLLAMA SSH tunnel established on port $OLLAMA_PORT (PID: $SSH_OLLAMA_PID)"
        
        # Test OLLAMA connectivity
        print_status "Testing OLLAMA connection..."
        if curl -s --max-time 5 http://localhost:11434/api/tags >/dev/null 2>&1; then
            print_success "OLLAMA is accessible and responding"
        else
            print_warning "OLLAMA tunnel created but service may not be responding"
            print_warning "LLM features will use fallback descriptions"
        fi
    else
        print_warning "Failed to establish OLLAMA SSH tunnel"
        print_warning "LLM features will use fallback descriptions"
        # Don't exit - OLLAMA is optional
    fi
    
    echo ""
    print_success "SSH tunnels established successfully!"
    print_status "Keep this terminal open. Press Ctrl+C to stop all services and close tunnels."
    echo ""
}

# Function to start backend
start_backend() {
    local mode=$1
    
    print_status "Starting backend in $mode mode..."
    
    cd backend
    
    # Load environment variables if .env exists
    if [ -f ".env" ]; then
        print_status "Loading environment variables from .env"
        # Filter out comments and empty lines, then export
        export $(grep -v '^#' .env | grep -v '^$' | xargs)
    fi
    
    # Start backend with appropriate profile
    if [ "$mode" = "vm" ]; then
        SPRING_PROFILES_ACTIVE=vm ./gradlew bootRun > ../backend.log 2>&1 &
    else
        SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun > ../backend.log 2>&1 &
    fi
    
    BACKEND_PID=$! #store process ID of backend in BACKEND_PID
    cd ..
    
    # Wait for backend to be ready
    if wait_for_service "http://localhost:$BACKEND_PORT/api/signals" "Backend"; then
        print_success "Backend started successfully (PID: $BACKEND_PID)"
    else
        print_error "Backend failed to start"
        exit 1
    fi
}

# Function to start frontend
start_frontend() {
    print_status "Starting frontend..."
    
    cd frontend
    
    # Check if node_modules exists
    if [ ! -d "node_modules" ]; then
        print_status "Installing frontend dependencies..."
        npm install
    fi
    
    # Start frontend
    npm start &
    FRONTEND_PID=$!
    cd ..
    
    # Wait for frontend to be ready
    if wait_for_service "http://localhost:$FRONTEND_PORT" "Frontend"; then
        print_success "Frontend started successfully (PID: $FRONTEND_PID)"
    else
        print_error "Frontend failed to start"
        exit 1
    fi
}

# Function to auto-detect deployment mode
auto_detect_mode() {
    # Check if .env file exists in backend (indicates VM mode)
    if [ -f "backend/.env" ]; then
        print_status "Found .env file in backend directory, using VM mode" >&2
        echo "vm"
    else
        print_status "No .env file found, using local Docker mode" >&2
        echo "local"
    fi
}

# Parse command line arguments
MODE=""
VM_HOST=""
VM_USER=""
LOCAL_PORT=$SSH_TUNNEL_PORT

while [[ $# -gt 0 ]]; do
    case $1 in
        -m|--mode)
            MODE="$2"
            shift 2
            ;;
        -h|--host)
            VM_HOST="$2"
            shift 2
            ;;
        -u|--user)
            VM_USER="$2"
            shift 2
            ;;
        -p|--port)
            LOCAL_PORT="$2"
            shift 2
            ;;
        --help)
            show_usage
            exit 0
            ;;
        *)
            print_error "Unknown option: $1"
            show_usage
            exit 1
            ;;
    esac
done

# Auto-detect mode if not specified
if [ -z "$MODE" ]; then
    MODE=$(auto_detect_mode)
fi

# Validate mode
if [ "$MODE" != "local" ] && [ "$MODE" != "vm" ]; then
    print_error "Invalid mode: $MODE. Must be 'local' or 'vm'"
    exit 1
fi

# Validate host/user requirements (needed for both local and VM modes for LLM access)
if [ "$MODE" = "vm" ] || [ "$MODE" = "local" ]; then
    if [ -z "$VM_HOST" ] || [ -z "$VM_USER" ]; then
        print_error "Both local and VM modes require --host and --user parameters to access OLLAMA/LLM"
        echo ""
        show_usage
        exit 1
    fi
fi

# Check if required tools are available
if ! command -v curl &> /dev/null; then
    print_error "curl is required but not installed"
    exit 1
fi

if ! command -v lsof &> /dev/null; then
    print_error "lsof is required but not installed"
    exit 1
fi

# Main execution
print_status "Starting QuestGPT in $MODE mode..."

# Clean up from previous runs first
cleanup_previous_runs

# Check for port conflicts after cleanup
if check_port $BACKEND_PORT; then
    print_warning "Port $BACKEND_PORT is still in use after cleanup"
fi

if check_port $FRONTEND_PORT; then
    print_warning "Port $FRONTEND_PORT is still in use after cleanup"
fi

# Start database and create tunnels based on mode
if [ "$MODE" = "local" ]; then
    # Local mode: Local Docker DB + OLLAMA tunnel to VM
    start_local_database
    create_ollama_tunnel "$VM_HOST" "$VM_USER"
    start_backend "dev"
else
    # VM mode: Both DB and OLLAMA tunnels to VM
    create_ssh_tunnels "$VM_HOST" "$VM_USER" "$LOCAL_PORT"
    start_backend "vm"
fi

# Start frontend
start_frontend

# Success message
echo ""
print_success "QuestGPT is now running!"
echo ""
echo -e "${GREEN}Frontend:${NC} http://localhost:$FRONTEND_PORT"
echo -e "${GREEN}Backend API:${NC} http://localhost:$BACKEND_PORT/api"
echo ""
echo -e "${YELLOW}Press Ctrl+C to stop all services${NC}"
echo ""

# Keep script running and wait for user interrupt
wait
