# Contributing to QuestGPT

Thank you for your interest in contributing to QuestGPT! This document provides guidelines and instructions for contributing to the project.

## Table of Contents

1. [Getting Started](#getting-started)
2. [Development Workflow](#development-workflow)
3. [Code Style](#code-style)
4. [Commit Guidelines](#commit-guidelines)
5. [Pull Request Process](#pull-request-process)
6. [Testing](#testing)
7. [Reporting Issues](#reporting-issues)

## Getting Started

### Prerequisites

Before you begin, ensure you have the following installed:
- Java 21 or higher
- Node.js 18+ and npm
- Docker and Docker Compose
- Git

### Setting Up Your Development Environment

1. **Fork the repository** on GitHub

2. **Clone your fork:**
```bash
git clone https://github.com/your-username/Project_01.git
cd Project_01
```

3. **Add upstream remote:**
```bash
git remote add upstream https://github.com/original-org/Project_01.git
```

4. **Install dependencies:**
```bash
# Backend
cd backend
./gradlew build

# Frontend
cd ../frontend
npm install
```

5. **Start the development environment:**
```bash
./scripts/startup.sh --mode local
```

## Development Workflow

### Branching Strategy

We follow a feature-branch workflow:

1. **Create a new branch** for your feature or bug fix:
```bash
git checkout -b feature/your-feature-name
# or
git checkout -b fix/bug-description
```

2. **Keep your branch up to date** with the main branch:
```bash
git fetch upstream
git rebase upstream/main
```

### Branch Naming Conventions

- **Features**: `feature/descriptive-name`
- **Bug fixes**: `fix/issue-description`
- **Documentation**: `docs/what-changed`
- **Refactoring**: `refactor/what-changed`
- **Tests**: `test/what-tested`

## Code Style

### General Guidelines

Please follow the coding standards outlined in [docs/contributing/STYLE.md](docs/contributing/STYLE.md).

### Java/Spring Boot

- Use meaningful variable and method names
- Follow Java naming conventions (camelCase for methods/variables, PascalCase for classes)
- Add JavaDoc comments for public methods and classes
- Keep methods focused and small (ideally under 20 lines)
- Use dependency injection via constructor injection

### React/JavaScript

- Use functional components with hooks
- Follow React best practices and hooks rules
- Use meaningful component and variable names
- Add PropTypes or TypeScript types
- Keep components focused (single responsibility)
- Extract reusable logic into custom hooks

### Database

- Write clear migration scripts with rollback capability
- Document schema changes in ERD.md
- Use meaningful table and column names
- Add appropriate indexes for performance

## Commit Guidelines

### Commit Message Format

Follow the conventional commits format:

```
<type>(<scope>): <subject>

<body>

<footer>
```

**Types:**
- `feat`: New feature
- `fix`: Bug fix
- `docs`: Documentation changes
- `style`: Code style changes (formatting, no logic change)
- `refactor`: Code refactoring
- `test`: Adding or updating tests
- `chore`: Maintenance tasks

**Examples:**
```
feat(combat): add dodge mechanic with build-specific success rates

fix(api): resolve session token expiration issue

docs(readme): update installation instructions

refactor(service): simplify enemy spawn logic
```

### Commit Best Practices

- Keep commits atomic (one logical change per commit)
- Write clear, descriptive commit messages
- Reference issue numbers when applicable: `fixes #123`
- Squash work-in-progress commits before submitting PR

## Pull Request Process

### Before Submitting

1. **Update your branch** with the latest main:
```bash
git fetch upstream
git rebase upstream/main
```

2. **Run tests:**
```bash
# Backend tests
cd backend
./gradlew test

# Frontend tests
cd frontend
npm test
```

3. **Run linters:**
```bash
# Frontend
cd frontend
npm run lint
```

4. **Test the application** manually:
- Start the full stack locally
- Test your changes thoroughly
- Verify no regressions in existing functionality

### Creating a Pull Request

1. **Push your branch** to your fork:
```bash
git push origin feature/your-feature-name
```

2. **Create a Pull Request** on GitHub with:
   - Clear title describing the change
   - Detailed description of what changed and why
   - Reference to related issues
   - Screenshots/videos for UI changes
   - Test results or testing instructions

3. **PR Template:**
```markdown
## Description
Brief description of changes

## Type of Change
- [ ] Bug fix
- [ ] New feature
- [ ] Breaking change
- [ ] Documentation update

## Related Issues
Closes #issue-number

## Testing
- [ ] Unit tests pass
- [ ] Manual testing completed
- [ ] No console errors

## Screenshots (if applicable)
Add screenshots here
```

### Review Process

- At least one maintainer must approve your PR
- Address review comments promptly
- Keep discussions professional and constructive
- Be open to feedback and suggestions

### After Approval

Once your PR is approved:
1. Maintainer will merge your changes
2. Delete your feature branch (GitHub can do this automatically)
3. Update your local repository:
```bash
git checkout main
git pull upstream main
```

## Testing

### Backend Tests

```bash
cd backend
./gradlew test
```

### Frontend Tests

```bash
cd frontend
npm test
```

### Integration Testing

- Test the full flow: combat, shopping, leveling
- Test with different build types (Heavy, Balanced, Light)
- Verify database persistence
- Test error handling and edge cases

### Manual Testing Checklist

- [ ] Game initialization works
- [ ] Combat actions function correctly
- [ ] Shop purchases work
- [ ] Leveling system works
- [ ] Session persistence works
- [ ] API error handling works
- [ ] UI displays correctly
- [ ] No console errors

## Reporting Issues

### Bug Reports

When reporting bugs, please include:

1. **Clear title** describing the issue
2. **Steps to reproduce:**
   - What actions led to the bug?
   - What was expected?
   - What actually happened?
3. **Environment details:**
   - OS and version
   - Browser (if frontend issue)
   - Java version (if backend issue)
   - Node version (if frontend issue)
4. **Error messages** and stack traces
5. **Screenshots** or videos if applicable

### Feature Requests

For feature requests, include:

1. **Clear description** of the feature
2. **Use case:** Why is this feature needed?
3. **Proposed implementation** (if you have ideas)
4. **Alternatives considered**

## Project Structure

```
Project_01/
|-- backend/          # Spring Boot backend
|-- frontend/         # React frontend
|-- database/         # Database scripts and migrations
|-- docs/             # Documentation
|-- scripts/          # Utility scripts
|-- resources/        # Design assets and misc resources
```

## Getting Help

- Check existing [documentation](docs/)
- Search existing issues and PRs
- Ask questions in issue discussions
- Contact maintainers if needed

## Code of Conduct

- Be respectful and inclusive
- Welcome newcomers
- Accept constructive criticism gracefully
- Focus on what's best for the project
- Show empathy towards other contributors

## Recognition

Contributors will be recognized in:
- GitHub contributors list
- Release notes for significant contributions
- Project documentation

Thank you for contributing to QuestGPT!

