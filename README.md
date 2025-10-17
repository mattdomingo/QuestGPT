**QuestGPT**

### Project Abstract

Infinite survival game consisting of players, enemies, npcs and shop to progress levels. Game only ends when player is defeated by enemy.

This is an example paragraph written in markdown. You can use *italics*, **bold**, and other formatting options. You can also <u>use inline html</u> to format your text. The example sections included in this document are not necessarily all the sections you will want, and it is possible that you won't use all the one's provided. It is your responsibility to create a document that adequately conveys all the information about your project specifications and requirements.

Please view this file's source to see `<!--comments-->` with guidance on how you might use the different sections of this document. 

### Customer

<!--A brief description of the customer for this software, both in general (the population who might eventually use such a system) and specifically for this document (the customer(s) who informed this document). Every project will have a customer from the CS506 instructional staff. Requirements should not be derived simply from discussion among team members. Ideally your customer should not only talk to you about requirements but also be excited later in the semester to use the system.-->

### Specification

Java 21

**Build Tool:** Gradle 8.14.3
- Build commands: `./gradlew build`, `./gradlew bootRun`
- Dependencies managed in `backend/build.gradle`

**IDE Configuration:**
- Eclipse plugin enabled for VS Code compatibility
- Generates `.classpath` and `.project` files to help VS Code's Java extension recognize Spring Boot dependencies
- Both Gradle and Eclipse output to `backend/build/` directory
- Note: If adding new dependencies to `build.gradle`, run `./gradlew eclipse` to regenerate IDE configuration files

**Compile Only:**
- cd backend
- ./gradlew compileJava

**Full build:**
- cd backend
- ./gradlew build

**Clean and rebuild**
- cd backend
- ./gradlew clean build

**RUN**
- cd backend
- ./gradlew bootRun

### Database Setup

The application uses MySQL 8.0 as the database. We support two deployment configurations using Spring profiles:

#### Development Profile (Local Docker)
For local development with Docker:

1. Start the MySQL container:
   ```bash
   docker compose up -d
   ```

2. Run the backend with the `dev` profile:
   ```bash
   cd backend
   SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
   ```

The `dev` profile connects to `localhost:53336` (Docker port mapping).

#### VM Profile (Production)
For connecting to the database hosted on a school VM:

1. Set up the database on the VM (see [VM Setup Guide](backend/VM_SETUP.md))

2. Create an SSH tunnel to the VM:
   ```bash
   ssh -L 127.0.0.1:3306:127.0.0.1:3306 <YOUR_NETID>@<VM_HOSTNAME>
   ```

3. Configure environment variables (create `backend/.env`):
   ```bash
   DB_HOST=localhost
   DB_PORT=3306
   DB_NAME=questgpt
   DB_USER=root
   DB_PASS=your_password
   ```

4. Load environment variables and run with `vm` profile:
   ```bash
   export $(cat backend/.env | xargs)
   cd backend
   SPRING_PROFILES_ACTIVE=vm ./gradlew bootRun
   ```

**For detailed VM setup instructions, see [backend/VM_SETUP.md](backend/VM_SETUP.md)**

#### API Endpoints

The backend provides the following REST API endpoints for signal management:

- `POST /api/signal` - Create a new signal
- `GET /api/signals` - Retrieve all signals
- `GET /api/signal/{id}` - Retrieve specific signal by ID
- `PUT /api/signal/{id}` - Update an existing signal
- `DELETE /api/signal/{id}` - Delete a signal

Example usage:
```bash
# Create a signal
curl -X POST http://localhost:8080/api/signal \
  -H "Content-Type: application/json" \
  -d '{"message":"Hello World"}'

# Get all signals
curl http://localhost:8080/api/signals
```

<!--A detailed specification of the system. UML, or other diagrams, such as finite automata, or other appropriate specification formalisms, are encouraged over natural language.-->

<!--Include sections, for example, illustrating the database architecture (with, for example, an ERD).-->

<!--Included below are some sample diagrams, including some example tech stack diagrams.-->

#### Technology Stack

Here are some sample technology stacks that you can use for inspiration:

```mermaid
flowchart RL
subgraph Front End
	A(Typescript: React)
end
	
subgraph Back End
	B(Java - Springboot)
end
	
subgraph Database
	C[(MySQL)]
end

A <-->|"REST API"| B
B <-->|Springboot| C
```

#### Database

```mermaid
---
title: Database for QuestGPT
---
erDiagram
    Player ||--o{ Item : "owns"
    NPC ||--o{ Item : "drops"
    Item ||--|| ItemStats : "has"

    Player {
        int player_id PK
        string name
        int hp
        int coins
        int stage
    }

    NPC {
        int npc_id PK
    }

    Item {
        int item_id PK
        int player_id FK
        int npc_id FK
        string name
    }

    ItemStats {
        int istats_id PK
        int item_id FK
        int damage
        int defense        
        int cost
    }

    Enemy {
        int enemy_id PK
        string name
        int coins
        int damage
        int hp
    }
```



#### Class Diagram

```mermaid
---
title: Class Diagram for QuestGPT (Fixed)
---
classDiagram
    class Player {
        - int player_id
        - string name
        - int hp
        - int coins
        - int stage
        + getItems()
    }

    class NPC {
        - int npc_id
    }

    class Item {
        - int item_id
        - int player_id
        - int npc_id
        - string name
        + getStats()
    }

    class ItemStats {
        - int istats_id
        - int item_id
        - int damage
        - int defense
        - int cost
    }

    class Enemy {
        - int enemy_id
        - string name
        - int coins
        - int damage
        - int hp
    }

    %% Relationships
    Player "1" --> "many" Item : owns
    NPC "1" --> "many" Item : drops
    Item "1" --> "1" ItemStats : has
```

#### Flowchart

```mermaid
---
title: Sample Program Flowchart
---
graph TD;
    Start([Start]) --> Input_Data[/Input Data/];
    Input_Data --> Process_Data[Process Data];
    Process_Data --> Validate_Data{Validate Data};
    Validate_Data -->|Valid| Process_Valid_Data[Process Valid Data];
    Validate_Data -->|Invalid| Error_Message[/Error Message/];
    Process_Valid_Data --> Analyze_Data[Analyze Data];
    Analyze_Data --> Generate_Output[Generate Output];
    Generate_Output --> Display_Output[/Display Output/];
    Display_Output --> End([End]);
    Error_Message --> End;
```

#### Behavior

```mermaid
---
title: Sample State Diagram For Coffee Application
---
stateDiagram
    [*] --> Start Game
    Start --> Guide : Explain game
    Guide --> TutorialEnemy : Fight enemy
    TutorialEnemy --> Shop : Explore shop
    Shop --> ProgressStory : Progress Story
    ProgressStory --> Enemy : Fight enemy
    Enemy --> End Game : Game over

```

#### Sequence Diagram

```mermaid
sequenceDiagram

participant ReactFrontend
participant JavaBackend
participant MySQLDatabase

ReactFrontend ->> JavaBackend: HTTP Request (e.g., GET /api/data)
activate JavaBackend

JavaBackend ->> MySQLDatabase: Query (e.g., SELECT * FROM data_table)
activate MySQLDatabase

MySQLDatabase -->> JavaBackend: Result Set
deactivate MySQLDatabase

JavaBackend -->> ReactFrontend: JSON Response
deactivate JavaBackend
```

### Standards & Conventions

<!--This is a link to a seperate coding conventions document / style guide-->
[Style Guide & Conventions](STYLE.md)

