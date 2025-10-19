# QuestGPT System Architecture and Connectivity

This document provides a comprehensive overview of the QuestGPT application architecture, explaining how the frontend, backend, and database communicate with each other, including SSH tunneling for VM deployment.

## Table of Contents

1. [System Overview](#system-overview)
2. [Architecture Diagram](#architecture-diagram)
3. [Component Details](#component-details)
4. [Data Flow](#data-flow)
5. [Network Configuration](#network-configuration)
6. [SSH Tunneling](#ssh-tunneling)
7. [Deployment Modes](#deployment-modes)
8. [API Endpoints](#api-endpoints)
9. [Technology Stack](#technology-stack)

---

## System Overview

QuestGPT is a full-stack web application following a three-tier architecture:

- **Frontend (React)**: User interface running on `http://localhost:3000`
- **Backend (Spring Boot)**: REST API server running on `http://localhost:8080`
- **Database (MySQL 8.0)**: Data persistence layer running on port `3306`

The application supports two deployment modes:
1. **Local Development Mode**: All components run locally using Docker Compose
2. **VM Mode**: Database runs on a remote VM, accessed via SSH tunnel

---

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                          USER BROWSER                            │
│                    http://localhost:3000                         │
└───────────────────────────┬─────────────────────────────────────┘
                            │
                            │ HTTP Requests
                            │ (Fetch API)
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│                    REACT FRONTEND                                │
│                  (Port 3000)                                     │
├─────────────────────────────────────────────────────────────────┤
│  Components:                                                     │
│  - CrudTest.js (UI Component)                                   │
│  - Makes HTTP calls to backend API                              │
│  - API_BASE = http://localhost:8080/api                         │
└───────────────────────────┬─────────────────────────────────────┘
                            │
                            │ REST API Calls
                            │ (JSON over HTTP)
                            │ CORS Enabled
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│              SPRING BOOT BACKEND                                 │
│                  (Port 8080)                                     │
├─────────────────────────────────────────────────────────────────┤
│  PRESENTATION LAYER                                              │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ SignalController (@RestController)                        │  │
│  │ - Handles HTTP requests at /api/*                         │  │
│  │ - POST   /api/signal        (Create)                      │  │
│  │ - GET    /api/signals       (Read All)                    │  │
│  │ - GET    /api/signal/{id}   (Read One)                    │  │
│  │ - PUT    /api/signal/{id}   (Update)                      │  │
│  │ - DELETE /api/signal/{id}   (Delete)                      │  │
│  └────────────────┬─────────────────────────────────────────┘  │
│                   │                                              │
│  SERVICE LAYER    │                                              │
│  ┌────────────────▼─────────────────────────────────────────┐  │
│  │ SignalService (@Service)                                  │  │
│  │ - Business logic layer                                    │  │
│  │ - createSignal(message)                                   │  │
│  │ - getAllSignals()                                         │  │
│  │ - getSignalById(id)                                       │  │
│  │ - updateSignal(id, message)                               │  │
│  │ - deleteSignal(id)                                        │  │
│  └────────────────┬─────────────────────────────────────────┘  │
│                   │                                              │
│  DATA ACCESS      │                                              │
│  ┌────────────────▼─────────────────────────────────────────┐  │
│  │ SignalRepository (JpaRepository)                          │  │
│  │ - Database access interface                               │  │
│  │ - Auto-implements CRUD methods                            │  │
│  │ - save(), findById(), findAll(), deleteById()             │  │
│  └────────────────┬─────────────────────────────────────────┘  │
│                   │                                              │
│  CONFIGURATION    │                                              │
│  ┌────────────────┼─────────────────────────────────────────┐  │
│  │ WebConfig - CORS Configuration                            │  │
│  │   Allows: http://localhost:3000                           │  │
│  │   Methods: GET, POST, PUT, DELETE, OPTIONS                │  │
│  │                                                            │  │
│  │ application.yml - Database Connection                     │  │
│  │   Profile: dev  → localhost:53336 (Docker)                │  │
│  │   Profile: vm   → localhost:3306 (SSH Tunnel)             │  │
│  └───────────────────────────────────────────────────────────┘  │
└───────────────────────────┬─────────────────────────────────────┘
                            │
                            │ JDBC Connection
                            │ jdbc:mysql://localhost:3306/questgpt
                            │ Spring Data JPA / Hibernate
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│                    MySQL DATABASE                                │
│                    (Port 3306)                                   │
├─────────────────────────────────────────────────────────────────┤
│  Database: questgpt                                              │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Table: signals                                            │  │
│  │ ┌───────────────┬──────────────┬─────────────────────┐   │  │
│  │ │ id (PK)       │ INT          │ AUTO_INCREMENT       │   │  │
│  │ │ message       │ VARCHAR(255) │ NOT NULL             │   │  │
│  │ │ created_at    │ TIMESTAMP    │ DEFAULT CURRENT_TIME │   │  │
│  │ └───────────────┴──────────────┴─────────────────────┘   │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                  │
│  Deployment:                                                     │
│  - Local Mode: Docker container (mysql/mysql-server:8.0)        │
│  - VM Mode: Docker on remote VM (cs506x01.cs.wisc.edu)          │
└─────────────────────────────────────────────────────────────────┘
```

---

## Component Details

### Frontend (React Application)

**Location**: `frontend/src/`  
**Port**: `3000`  
**Technology**: React 18, JavaScript, CSS

#### Key Files:

**`CrudTest.js`** - Main UI component for testing database operations
```javascript
const API_BASE = "http://localhost:8080/api";

// Example: Creating a signal
const handleCreate = async () => {
  const res = await fetch(`${API_BASE}/signal`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ message }),
  });
  const data = await res.json();
};
```

**Responsibilities**:
- Provides user interface for CRUD operations
- Makes HTTP requests to backend API using Fetch API
- Displays responses and handles loading states
- Communicates with backend on `http://localhost:8080`

---

### Backend (Spring Boot Application)

**Location**: `backend/src/main/java/com/questgpt/backend/`  
**Port**: `8080`  
**Technology**: Java 21, Spring Boot 3.x, Spring Data JPA, Hibernate

The backend follows a layered architecture pattern:

#### 1. Presentation Layer - Controllers

**`SignalController.java`** - REST API endpoint handler

```java
@RestController
@RequestMapping("/api")
public class SignalController {
    // POST /api/signal - Create new signal
    @PostMapping("/signal")
    public ResponseEntity<SignalResponse> createSignal(@RequestBody SignalRequest request)
    
    // GET /api/signals - Get all signals
    @GetMapping("/signals")
    public ResponseEntity<List<Signal>> getAllSignals()
    
    // GET /api/signal/{id} - Get specific signal
    @GetMapping("/signal/{id}")
    public ResponseEntity<Object> getSignalById(@PathVariable Integer id)
    
    // PUT /api/signal/{id} - Update signal
    @PutMapping("/signal/{id}")
    public ResponseEntity<SignalResponse> updateSignal(@PathVariable Integer id, @RequestBody SignalRequest request)
    
    // DELETE /api/signal/{id} - Delete signal
    @DeleteMapping("/signal/{id}")
    public ResponseEntity<SignalResponse> deleteSignal(@PathVariable Integer id)
}
```

**Responsibilities**:
- Receives HTTP requests from frontend
- Validates request data
- Delegates business logic to service layer
- Returns appropriate HTTP status codes and responses
- Handles exceptions and errors

#### 2. Service Layer

**`SignalService.java`** - Business logic handler

```java
@Service
public class SignalService {
    public Signal createSignal(String message)
    public List<Signal> getAllSignals()
    public Optional<Signal> getSignalById(Integer id)
    public Optional<Signal> updateSignal(Integer id, String message)
    public boolean deleteSignal(Integer id)
}
```

**Responsibilities**:
- Implements business logic
- Provides abstraction between controller and data access
- Handles transactions
- Performs validation and error handling

#### 3. Data Access Layer

**`SignalRepository.java`** - Database access interface

```java
@Repository
public interface SignalRepository extends JpaRepository<Signal, Integer> {
    // Inherits all CRUD methods from JpaRepository:
    // - save(Signal entity)
    // - findById(Integer id)
    // - findAll()
    // - deleteById(Integer id)
    // - count()
    // - existsById(Integer id)
}
```

**Responsibilities**:
- Provides database access methods
- Automatically generates SQL queries
- Handles database transactions
- Maps between Java objects and database rows

#### 4. Entity Layer

**`Signal.java`** - JPA Entity representing database table

```java
@Entity
@Table(name = "signals")
public class Signal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(nullable = false, length = 255)
    private String message;
    
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
```

**Responsibilities**:
- Maps to `signals` table in MySQL
- Defines column mappings and constraints
- Auto-generates timestamps
- Provides getters/setters for data access

#### 5. DTO (Data Transfer Objects)

**`SignalRequest.java`** - Incoming request data structure
```java
public class SignalRequest {
    private String message;
}
```

**`SignalResponse.java`** - Outgoing response data structure
```java
public class SignalResponse {
    private String message;
    private String status;
}
```

**Responsibilities**:
- Encapsulate data sent to/from frontend
- Separate API contract from internal entity structure
- Enable automatic JSON serialization/deserialization

#### 6. Configuration

**`WebConfig.java`** - CORS Configuration

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

**Why CORS is Needed**:
- Frontend runs on port 3000, backend on port 8080
- Browsers block cross-origin requests by default (security)
- CORS configuration explicitly allows frontend to access backend API
- Without this, frontend would get CORS errors

**`application.yml`** - Application Configuration

```yaml
# Base Configuration
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true

server:
  port: 8080

---
# Development Profile (Local Docker)
spring:
  config:
    activate:
      on-profile: dev
  datasource:
    url: jdbc:mysql://localhost:53336/questgpt
    username: root
    password: "1234"

---
# VM Profile (Remote Database via SSH Tunnel)
spring:
  config:
    activate:
      on-profile: vm
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:questgpt}
    username: ${DB_USER:root}
    password: ${DB_PASS}
```

---

### Database (MySQL 8.0)

**Port**: `3306` (or `53336` for local Docker)  
**Technology**: MySQL 8.0

#### Schema

**Database**: `questgpt`

**Table**: `signals`
```sql
CREATE TABLE signals (
  id INT AUTO_INCREMENT PRIMARY KEY,
  message VARCHAR(255) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**Deployment**:
- **Local Mode**: Docker container using `docker-compose.yml`
- **VM Mode**: Docker container on remote VM

---

## Data Flow

### Example: Creating a Signal (POST Request)

```
┌──────────┐                    ┌──────────┐                    ┌──────────┐
│          │  1. User enters    │          │                    │          │
│  User    │     message and    │ React    │                    │          │
│ Browser  │     clicks CREATE  │ Frontend │                    │          │
│          │                    │          │                    │          │
└────┬─────┘                    └────┬─────┘                    └──────────┘
     │                               │
     └──────────────────────────────►│
                                     │
                                     │  2. Fetch API POST request
                                     │     http://localhost:8080/api/signal
                                     │     { "message": "Hello World" }
                                     │
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                         Spring Boot Backend                              │
│                                                                          │
│  3. SignalController.createSignal()                                     │
│     - @PostMapping("/api/signal")                                       │
│     - Validates request body                                            │
│     - Converts JSON to SignalRequest object                             │
│     │                                                                    │
│     ├──► 4. signalService.createSignal(message)                        │
│     │       - Business logic validation                                 │
│     │       - Creates Signal entity                                     │
│     │       │                                                            │
│     │       ├──► 5. signalRepository.save(signal)                      │
│     │       │       - JPA/Hibernate generates SQL:                      │
│     │       │         INSERT INTO signals (message) VALUES (?)          │
│     │       │       - Sends SQL to MySQL database                       │
│     │       │       │                                                    │
│     │       │       │   ┌────────────────────────────────┐             │
│     │       │       └──►│  MySQL Database                │             │
│     │       │           │  - Inserts new row             │             │
│     │       │           │  - Auto-generates ID           │             │
│     │       │           │  - Sets created_at timestamp   │             │
│     │       │           │  - Returns saved record        │             │
│     │       │       ┌───│                                │             │
│     │       │       │   └────────────────────────────────┘             │
│     │       │◄──────┘                                                   │
│     │       │   6. Returns Signal object with ID                        │
│     │◄──────┘                                                            │
│     │   7. Returns Signal to controller                                 │
│     │                                                                    │
│     └──► 8. SignalController creates SignalResponse                    │
│            - Wraps result in response DTO                               │
│            - Sets HTTP status 201 (CREATED)                             │
│            - Converts to JSON                                           │
│                                                                          │
└────────────────────┬────────────────────────────────────────────────────┘
                     │
                     │  9. HTTP Response
                     │     Status: 201 Created
                     │     Body: {
                     │       "message": "Signal created successfully with ID: 5",
                     │       "status": "success"
                     │     }
                     ▼
              ┌─────────────┐
              │   React     │
              │  Frontend   │   10. Updates UI with response
              │             │       - Shows success message
              │             │       - Displays new signal ID
              └─────────────┘
```

### Complete CRUD Flow Summary

| Operation | HTTP Method | URL | Flow |
|-----------|-------------|-----|------|
| **CREATE** | POST | `/api/signal` | Frontend → Controller → Service → Repository → Database → Returns ID |
| **READ ALL** | GET | `/api/signals` | Frontend → Controller → Service → Repository → Database → Returns List |
| **READ ONE** | GET | `/api/signal/{id}` | Frontend → Controller → Service → Repository → Database → Returns Signal or 404 |
| **UPDATE** | PUT | `/api/signal/{id}` | Frontend → Controller → Service → Repository → Database → Updates & Returns |
| **DELETE** | DELETE | `/api/signal/{id}` | Frontend → Controller → Service → Repository → Database → Deletes & Returns 200 |

---

## Network Configuration

### Port Mapping

| Component | Port | Description |
|-----------|------|-------------|
| Frontend (React) | 3000 | Development server running via `npm start` |
| Backend (Spring Boot) | 8080 | REST API server |
| Database (MySQL) - Local | 53336 | Docker mapped port (avoids conflicts) |
| Database (MySQL) - VM | 3306 | SSH tunnel forwarded port |

### Connection URLs

**Frontend → Backend**:
```
http://localhost:8080/api
```

**Backend → Database (Local Mode)**:
```
jdbc:mysql://localhost:53336/questgpt
```

**Backend → Database (VM Mode)**:
```
jdbc:mysql://localhost:3306/questgpt
```
(This connects through SSH tunnel to remote VM)

---

## SSH Tunneling

SSH tunneling is used in VM mode to securely connect to the remote database.

### What is SSH Tunneling?

SSH tunneling creates an encrypted connection that forwards network traffic from your local machine to a remote server. This allows your local application to access remote services as if they were running locally.

### SSH Tunnel Architecture

```
┌─────────────────────┐         ┌──────────────────────────┐
│  Your Local Machine │         │    Remote VM             │
│                     │         │  (cs506x01.cs.wisc.edu)  │
│  ┌───────────────┐  │         │                          │
│  │ Spring Boot   │  │         │  ┌────────────────────┐  │
│  │ Backend       │  │         │  │  MySQL Database    │  │
│  │               │  │         │  │  Port 3306         │  │
│  └───────┬───────┘  │         │  └─────────▲──────────┘  │
│          │          │         │            │             │
│          │ JDBC     │         │            │             │
│          ▼          │         │            │             │
│  localhost:3306 ───┼────────►│───────────►│             │
│          ▲          │  SSH    │   MySQL    │             │
│          │          │ Tunnel  │ Connection │             │
│  ┌───────┴───────┐  │ (Port   │            │             │
│  │  SSH Tunnel   │  │  22)    │            │             │
│  │  Client       │◄─┼─────────┼────────────┘             │
│  └───────────────┘  │ Encrypted                          │
│                     │ Connection                         │
└─────────────────────┘         └──────────────────────────┘
```

### How SSH Tunnel Works

1. **SSH Connection Established**:
   ```bash
   ssh -f -N -L 127.0.0.1:3306:127.0.0.1:3306 domingo@cs506x01.cs.wisc.edu
   ```

2. **Port Forwarding Created**:
   - Local port `3306` is mapped to VM's port `3306`
   - All traffic to `localhost:3306` is forwarded through the tunnel

3. **Application Connects**:
   - Spring Boot connects to `localhost:3306`
   - SSH client forwards traffic to VM
   - MySQL on VM receives the connection
   - Response travels back through the tunnel

### SSH Command Breakdown

```bash
ssh -f -N -L 127.0.0.1:3306:127.0.0.1:3306 domingo@cs506x01.cs.wisc.edu
│   │  │  │  └─────────────────────────────┘ └──────────────────────────┘
│   │  │  │             │                              │
│   │  │  │      Port Forwarding              SSH Connection Details
│   │  │  │      Specification
│   │  │  │
│   │  │  └─ 127.0.0.1:3306:127.0.0.1:3306
│   │  │     └─Local────┘ └─Remote────┘
│   │  │     Bind local   Forward to
│   │  │     port 3306    VM's port 3306
│   │  │
│   │  └─ -L: Local port forwarding
│   │
│   └─ -N: Don't execute remote commands (tunnel only)
│
└─ -f: Run in background
```

### SSH Tunnel Flags Explained

| Flag | Purpose |
|------|---------|
| `-f` | Runs SSH in background after authentication |
| `-N` | Don't execute remote commands, just tunnel |
| `-L` | Creates local port forward |
| `127.0.0.1:3306` | Local address and port to bind |
| `127.0.0.1:3306` | Remote address and port on VM |

### Security Benefits

1. **Encryption**: All database traffic is encrypted through SSH
2. **Authentication**: Requires SSH credentials (password + 2FA)
3. **No Direct Exposure**: Database doesn't need to be publicly accessible
4. **Firewall Friendly**: Only SSH port (22) needs to be open

### Troubleshooting SSH Tunnels

**Check if tunnel is active**:
```bash
lsof -i :3306
ps aux | grep "ssh -L"
```

**Kill existing tunnel**:
```bash
pkill -f "ssh.*-L.*3306"
```

**Test connection**:
```bash
nc -zv localhost 3306
```

**Common Issues**:
- **Connection refused**: VM may be down or SSH blocked
- **Port already in use**: Kill existing tunnel or use different port
- **Too many authentication failures**: Wait 5-15 minutes before retrying

---

## Deployment Modes

The application supports two deployment configurations using Spring profiles.

### Local Development Mode (`dev` profile)

**Use Case**: Local development and testing

```
┌─────────────┐      ┌─────────────┐      ┌──────────────────┐
│   React     │─────►│ Spring Boot │─────►│  MySQL (Docker)  │
│  Port 3000  │      │  Port 8080  │      │  Port 53336      │
└─────────────┘      └─────────────┘      └──────────────────┘
     Local               Local                   Local
```

**Setup**:
1. Start Docker Compose:
   ```bash
   docker compose up -d
   ```

2. Start backend with `dev` profile:
   ```bash
   cd backend
   SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
   ```

3. Start frontend:
   ```bash
   cd frontend
   npm start
   ```

**Or use startup script**:
```bash
./startup.sh --mode local
```

**Configuration**:
- Database URL: `jdbc:mysql://localhost:53336/questgpt`
- Username: `root`
- Password: `1234`
- Port 53336 avoids conflicts with local MySQL installations

---

### VM Mode (`vm` profile)

**Use Case**: Production deployment with remote database

```
┌─────────────┐      ┌─────────────┐      ┌────────────┐      ┌──────────────────┐
│   React     │─────►│ Spring Boot │─────►│SSH Tunnel  │─────►│ MySQL (VM Docker)│
│  Port 3000  │      │  Port 8080  │      │Port 3306   │      │ Port 3306        │
└─────────────┘      └─────────────┘      └────────────┘      └──────────────────┘
     Local               Local                Local              cs506x01.cs.wisc.edu
```

**Setup**:

1. Create `.env` file in `backend/` directory:
   ```bash
   DB_HOST=localhost
   DB_PORT=3306
   DB_NAME=questgpt
   DB_USER=root
   DB_PASS=1234
   ```

2. Create SSH tunnel:
   ```bash
   ssh -f -N -L 127.0.0.1:3306:127.0.0.1:3306 domingo@cs506x01.cs.wisc.edu
   ```

3. Start backend with `vm` profile:
   ```bash
   export $(grep -v '^#' backend/.env | grep -v '^$' | xargs)
   cd backend
   SPRING_PROFILES_ACTIVE=vm ./gradlew bootRun
   ```

4. Start frontend:
   ```bash
   cd frontend
   npm start
   ```

**Or use startup script**:
```bash
./startup.sh --host cs506x01.cs.wisc.edu --user domingo
```

**Configuration**:
- Database URL: `jdbc:mysql://localhost:3306/questgpt` (via SSH tunnel)
- Credentials loaded from environment variables
- SSH tunnel required for connection

---

## API Endpoints

### Base URL
```
http://localhost:8080/api
```

### Endpoints

#### 1. Create Signal
**POST** `/api/signal`

**Request**:
```json
{
  "message": "Hello World"
}
```

**Response** (201 Created):
```json
{
  "message": "Signal created successfully with ID: 5",
  "status": "success"
}
```

**Error Response** (400 Bad Request):
```json
{
  "message": "Message cannot be empty",
  "status": "error"
}
```

---

#### 2. Get All Signals
**GET** `/api/signals`

**Response** (200 OK):
```json
[
  {
    "id": 1,
    "message": "first seed",
    "createdAt": "2024-10-19T10:30:00"
  },
  {
    "id": 2,
    "message": "second seed",
    "createdAt": "2024-10-19T10:31:00"
  }
]
```

---

#### 3. Get Signal by ID
**GET** `/api/signal/{id}`

**Response** (200 OK):
```json
{
  "id": 1,
  "message": "first seed",
  "createdAt": "2024-10-19T10:30:00"
}
```

**Error Response** (404 Not Found):
```json
{
  "message": "Signal not found with ID: 999",
  "status": "error"
}
```

---

#### 4. Update Signal
**PUT** `/api/signal/{id}`

**Request**:
```json
{
  "message": "Updated message"
}
```

**Response** (200 OK):
```json
{
  "message": "Signal updated successfully",
  "status": "success"
}
```

**Error Response** (404 Not Found):
```json
{
  "message": "Signal not found with ID: 999",
  "status": "error"
}
```

---

#### 5. Delete Signal
**DELETE** `/api/signal/{id}`

**Response** (200 OK):
```json
{
  "message": "Signal deleted successfully",
  "status": "success"
}
```

**Error Response** (404 Not Found):
```json
{
  "message": "Signal not found with ID: 999",
  "status": "error"
}
```

---

### HTTP Status Codes

| Code | Meaning | Usage |
|------|---------|-------|
| 200 | OK | Successful GET, PUT, DELETE |
| 201 | Created | Successful POST (resource created) |
| 400 | Bad Request | Invalid request data |
| 404 | Not Found | Resource doesn't exist |
| 500 | Internal Server Error | Server error occurred |

---

## Technology Stack

### Frontend
- **React 18**: UI library for building user interfaces
- **JavaScript ES6+**: Programming language
- **CSS3**: Styling
- **Fetch API**: HTTP client for API requests
- **npm**: Package manager

### Backend
- **Java 21**: Programming language
- **Spring Boot 3.x**: Application framework
- **Spring Web MVC**: REST API framework
- **Spring Data JPA**: Data access abstraction
- **Hibernate**: ORM (Object-Relational Mapping)
- **MySQL Connector/J**: JDBC driver
- **Gradle 8.14.3**: Build tool
- **Jackson**: JSON serialization/deserialization

### Database
- **MySQL 8.0**: Relational database
- **Docker**: Containerization
- **Docker Compose**: Multi-container orchestration

### DevOps & Tools
- **Docker Compose**: Database deployment
- **SSH**: Secure tunneling for VM mode
- **Bash Scripts**: Automation (`startup.sh`, `init-database.sh`)
- **Git**: Version control

---

## Request/Response Flow Patterns

### Successful Request Pattern

```
Frontend                Controller              Service                Repository            Database
   │                        │                      │                        │                    │
   │─────HTTP Request──────►│                      │                        │                    │
   │                        │                      │                        │                    │
   │                        │───Call Service──────►│                        │                    │
   │                        │                      │                        │                    │
   │                        │                      │───Call Repository─────►│                    │
   │                        │                      │                        │                    │
   │                        │                      │                        │─────SQL Query─────►│
   │                        │                      │                        │                    │
   │                        │                      │                        │◄────Result Set────│
   │                        │                      │                        │                    │
   │                        │                      │◄───Return Entity──────│                    │
   │                        │                      │                        │                    │
   │                        │◄──Return Result─────│                        │                    │
   │                        │                      │                        │                    │
   │◄────HTTP Response─────│                      │                        │                    │
   │     (200/201 + JSON)   │                      │                        │                    │
```

### Error Handling Pattern

```
Frontend                Controller              Service                Repository            Database
   │                        │                      │                        │                    │
   │─────HTTP Request──────►│                      │                        │                    │
   │                        │                      │                        │                    │
   │                        │───Call Service──────►│                        │                    │
   │                        │                      │                        │                    │
   │                        │                      │───Call Repository─────►│                    │
   │                        │                      │                        │                    │
   │                        │                      │                        │─────SQL Query─────►│
   │                        │                      │                        │                    │
   │                        │                      │                        │◄─────Error────────│
   │                        │                      │                        │                    │
   │                        │                      │◄───Exception──────────│                    │
   │                        │                      │                        │                    │
   │                        │◄──Catch Exception───│                        │                    │
   │                        │                      │                        │                    │
   │                        │─Create Error Response                         │                    │
   │                        │                      │                        │                    │
   │◄────HTTP Response─────│                      │                        │                    │
   │     (404/500 + Error)  │                      │                        │                    │
```

---

## Security Considerations

### CORS (Cross-Origin Resource Sharing)
- Frontend (port 3000) and backend (port 8080) are different origins
- CORS headers allow frontend to make requests to backend
- Configuration in `WebConfig.java` explicitly allows:
  - Origin: `http://localhost:3000`
  - Methods: GET, POST, PUT, DELETE, OPTIONS
  - Credentials: true

### SSH Tunnel Security
- All database traffic encrypted via SSH
- Requires authentication (password + 2FA)
- Database not directly exposed to internet
- Only SSH port needs to be accessible

### Environment Variables
- Sensitive credentials stored in `.env` file
- `.env` file is gitignored (never committed)
- Environment variables loaded at runtime
- Different configs for dev/production

### Input Validation
- Controller validates request data
- Empty messages rejected with 400 Bad Request
- Service layer performs business logic validation
- JPA validates data constraints (NOT NULL, length, etc.)

---

## Performance Considerations

### Connection Pooling
- Spring Boot uses HikariCP connection pool by default
- Maintains pool of database connections
- Reuses connections instead of creating new ones
- Improves performance for concurrent requests

### JPA/Hibernate Optimization
- `show-sql: true` for development (logging SQL queries)
- `ddl-auto: update` automatically updates schema
- Lazy loading for relationships (if added)
- Query optimization via Spring Data JPA

### Caching Opportunities
- Can add `@Cacheable` to frequently accessed data
- Redis integration for distributed caching
- HTTP response caching for read-heavy endpoints

---

## Monitoring and Debugging

### Backend Logs
```bash
tail -f backend.log
```

### Database Connection Test
```bash
# Check if database is accessible
nc -zv localhost 3306

# Connect to MySQL
docker exec -it questgpt-mysql mysql -u root -p

# View database
USE questgpt;
SELECT * FROM signals;
```

### SSH Tunnel Verification
```bash
# Check if tunnel is running
lsof -i :3306
ps aux | grep "ssh -L"

# Test tunnel connectivity
nc -zv localhost 3306
```

### API Testing with cURL
```bash
# Create signal
curl -X POST http://localhost:8080/api/signal \
  -H "Content-Type: application/json" \
  -d '{"message":"Test message"}'

# Get all signals
curl http://localhost:8080/api/signals

# Get specific signal
curl http://localhost:8080/api/signal/1

# Update signal
curl -X PUT http://localhost:8080/api/signal/1 \
  -H "Content-Type: application/json" \
  -d '{"message":"Updated message"}'

# Delete signal
curl -X DELETE http://localhost:8080/api/signal/1
```

---

## Startup Script (`startup.sh`)

The `startup.sh` script automates the entire startup process:

### Features
- Automatically detects deployment mode (local vs VM)
- Cleans up previous runs (ports, SSH tunnels, processes)
- Starts database (Docker Compose or SSH tunnel)
- Starts backend with correct Spring profile
- Starts frontend
- Waits for services to be ready
- Handles graceful shutdown on Ctrl+C

### Usage
```bash
# Auto-detect mode
./startup.sh

# Force local mode
./startup.sh --mode local

# VM mode with SSH tunnel
./startup.sh --host cs506x01.cs.wisc.edu --user domingo

# VM mode with custom port
./startup.sh --host cs506x01.cs.wisc.edu --user domingo --port 3307
```

### What It Does
1. Cleans up from previous runs
2. Detects or accepts deployment mode
3. Starts database (Docker or SSH tunnel)
4. Waits for database to be ready
5. Starts Spring Boot backend
6. Waits for backend API to be ready
7. Starts React frontend
8. Waits for frontend to be ready
9. Displays success message with URLs
10. Runs until Ctrl+C is pressed
11. Cleans up all processes on exit

---

## Summary

This document has covered:

✅ **System Architecture**: Three-tier architecture (React, Spring Boot, MySQL)  
✅ **Component Details**: Detailed explanation of each layer and component  
✅ **Data Flow**: How requests flow through the system  
✅ **Network Configuration**: Ports, URLs, and connection details  
✅ **SSH Tunneling**: How secure tunneling works for VM deployment  
✅ **Deployment Modes**: Local development and VM production modes  
✅ **API Endpoints**: Complete REST API documentation  
✅ **Technology Stack**: All technologies and their purposes  
✅ **Security**: CORS, SSH, environment variables, validation  
✅ **Monitoring**: Logging, debugging, and testing approaches  

For more information, see:
- [README.md](README.md) - Project overview and setup
- [VM_SETUP.md](backend/VM_SETUP.md) - Detailed VM deployment guide
- [STYLE.md](STYLE.md) - Coding standards and conventions

