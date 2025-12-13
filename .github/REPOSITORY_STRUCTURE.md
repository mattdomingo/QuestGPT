# QuestGPT Repository Structure

This document provides an overview of the repository organization and where to find things.

## Root Directory

```
Project_01/
|-- .github/              # GitHub-specific files
|-- backend/              # Spring Boot backend application
|-- frontend/             # React frontend application
|-- database/             # Database scripts and migrations
|-- docs/                 # All project documentation
|-- scripts/              # Utility scripts
|-- resources/            # Design assets and misc resources
|-- .gitignore           # Git ignore rules
|-- .gitattributes       # Git attributes for line endings
|-- CONTRIBUTING.md      # How to contribute guide
|-- LICENSE              # MIT License
|-- README.md            # Main project documentation
|-- docker-compose.yml   # Docker configuration
|-- package.json         # Root package.json for convenience scripts
```

## Directory Details

### .github/
GitHub-specific configuration and templates:
- `PULL_REQUEST_TEMPLATE.md` - PR template
- `ISSUE_TEMPLATE/` - Issue templates for bugs, features, questions
- `REPOSITORY_STRUCTURE.md` - This file

### backend/
Spring Boot backend application:
- `src/` - Java source code
- `build.gradle` - Gradle build configuration
- `sample.env` - Environment variable template
- `documentation/` - Backend-specific documentation

### frontend/
React frontend application:
- `src/` - React components and code
- `public/` - Static assets
- `package.json` - Frontend dependencies and scripts
- `build/` - Production build output (gitignored)

### database/
Database-related files:
- `init/` - Initial schema setup scripts
- `migrations/` - Schema migration scripts
- `ERD.md` - Entity relationship diagram (also in docs/)

### docs/
Centralized documentation:
- `setup/` - Setup and deployment guides
- `architecture/` - System architecture documentation
- `api/` - API documentation
- `contributing/` - Contribution guidelines
- `design/` - UI/UX design documentation
- `README.md` - Documentation index

### scripts/
Utility scripts for common tasks:
- `startup.sh` - Start the entire application stack
- `stop.sh` - Stop all services
- `init-database.sh` - Initialize database schema
- `check-db.sh` - Check database connectivity
- `clear-db.sh` - Clear all game data
- `apply-migrations.sh` - Apply database migrations
- `deploy.sh` - Deployment script
- `README.md` - Scripts documentation

### resources/
Project resources and assets:
- `documentation/` - Original documentation (now copied to docs/)
- `Figma/` - UI design mockups (now in docs/design/)
- `logos/` - Project logos and branding

## File Locations

### Configuration Files

| File | Location | Purpose |
|------|----------|---------|
| `.gitignore` | Root | Files to exclude from Git |
| `.gitattributes` | Root | Git line ending configuration |
| `docker-compose.yml` | Root | Docker configuration |
| `package.json` | Root, Frontend | NPM configuration |
| `build.gradle` | Backend | Gradle build configuration |
| `application.yml` | Backend/src/main/resources | Spring Boot configuration |

### Documentation

| Document | Location | Description |
|----------|----------|-------------|
| Main README | Root | Project overview and getting started |
| Contributing Guide | Root | How to contribute |
| License | Root | MIT License terms |
| Documentation Index | docs/ | All documentation organized |
| System Architecture | docs/architecture/ | Technical architecture |
| Database Schema | docs/architecture/ | ERD and schema |
| API Documentation | docs/api/ | API endpoints and flows |
| Code Style Guide | docs/contributing/ | Coding standards |
| Setup Guides | docs/setup/ | Installation and deployment |
| Design Documentation | docs/design/ | UI/UX designs and mockups |
| Scripts Guide | scripts/ | Utility scripts documentation |

### Templates

| Template | Location | Purpose |
|----------|----------|---------|
| Pull Request | .github/ | PR template |
| Bug Report | .github/ISSUE_TEMPLATE/ | Bug report template |
| Feature Request | .github/ISSUE_TEMPLATE/ | Feature request template |
| Question | .github/ISSUE_TEMPLATE/ | Question template |

## Quick Navigation

### I want to...

**...get started with the project**
- Start here: [README.md](../README.md)
- Then: [docs/setup/IMPLEMENTATION_GUIDE.md](../docs/setup/IMPLEMENTATION_GUIDE.md)

**...understand the architecture**
- System overview: [docs/architecture/SYSTEM_ARCHITECTURE.md](../docs/architecture/SYSTEM_ARCHITECTURE.md)
- Database schema: [docs/architecture/ERD.md](../docs/architecture/ERD.md)

**...contribute code**
- Read: [CONTRIBUTING.md](../CONTRIBUTING.md)
- Follow: [docs/contributing/STYLE.md](../docs/contributing/STYLE.md)

**...run scripts**
- See: [scripts/README.md](../scripts/README.md)
- Location: `scripts/` directory or root

**...deploy to VM**
- Guide: [docs/setup/VM_SETUP.md](../docs/setup/VM_SETUP.md)

**...understand the API**
- Documentation: [docs/api/ACTION_FLOW.md](../docs/api/ACTION_FLOW.md)

**...view design mockups**
- Designs: [docs/design/](../docs/design/)

**...report a bug**
- Use: [Bug Report Template](.github/ISSUE_TEMPLATE/bug_report.md)

**...request a feature**
- Use: [Feature Request Template](.github/ISSUE_TEMPLATE/feature_request.md)

## Scripts Available from Root

For convenience, scripts can be run from either location:

```bash
# From scripts directory
./scripts/startup.sh

# From root directory (for backward compatibility)
./startup.sh
```

Both work identically. The scripts are organized in `scripts/` but also available from root.

## Environment Files

Environment files contain sensitive information and are **never** committed:

- `backend/.env` - Backend environment variables (gitignored)
- `backend/sample.env` - Template for creating .env file (committed)

To set up:
```bash
cp backend/sample.env backend/.env
# Edit backend/.env with your values
```

## Build Artifacts

The following directories contain build artifacts and are gitignored:

- `backend/build/` - Gradle build output
- `backend/bin/` - Compiled classes
- `frontend/build/` - React production build
- `frontend/node_modules/` - NPM dependencies
- `*.log` - Log files

## Best Practices

1. **Documentation**: Keep docs in sync with code changes
2. **Scripts**: Use scripts from `scripts/` directory when adding new ones
3. **Environment**: Never commit `.env` files
4. **Dependencies**: Update package.json and build.gradle as needed
5. **Migrations**: Create migration scripts for schema changes
6. **Issues**: Use issue templates when reporting problems
7. **Pull Requests**: Use the PR template when contributing

## Maintenance

When adding new content:

1. **New Documentation**: Add to `docs/` in appropriate subdirectory
2. **New Scripts**: Add to `scripts/` and document in `scripts/README.md`
3. **New Features**: Update relevant documentation
4. **New Dependencies**: Document in appropriate README
5. **Breaking Changes**: Update CHANGELOG and migration guide

## Questions?

- Check [docs/README.md](../docs/README.md) for documentation index
- Ask questions using the [Question Template](.github/ISSUE_TEMPLATE/question.md)
- See [CONTRIBUTING.md](../CONTRIBUTING.md) for contribution guidelines

