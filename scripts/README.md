# QuestGPT Utility Scripts

This directory contains utility scripts for managing the QuestGPT application.

## Available Scripts

### Startup and Shutdown

**`startup.sh`** - Main application startup script
```bash
# Auto-detect mode
./startup.sh

# Force local mode
./startup.sh --mode local

# VM mode with SSH tunnel
./startup.sh --host cs506x01.cs.wisc.edu --user username

# Custom port
./startup.sh --host vm.example.com --user username --port 3307
```

Starts the full application stack:
- Database (Docker Compose or SSH tunnel)
- Backend (Spring Boot)
- Frontend (React)

**Note:** `startup.sh` is self-contained and handles both starting and stopping services. Use Ctrl+C to stop all services gracefully.

### Database Management

**`init-database.sh`** - Initialize database schema
```bash
./init-database.sh
```

Creates all required tables and initializes the database. Run this once after starting the database for the first time.

**`check-db.sh`** - Verify database connectivity
```bash
./check-db.sh
```

Tests connection to the database and displays status.

**`clear-db.sh`** - Clear all game data
```bash
./clear-db.sh
```

**WARNING:** This deletes all data from the database. Use with caution!

**`apply-migrations.sh`** - Apply database migrations
```bash
./apply-migrations.sh
```

Applies all pending database schema migrations from the `database/migrations/` directory.

### Deployment

**`deploy.sh`** - Deployment script
```bash
./deploy.sh
```

Deploys the application to production environment.

## Usage Examples

### First Time Setup

```bash
# 1. Start the application
./startup.sh --mode local

# 2. Initialize the database (in another terminal)
./init-database.sh
```

### Regular Development

```bash
# Start everything
./startup.sh

# When done, press Ctrl+C (startup.sh handles cleanup automatically)
```

### Production Deployment

```bash
# Deploy to VM
./startup.sh --host cs506x01.cs.wisc.edu --user your-username
```

### Database Maintenance

```bash
# Check if database is accessible
./check-db.sh

# Apply new migrations
./apply-migrations.sh

# Reset database (WARNING: deletes all data)
./clear-db.sh
./init-database.sh
```

## Script Locations

Scripts are available in two locations for convenience:

1. **`scripts/`** directory (recommended) - Organized location
2. **Root directory** - Original locations (for backward compatibility)

You can run scripts from either location:
```bash
# From scripts directory
./scripts/startup.sh

# From root directory
./startup.sh
```

## Common Issues

### Port Already in Use

If you get "port already in use" errors:
```bash
# Kill processes on specific ports
lsof -ti:3000 | xargs kill -9  # Frontend
lsof -ti:8080 | xargs kill -9  # Backend
lsof -ti:3306 | xargs kill -9  # Database
```

### SSH Tunnel Issues

If SSH tunnel fails:
```bash
# Kill existing tunnels
pkill -f "ssh.*-L.*3306"

# Try manual tunnel
ssh -f -N -L 127.0.0.1:3306:127.0.0.1:3306 user@host
```

### Database Connection Refused

```bash
# Check if database is running
docker ps

# Restart database
docker compose restart db

# Or restart everything
./stop.sh
./startup.sh
```

## Environment Variables

Some scripts use environment variables. Create a `backend/.env` file:

```bash
DB_HOST=localhost
DB_PORT=3306
DB_NAME=questgpt
DB_USER=root
DB_PASS=your_password
```

## Contributing

When adding new scripts:
1. Add them to both `scripts/` and root directory
2. Make them executable: `chmod +x script-name.sh`
3. Document them in this README
4. Follow existing script patterns
5. Add error handling and helpful messages

## Help

For more information:
- See main [README.md](../README.md)
- Check [documentation](../docs/)
- Report issues on GitHub

