# Screenshot provenance

`title-screen.png`, `combat.png`, and `shop.png` were captured on 2026-10-16 from QuestGPT built and running in a Linux cloud environment. Playwright and Chromium captured the actual browser at a 1440 × 960 viewport; the images were not composited or retouched.

The frontend was built with `npm ci` and `npm run build`. The Java 21 backend was built with the repository's Gradle 8.14.3 wrapper and run as its executable Spring Boot JAR under the `dev` profile, connected to an isolated local MySQL 8 database. A local static server served the production frontend and forwarded `/api` requests to the backend.

Aria is a disposable local character. Character creation, combat, victory, rewards, and the shop all use the application's real HTTP endpoints and persisted database state. A weapon purchase and session reload were also checked. API responses and game text were not mocked or inserted into the UI.

Ollama was not running. The shop therefore displays `LlmService`'s existing merchant-description fallback, rather than model-generated text. The declared Press Start 2P webfont was served from a local `@fontsource/press-start-2p` cache because the cloud environment restricts external font requests; application code and styling were unchanged.

No production database, external account, session token, or credential appears in these images. Capture new images with disposable local game data, wait for the UI and fonts to render, and check the resulting PNGs before publishing them.
