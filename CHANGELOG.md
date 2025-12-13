# Changelog

All notable changes to QuestGPT will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Repository reorganization for GitHub readiness
- Comprehensive documentation structure in `docs/` directory
- Contributing guidelines (CONTRIBUTING.md)
- MIT License
- GitHub templates (PR template, issue templates)
- Scripts organization in `scripts/` directory
- Enhanced .gitignore with better coverage
- .gitattributes for proper line ending handling
- Root package.json with convenience scripts
- Documentation index and navigation guides
- Repository structure documentation

### Changed
- Reorganized all documentation into centralized `docs/` directory
- Moved all utility scripts to `scripts/` directory (backward compatible)
- Updated README with badges, better structure, and new references
- Enhanced backend sample.env with better documentation

### Fixed
- Improved .gitignore to exclude build artifacts
- Fixed file organization for better project structure

## [1.0.0] - 2025-12-12

### Added
- Initial release of QuestGPT
- Turn-based combat system with Attack, Dodge, Rest, and Run actions
- Three build types: Heavy, Balanced, and Light
- AI-powered NPC generation for shop merchants
- Progressive difficulty scaling with player level
- Level-based progression system (3 enemies per level)
- Dynamic item shop with weapons, armor, gems, and healing items
- Session-based game persistence
- Full-stack application with React frontend and Spring Boot backend
- MySQL database with comprehensive schema
- Docker Compose support for local development
- VM deployment with SSH tunnel support
- Automated startup and management scripts
- Comprehensive test suite

### Game Mechanics
- Stamina-based combat system
- Build-specific dodge success rates (Heavy 30%, Balanced 50%, Light 70%)
- Enemy AI with stamina management
- Coin rewards and shop economy
- Rank progression (Novice → Apprentice → Knight → Champion → Legend)
- Victory banner animations
- Session persistence with auto-save

### Technical Features
- Spring Boot 3.5.6 backend
- React 19.2.0 frontend
- MySQL 8.0 database
- RESTful API architecture
- JPA/Hibernate ORM
- Docker containerization
- Automated deployment scripts
- Comprehensive logging and error handling

## Version History

### Version Numbering

QuestGPT uses Semantic Versioning (MAJOR.MINOR.PATCH):

- **MAJOR**: Incompatible API changes or major gameplay overhauls
- **MINOR**: New features added in a backward-compatible manner
- **PATCH**: Backward-compatible bug fixes

### Upgrade Notes

#### From Pre-1.0 to 1.0
- No upgrade required for new installations
- Existing databases compatible with migration scripts

## Future Roadmap

### Planned Features
- [ ] Scaling for dodge heal based on player level
- [ ] Scaling for rest stamina gain based on player level
- [ ] Additional enemy types with unique abilities
- [ ] More shop item varieties
- [ ] Achievement system
- [ ] Player statistics and leaderboards
- [ ] Quest system with side objectives
- [ ] Sound effects and music controls
- [ ] Mobile responsive design improvements
- [ ] Multiplayer battle mode

### Under Consideration
- [ ] Story branching based on player choices
- [ ] Character customization
- [ ] Equipment sets with bonuses
- [ ] Skill tree system
- [ ] PvP arena mode
- [ ] Guild system
- [ ] Trading between players

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for details on how to contribute to this project.

## Links

- **Repository**: https://github.com/your-org/questgpt
- **Issues**: https://github.com/your-org/questgpt/issues
- **Documentation**: [docs/README.md](docs/README.md)
- **License**: [MIT](LICENSE)

