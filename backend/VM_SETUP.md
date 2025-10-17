# VM Database Setup Guide

This guide explains how to set up and connect to the MySQL database hosted on a school VM.

## Table of Contents
- [Prerequisites](#prerequisites)
- [VM Setup](#vm-setup)
- [Local Development Setup](#local-development-setup)
- [Running the Backend](#running-the-backend)
- [Troubleshooting](#troubleshooting)

## Prerequisites

- SSH access to your school VM
- Docker and Docker Compose installed on the VM
- Java 21 installed locally
- Gradle installed locally (or use the included gradlew wrapper)

## VM Setup

### 1. SSH into the VM

```bash
ssh <YOUR_NETID>@<VM_HOSTNAME>
```

Replace `<YOUR_NETID>` with your network ID and `<VM_HOSTNAME>` with the hostname provided by your school (e.g., `vm12.cs.example.edu`).

### 2. Clone or Upload the Project

If using Git:
```bash
git clone <repository_url>
cd Project_01
```

Or upload the project files using `scp`:
```bash
# From your local machine:
scp -r /path/to/Project_01 <YOUR_NETID>@<VM_HOSTNAME>:~/
```

### 3. Configure Docker Compose

The `docker-compose.yml` file is already configured for VM deployment. It will:
- Start MySQL 8.0 in a Docker container
- Expose MySQL on port 3306
- Initialize the database using scripts in `database/init/`
- Create the `questgpt` database with the `signals` table

**Important**: Update the MySQL root password in `docker-compose.yml` for production use:
```yaml
environment:
  MYSQL_ROOT_PASSWORD: "your_secure_password"  # Change this!
```

### 4. Start the Database

```bash
# Start MySQL in detached mode
docker compose up -d

# Verify the container is running
docker compose ps

# Check logs if needed
docker compose logs db
```

### 5. Initialize the Database Schema

**Note**: Due to AFS permissions, the init scripts can't be auto-mounted. Initialize manually:

**Option 1: Use the provided script (easiest)**
```bash
./init-database.sh
```

**Option 2: Manual initialization**
```bash
# Wait for MySQL to fully start (about 30 seconds)
sleep 30

# Initialize the database schema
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
```

You should see output like:
```
mysql: [Warning] Using a password on the command line interface can be insecure.
```

This is normal and expected.

### 7. Verify Database Connection

Test the database connection:
```bash
# Connect to MySQL
docker exec -it questgpt-mysql mysql -u root -p

# Enter the password (default: 1234, or your custom password)
# Then run:
USE questgpt;
SHOW TABLES;
SELECT * FROM signals;
```

You should see the `signals` table with the seed data.

## Local Development Setup

To connect your local backend to the VM database, you'll use an SSH tunnel.

### 1. Create SSH Tunnel

Open a terminal and run:
```bash
ssh -L 127.0.0.1:3306:127.0.0.1:3306 <YOUR_NETID>@<VM_HOSTNAME>
```

**Keep this terminal window open** while developing. This command:
- Maps your local port 3306 to the VM's port 3306
- Routes all MySQL connections through the secure SSH tunnel
- Automatically encrypts all database traffic

### 2. Configure Environment Variables

Create a `.env` file in the `backend/` directory (this file is gitignored):

```bash
# Database Configuration for VM Profile
DB_HOST=localhost
DB_PORT=3306
DB_NAME=questgpt
DB_USER=root
DB_PASS=1234  # Use your actual password
```

### 3. Load Environment Variables

Before running the backend, export the environment variables:

**On macOS/Linux:**
```bash
export $(cat backend/.env | xargs)
```

**On Windows (PowerShell):**
```powershell
Get-Content backend\.env | ForEach-Object {
    $name, $value = $_.split('=')
    Set-Content env:\$name $value
}
```

## Running the Backend

### Option 1: Run with Gradle (recommended)

From the project root:

**For local Docker database (dev profile):**
```bash
cd backend
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

**For VM database (vm profile):**
```bash
# Make sure SSH tunnel is running and env vars are loaded
cd backend
SPRING_PROFILES_ACTIVE=vm ./gradlew bootRun
```

### Option 2: Run with Java

First, build the project:
```bash
cd backend
./gradlew build
```

Then run:
```bash
# Dev profile
SPRING_PROFILES_ACTIVE=dev java -jar build/libs/backend-0.0.1-SNAPSHOT.jar

# VM profile
SPRING_PROFILES_ACTIVE=vm java -jar build/libs/backend-0.0.1-SNAPSHOT.jar
```

### Option 3: Pass Environment Variables Directly

You can also pass environment variables directly without a `.env` file:
```bash
SPRING_PROFILES_ACTIVE=vm \
DB_HOST=localhost \
DB_PORT=3306 \
DB_NAME=questgpt \
DB_USER=root \
DB_PASS=1234 \
./gradlew bootRun
```

## Testing the Connection

Once the backend is running, test the database connection:

### 1. Create a Signal
```bash
curl -X POST http://localhost:8080/api/signal \
  -H "Content-Type: application/json" \
  -d '{"message":"Hello from VM database!"}'
```

### 2. Get All Signals
```bash
curl http://localhost:8080/api/signals
```

### 3. Get Specific Signal
```bash
curl http://localhost:8080/api/signal/1
```

### 4. Update Signal
```bash
curl -X PUT http://localhost:8080/api/signal/1 \
  -H "Content-Type: application/json" \
  -d '{"message":"Updated message"}'
```

### 5. Delete Signal
```bash
curl -X DELETE http://localhost:8080/api/signal/3
```

## Troubleshooting

### Connection Refused

**Problem**: `Connection refused` error when connecting to database.

**Solutions**:
1. Verify SSH tunnel is running: `ps aux | grep "ssh -L"`
2. Check if MySQL is running on VM: `docker compose ps`
3. Verify firewall isn't blocking connections

### Authentication Failed

**Problem**: `Access denied for user 'root'@'localhost'`

**Solutions**:
1. Verify password in `.env` matches `docker-compose.yml`
2. Check environment variables are loaded: `echo $DB_PASS`
3. Reset MySQL password if needed

### Wrong Profile Active

**Problem**: Backend connects to wrong database.

**Solutions**:
1. Verify profile is set: `echo $SPRING_PROFILES_ACTIVE`
2. Check application.yml profile configuration
3. Explicitly set profile: `SPRING_PROFILES_ACTIVE=vm ./gradlew bootRun`

### SSH Tunnel Disconnects

**Problem**: SSH tunnel keeps disconnecting.

**Solutions**:
1. Add keep-alive to SSH config (`~/.ssh/config`):
   ```
   Host <VM_HOSTNAME>
       ServerAliveInterval 60
       ServerAliveCountMax 3
   ```
2. Use autossh for automatic reconnection:
   ```bash
   autossh -M 0 -L 127.0.0.1:3306:127.0.0.1:3306 <YOUR_NETID>@<VM_HOSTNAME>
   ```

### Port Already in Use

**Problem**: `Port 3306 is already in use`

**Solutions**:
1. Stop local MySQL if running: `sudo systemctl stop mysql`
2. Use a different local port:
   ```bash
   ssh -L 127.0.0.1:3307:127.0.0.1:3306 <YOUR_NETID>@<VM_HOSTNAME>
   ```
   Then update `.env`: `DB_PORT=3307`

## Best Practices

1. **Never commit `.env` files** - They contain sensitive credentials
2. **Use strong passwords** - Change default password in production
3. **Keep SSH tunnel running** - Use tmux or screen for persistent sessions
4. **Monitor VM resources** - Check disk space and memory usage
5. **Backup database** - Regularly backup your data:
   ```bash
   docker exec questgpt-mysql mysqldump -u root -p questgpt > backup.sql
   ```

## Additional Resources

- [Spring Boot Profiles Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.profiles)
- [MySQL Docker Hub](https://hub.docker.com/_/mysql)
- [SSH Tunneling Guide](https://www.ssh.com/academy/ssh/tunneling)

