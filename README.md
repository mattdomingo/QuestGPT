# QuestGPT

**An AI-Powered Text-Based RPG Survival Game**

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](./LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.6-green.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19.2.0-blue.svg)](https://reactjs.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue.svg)](https://www.mysql.com/)

## Project Overview

QuestGPT is an infinite survival game where players battle increasingly difficult enemies, visit AI-generated shops with unique NPCs, and progress through levels in an endless adventure. The game combines strategic combat mechanics with dynamic storytelling powered by large language models, creating a unique experience for each playthrough.

The game only ends when the player is defeated - how long can you survive?

## Screenshots

The title screen opens into a command-driven adventure with character stats, a persistent story log, and tips for each phase.

![QuestGPT title screen with its pixel-art logo and Play button](docs/images/title-screen.png)

Combat combines directional attacks with health and stamina management.

![QuestGPT combat showing Aria's health, stamina, and a battle with a level-one monster](docs/images/combat.png)

After a victory, visit a merchant to spend earned coins on equipment and supplies.

![QuestGPT shop showing a merchant, weapon and armor upgrades, and healing items](docs/images/shop.png)

Captured from the built React frontend and Spring Boot backend running with MySQL in a cloud development environment. The character and game progress are disposable local data. Ollama was unavailable, so the merchant description uses the application's built-in fallback. See [capture details](docs/images/README.md).

## Key Features

- **Three Build Types**: Choose between Heavy (high defense), Balanced (versatile), or Light (high dodge chance) playstyles
- **Strategic Combat System**: Manage stamina, health, and action choices (Attack, Dodge, Rest, Run)
- **AI-Generated NPCs**: Every shop visit features a unique merchant with personality and backstory
- **Progressive Difficulty**: Enemy stats scale with your level - enemies get stronger as you advance
- **Level-Based Progression**: Defeat 3 enemies to level up and increase your stats
- **Dynamic Item System**: Weapons, armor, gems, and healing items scale with your level
- **Persistent Sessions**: Your game progress is saved and can be resumed later

## Technology Stack

### Frontend Architecture

```mermaid
flowchart LR
    A[React 19.2.0] --> B[GameScreen Component]
    A --> C[Sidebar Components]
    A --> D[Story Panel]
    B --> E[Game State Management]
    E --> F[API Service Layer]
    F --> G[Backend REST API]
```

**Frontend Stack:**
- **React 19.2.0**: Modern UI framework with hooks
- **JavaScript ES6+**: Core programming language
- **CSS3**: Custom styling with animations
- **React Icons 5.5.0**: UI iconography
- **React Router DOM 6.28.0**: Navigation management
- **Fetch API**: HTTP client for backend communication

### Backend Architecture

```mermaid
flowchart TB
    A[Spring Boot 3.5.6] --> B[GameController]
    A --> C[SignalController]
    B --> D[GameService]
    B --> E[LLM Integration]
    D --> F[JPA Repositories]
    F --> G[MySQL Database]
    E --> H[AI-Generated Content]
```

**Backend Stack:**
- **Java 21**: Modern Java with latest features
- **Spring Boot 3.5.6**: Enterprise application framework
- **Spring Data JPA**: Database abstraction layer
- **Hibernate ORM**: Object-relational mapping
- **MySQL Connector/J**: JDBC driver
- **Gradle 8.14.3**: Build automation tool

### Database Schema

```mermaid
erDiagram
    GameSession ||--o{ BattleEvent : "has"
    GameSession ||--o{ ShopEvent : "visits"
    GameSession ||--o{ Enemy : "spawns"
    BattleEvent }o--|| Enemy : "fought"
    ShopEvent ||--o{ ShopPurchasedSlot : "tracks"

    GameSession {
        int id PK
        string session_token UK
        boolean is_active
        string player_name
        enum build_type
        int current_hp
        int max_hp
        int damage
        int speed
        int current_stamina
        int max_stamina
        int coins
        int weapon_level
        int armor_level
        int gem_level
        enum current_phase
        int level
        int enemies_defeated
        datetime created_at
        datetime last_active_at
        datetime expires_at
    }

    Enemy {
        long id PK
        int session_id FK
        string name
        int hp
        int damage
        int coins
    }

    BattleEvent {
        long id PK
        int session_id FK
        long enemy_id FK
        int damage_dealt
        int damage_taken
        boolean victory
        int coins_earned
        datetime battle_time
    }

    ShopEvent {
        long id PK
        int session_id FK
        string npc_name
        string npc_description
        string shop_type
        int coins_spent
        datetime visit_time
    }

    ShopPurchasedSlot {
        long shop_event_id FK
        int slot_index
    }
```

### System Architecture

```mermaid
flowchart RL
    subgraph Frontend
        A[React Application<br/>Port 3000]
    end
    
    subgraph Backend
        B[Spring Boot API<br/>Port 8080]
    end
    
    subgraph Database
        C[(MySQL 8.0<br/>Port 3306)]
    end

    A <-->|REST API<br/>JSON| B
    B <-->|JDBC<br/>JPA/Hibernate| C
```

## Project Structure

```
Project_01/
|-- frontend/                 # React frontend application
    |-- src/
        |-- GameScreen.js    # Main game component
        |-- components/
            |-- sidebar/     # Player stats and inventory
            |-- story/       # Story and message display
        |-- services/
            |-- api.js       # Backend API integration
    |-- public/              # Static assets
    |-- package.json
|
|-- backend/                  # Spring Boot backend
    |-- src/main/java/com/questgpt/backend/
        |-- controller/      # REST API controllers
        |-- service/         # Business logic
        |-- repository/      # Database access
        |-- entity/          # JPA entities
        |-- dto/             # Data transfer objects
        |-- util/            # Utility classes
    |-- src/main/resources/
        |-- application.yml  # Configuration
    |-- build.gradle         # Build configuration
|
|-- database/
    |-- init/                # Database initialization scripts
    |-- migrations/          # Schema migration files
|
|-- docker-compose.yml       # Docker configuration for MySQL
```


## Game Mechanics

### Combat Actions

**ATTACK**
- Costs: 10 stamina
- Effect: Always hits the enemy for your full damage stat
- Use when: You have sufficient stamina and want to deal consistent damage

**DODGE**
- Costs: 10 stamina
- Success rates: Heavy (30%), Balanced (50%), Light (70%)
- On success: Avoid all damage AND heal 15 HP (currently flat, will scale with level)
- On failure: Take 50% damage from enemy attack
- Use when: You have stamina and need to avoid/reduce damage

**REST**
- Costs: 0 stamina
- Effect: Gain 30 stamina (currently flat, will scale with level)
- Risk: Enemy gets a free attack if they have enough stamina
- Use when: Your stamina is low and you need to recover

**RUN**
- Attempt to escape from combat
- Success/failure depends on game logic

### Enemy AI Behavior

Enemies have their own stamina management:
- Base stamina: 70 + (12 per level)
- Attack cost: 8 stamina
- Rest gain: 20 stamina
- Low stamina threshold: 20

**Enemy Decision Making:**
1. If stamina >= 8: Attack the player
2. If stamina < 8: Cannot attack, forced to rest
3. If stamina < 20 but >= 8: 50% chance to rest preemptively

### Progression System

**Leveling Up:**
- Defeat 3 enemies to advance one level
- Each level increases: Max HP, Max Stamina, Damage, and Speed
- Enemies also scale with your level, becoming progressively harder

**Ranks by Level:**
- Level 1-3: Novice
- Level 4-6: Apprentice
- Level 7-10: Knight
- Level 11-15: Champion
- Level 16+: Legend

### Shop System

Visit shops to purchase upgrades:
- **Weapons**: Increase your damage output
- **Armor**: Increase your maximum HP
- **Gems**: Increase your speed stat
- **Healing Items**: Restore HP immediately

All items scale with your current level, ensuring balanced progression throughout the game.

## Installation & Setup

### Prerequisites

- **Java 21** or higher
- **Node.js 18+** and npm
- **Docker** and Docker Compose (for database)
- **MySQL 8.0** (via Docker)
- **Gradle 8.14.3** (included via wrapper)

### Quick Start - Local Development

**Option 1: Using the startup script (recommended)**

```bash
# Clone the repository
git clone <repository-url>
cd Project_01

# Make scripts executable
chmod +x scripts/*.sh

# Start everything with one command
./scripts/startup.sh --mode local
```

**Option 2: Manual setup**

1. **Start the MySQL database**
```bash
docker compose up -d
```

2. **Verify database is running**
```bash
docker ps
# Should show a MySQL container running on port 53336
```

3. **Initialize the database (first time only)**
```bash
./scripts/init-database.sh
```

4. **Start the backend**
```bash
cd backend
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

5. **Start the frontend** (in a new terminal)
```bash
cd frontend
npm install  # First time only
npm start
```

6. **Access the application**
- Open your browser to `http://localhost:3000`
- Backend API runs on `http://localhost:8080`

### VM Deployment Mode

For production deployment with a remote database:

```bash
# Create SSH tunnel to VM
ssh -f -N -L 127.0.0.1:3306:127.0.0.1:3306 <username>@cs506x01.cs.wisc.edu

# Create backend/.env file with credentials
cat > backend/.env << EOF
DB_HOST=localhost
DB_PORT=3306
DB_NAME=questgpt
DB_USER=root
DB_PASS=<your-password>
EOF

# Start with VM profile
export $(grep -v '^#' backend/.env | grep -v '^$' | xargs)
cd backend
SPRING_PROFILES_ACTIVE=vm ./gradlew bootRun
```

Or use the automated script:
```bash
./scripts/startup.sh --host cs506x01.cs.wisc.edu --user <username>
```

## Build Commands

### Backend

**Compile only:**
```bash
cd backend
./gradlew compileJava
```

**Full build:**
```bash
cd backend
./gradlew build
```

**Clean and rebuild:**
```bash
cd backend
./gradlew clean build
```

**Run the application:**
```bash
cd backend
./gradlew bootRun
```

**Run tests:**
```bash
cd backend
./gradlew test
```

**Regenerate IDE configuration (after adding dependencies):**
```bash
cd backend
./gradlew eclipse
```

### Frontend

**Install dependencies:**
```bash
cd frontend
npm install
```

**Start development server:**
```bash
npm start
```

**Build for production:**
```bash
npm run build
```

**Run tests:**
```bash
npm test
```

**Lint code:**
```bash
npm run lint
```

## Database Management

### Docker Commands

**Start database:**
```bash
docker compose up -d
```

**Check database status:**
```bash
docker ps
```

**Access MySQL CLI:**
```bash
docker compose exec db mysql -u root -p1234
```

**View logs:**
```bash
docker compose logs -f db
```

**Stop database:**
```bash
docker compose down
```

**Reset database completely:**
```bash
docker compose down -v  # Removes volumes (all data)
docker compose up -d
./scripts/init-database.sh
```

### Database Utilities

**Initialize database schema:**
```bash
./scripts/init-database.sh
```

**Check database connectivity:**
```bash
./scripts/check-db.sh
```

**Clear all game data:**
```bash
./scripts/clear-db.sh
```

**Apply migrations:**
```bash
./scripts/apply-migrations.sh
```

For detailed script documentation, see [scripts/README.md](scripts/README.md)

## Game Flow Diagram

```mermaid
stateDiagram-v2
    [*] --> WELCOME
    WELCOME --> SHOP : Player types "shop"
    WELCOME --> FIGHT : Player types "fight"
    
    SHOP --> STORY : Player types "done"
    
    STORY --> SHOP : Player types "shop"
    STORY --> FIGHT : Player types "fight"
    
    FIGHT --> REWARD : Player defeats enemy
    FIGHT --> GAME_OVER : Player HP reaches 0
    
    REWARD --> SHOP : Player types "shop"
    REWARD --> FIGHT : Player types "fight"
    REWARD --> STORY : Player explores
    
    GAME_OVER --> [*]
```

## API Endpoints

### Game Management

**POST** `/api/game/start-natural`
- Start a new game session with natural language input
- Handles name and build type selection

**POST** `/api/game/{sessionToken}/action`
- Submit player actions (attack, dodge, rest, run, shop, buy, etc.)
- Returns updated game state

**GET** `/api/game/{sessionToken}`
- Retrieve current game session state

**DELETE** `/api/game/{sessionToken}`
- Delete a game session and all associated data

### Signal Testing (Development)

**POST** `/api/signal`
- Create a test signal

**GET** `/api/signals`
- Get all signals

**GET** `/api/signal/{id}`
- Get specific signal

**PUT** `/api/signal/{id}`
- Update a signal

**DELETE** `/api/signal/{id}`
- Delete a signal

## Configuration

### Spring Profiles

**dev** (Local Development)
- Database: `localhost:53336` (Docker)
- Username: `root`
- Password: `1234`

**vm** (Production)
- Database: `localhost:3306` (SSH tunnel to VM)
- Credentials: Loaded from environment variables

### Environment Variables

Create a `backend/.env` file:
```properties
DB_HOST=localhost
DB_PORT=3306
DB_NAME=questgpt
DB_USER=root
DB_PASS=your_password_here
```

Note: The `.env` file is gitignored and should never be committed.

## Development Guidelines

### IDE Setup

The project is configured for VS Code and other modern IDEs:

- Eclipse plugin generates `.classpath` and `.project` files
- Both Gradle and Eclipse output to `backend/build/`
- If adding new dependencies, run `./gradlew eclipse` to regenerate configuration

### Code Style

See [STYLE.md](resources/documentation/STYLE.md) for coding standards and conventions.

### Testing

**Backend:**
```bash
cd backend
./gradlew test
```

**Frontend:**
```bash
cd frontend
npm test
```

## Troubleshooting

### Port Already in Use

```bash
# Kill process on port 8080 (backend)
lsof -ti:8080 | xargs kill -9

# Kill process on port 3000 (frontend)
lsof -ti:3000 | xargs kill -9

# Kill process on port 3306 (database/tunnel)
lsof -ti:3306 | xargs kill -9
```

### Database Connection Issues

```bash
# Verify database is running
docker ps

# Check database logs
docker compose logs -f db

# Test connectivity
nc -zv localhost 53336  # Local mode
nc -zv localhost 3306   # VM mode
```

### SSH Tunnel Issues

```bash
# Check if tunnel is running
lsof -i :3306
ps aux | grep "ssh -L"

# Kill existing tunnel
pkill -f "ssh.*-L.*3306"

# Create new tunnel
ssh -f -N -L 127.0.0.1:3306:127.0.0.1:3306 <username>@cs506x01.cs.wisc.edu
```

### Backend Won't Start

```bash
# Clean and rebuild
cd backend
./gradlew clean build
./gradlew bootRun

# Check logs
tail -f backend.log
```

### Frontend Build Errors

```bash
# Clear cache and reinstall
cd frontend
rm -rf node_modules package-lock.json
npm install
npm start
```

## Future Enhancements

**Planned Features:**
- Scaling for dodge heal and rest stamina gain based on player level
- Additional enemy types with unique abilities
- More shop item varieties
- Achievement system
- Leaderboards
- Multiplayer battles
- Quest system with side objectives

## Documentation

All documentation is organized in the [`docs/`](docs/) directory:

### Quick Links

- **[Documentation Index](docs/README.md)** - Complete documentation guide
- **[Contributing Guide](CONTRIBUTING.md)** - How to contribute to the project
- **[System Architecture](docs/architecture/SYSTEM_ARCHITECTURE.md)** - Detailed system architecture
- **[Database Schema](docs/architecture/ERD.md)** - Entity relationship diagram
- **[API Documentation](docs/api/ACTION_FLOW.md)** - Game action flow and endpoints
- **[Code Style Guide](docs/contributing/STYLE.md)** - Coding standards and conventions
- **[VM Setup Guide](docs/setup/VM_SETUP.md)** - VM deployment instructions
- **[Scripts Documentation](scripts/README.md)** - Utility scripts guide

## Contributing

We welcome contributions! Please see our [Contributing Guide](CONTRIBUTING.md) for details on:

- Setting up your development environment
- Code style and standards
- Submitting pull requests
- Reporting issues

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contributors

Team 01 - CS506 Fall 2025

## Acknowledgments

- Built with Spring Boot and React
- Powered by AI for dynamic content generation
- Developed as part of CS506 coursework at UW-Madison

---

**Ready to begin your adventure?**

Start the game and choose your build wisely - the enemies get stronger with every level!
