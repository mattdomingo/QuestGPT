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
SSH_TUNNEL_PORT=3306

# Process IDs for cleanup
SSH_PID=""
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
    echo "  $0                                    # Auto-detect mode"
    echo "  $0 --mode local                       # Force local Docker mode"
    echo "  $0 --mode vm --host vm12.cs.edu --user netid  # VM mode with SSH tunnel"
    echo ""
    echo "Local mode: Uses Docker Compose for database"
    echo "VM mode: Creates SSH tunnel to VM database"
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
    
    if [ ! -z "$SSH_PID" ]; then
        print_status "Stopping SSH tunnel (PID: $SSH_PID)"
        kill $SSH_PID 2>/dev/null || true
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
    
    # Kill any existing SSH tunnels
    print_status "Stopping existing SSH tunnels..."
    pkill -f "ssh.*-L.*3306" 2>/dev/null || true
    pkill -f "ssh.*-L.*3307" 2>/dev/null || true
    pkill -f "ssh.*-L.*3308" 2>/dev/null || true
    
    # Kill any processes on our main ports
    print_status "Killing processes on ports $BACKEND_PORT, $FRONTEND_PORT, and common DB ports..."
    lsof -ti:$BACKEND_PORT | xargs kill 2>/dev/null || true
    lsof -ti:$FRONTEND_PORT | xargs kill 2>/dev/null || true
    lsof -ti:3306 | xargs kill 2>/dev/null || true
    lsof -ti:3307 | xargs kill 2>/dev/null || true
    lsof -ti:3308 | xargs kill 2>/dev/null || true
    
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
    if [ -f "init-database.sh" ]; then
        print_status "Initializing database schema..."
        ./init-database.sh
    fi
    
    print_success "Local database is ready"
}

# Function to create SSH tunnel
create_ssh_tunnel() {
    local host=$1
    local user=$2
    local local_port=$3
    
    print_status "Creating SSH tunnel to $user@$host..."
    
    # Check if SSH tunnel already exists
    if check_port $local_port; then
        print_warning "Port $local_port is already in use. Attempting to kill existing process..."
        lsof -ti:$local_port | xargs kill 2>/dev/null || true
        sleep 2
    fi
    
    # Create SSH tunnel in background
    ssh -f -N -L 127.0.0.1:$local_port:127.0.0.1:3306 $user@$host
    SSH_PID=$!
    
    # Wait a moment for tunnel to establish
    sleep 3
    
    # Verify tunnel is working
    if check_port $local_port; then
        print_success "SSH tunnel established (PID: $SSH_PID)"
    else
        print_error "Failed to establish SSH tunnel"
        exit 1
    fi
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

# Validate VM mode requirements
if [ "$MODE" = "vm" ]; then
    if [ -z "$VM_HOST" ] || [ -z "$VM_USER" ]; then
        print_error "VM mode requires --host and --user parameters"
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

# Start database based on mode
if [ "$MODE" = "local" ]; then
    start_local_database
else
    create_ssh_tunnel "$VM_HOST" "$VM_USER" "$LOCAL_PORT"
fi

# Start backend
start_backend "$MODE"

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
