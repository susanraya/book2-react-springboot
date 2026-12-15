# Developer Guide

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start status -->
_Up to date._
<!-- sdlc:auto:end status -->

<!-- sdlc:auto:start source -->
Generated from commit `7a15db9` · model `claude-sonnet-5`
<!-- sdlc:auto:end source -->

<!-- sdlc:auto:start overview -->
book2-react-springboot is a generated personal-bookshelf app split into two independently-run applications in one repo: a Vite + React 19 single-page app (frontend/) containing the approved, reviewed UI screens (currently running on seeded sample data, not yet wired to a live API), and a Spring Boot 4.1 / Java 21 service (backend/) that currently only exposes a health check, with no business logic approved yet. The backend persists to PostgreSQL 16 in deployment (docker-compose.yml) and falls back to an in-memory H2 database when no DATABASE_URL is set. The frontend's typed API client (src/api/) is meant to be generated from the backend's OpenAPI document via the gen:api script.
<!-- sdlc:auto:end overview -->

<!-- sdlc:auto:start prerequisites -->
- Node.js (for Vite 6 / React 19, per frontend/package.json)
- npm
- Java 21 (backend/pom.xml java.version)
- Maven wrapper (bundled: backend/mvnw, no separate Maven install needed)
- Docker and Docker Compose (for the PostgreSQL 16 service in docker-compose.yml)
<!-- sdlc:auto:end prerequisites -->

<!-- sdlc:auto:start setup -->
1. Clone the repository
2. Start PostgreSQL: docker compose up -d db (from the repo root)
3. cd frontend && npm install
4. cd backend; the Maven wrapper (mvnw) handles backend dependencies, no separate install step is required
5. Copy .env.example to .env and fill in required values if your setup needs them (not shown in the included files beyond VITE_API_BASE_URL / VITE_API_PROJECT_ID used by the frontend)
6. Run the backend: sh mvnw spring-boot:run (from backend/)
7. Run the frontend: npm run dev (from frontend/)
<!-- sdlc:auto:end setup -->

<!-- sdlc:auto:start run -->
| Name | Command | Description |
|---|---|---|
| frontend dev | `npm run dev` | Starts the Vite dev server for the React SPA (frontend/) |
| frontend build | `npm run build` | Bundles the app with Vite; does not typecheck |
| frontend preview | `npm run preview` | Serves the production build locally |
| frontend typecheck | `npm run typecheck` | Runs tsc --noEmit over the frontend |
| backend run | `sh mvnw spring-boot:run` | Starts the Spring Boot API (from backend/), listening on PORT (default 8000) |
| gen:api | `npm run gen:api` | Exports the backend's OpenAPI doc via its OpenApiExport test and regenerates frontend/src/api/schema.ts with openapi-typescript |
<!-- sdlc:auto:end run -->

<!-- sdlc:auto:start structure -->
| Path | Purpose |
|---|---|
| `.devcontainer` | VS Code/Codespaces devcontainer configuration |
| `.quorq` | Quorq platform metadata (handoff.json) for this generated project |
| `backend` | Spring Boot 4.1 (Java 21, Maven) API service; currently only a health check and stubs |
| `backend/.mvn` | Maven wrapper configuration |
| `backend/docker` | HealthCheck.java used by the Docker image's HEALTHCHECK |
| `backend/src` | Java application and test source (app package: Application, HealthController, Stubs, WebConfig, DatabaseUrlEnvironmentPostProcessor) |
| `frontend` | Vite + React 19 single-page app with the approved, reviewed UI |
| `frontend/e2e` | Playwright end-to-end acceptance tests |
| `frontend/src` | React application source: api client, blocks/UI components, lib utilities, entry point |
<!-- sdlc:auto:end structure -->

<!-- sdlc:auto:start conventions -->
- Backend Java code lives under a single app package; formatting and style are enforced via Spotless (Google Java Format) and Checkstyle (checkstyle.xml), run with mvnw spotless:apply / checkstyle:check
- Backend falls back to an in-memory H2 database when DATABASE_URL is not set, so it can run end-to-end without a database server
- Backend DDL is managed by Hibernate (ddl-auto=update) rather than migrations
- Frontend uses the @/* path alias (tsconfig.json) mapped to src/
- Frontend styling uses Tailwind CSS v4 via the Vite plugin
- Frontend API calls go exclusively through the generated client in src/api/ (client.ts, schema.ts), never raw fetch; regenerated from the backend's OpenAPI doc with npm run gen:api
- Frontend component/unit tests (Vitest) are colocated beside the components they cover; acceptance tests (Playwright) live separately under e2e/
- Both test runners write JUnit XML to the fixed reports/junit/ folder for the platform's test reporting
- Session auth token is stored in localStorage (api.ts) and sent as a bearer token ahead of the shared project bearer
<!-- sdlc:auto:end conventions -->

<!-- sdlc:auto:start testing -->
| Name | Command | Description |
|---|---|---|
| frontend unit tests | `npm test` | Runs Vitest component tests (frontend/, via vitest run --passWithNoTests) |
| frontend e2e install | `npm run test:e2e:install` | Installs the Chromium browser Playwright needs |
| frontend e2e tests | `npm run test:e2e` | Runs Playwright acceptance tests from e2e/; without E2E_BASE_URL it builds/serves the frontend and boots the backend locally |
| frontend lint | `npm run lint` | Runs ESLint over the frontend app |
| backend tests | `sh mvnw test` | Runs the backend's JUnit tests (Spring Boot, Maven Surefire) with JaCoCo coverage |
| backend style checks | `sh mvnw checkstyle:check spotless:check` | Verifies Checkstyle rules and Spotless formatting on the backend |
<!-- sdlc:auto:end testing -->

<!-- sdlc:auto:start troubleshooting -->
| Problem | Solution |
|---|---|
| Backend fails to connect to PostgreSQL or no DATABASE_URL is set | Start the database with docker compose up -d db, or rely on the automatic fallback to the in-memory H2 database for local runs |
| Playwright tests fail because no browser is installed | Run npm run test:e2e:install once before npm run test:e2e |
| npm run build succeeds but the app has type errors | Run npm run typecheck (tsc --noEmit) separately, since the build step does not typecheck |
| Frontend screens show only seeded sample data, not real backend responses | Expected at this stage: per frontend/README.md the screens are not yet wired to the generated backend, which itself only exposes /health |
| Backend startup fails with a schema/mapping error | hibernate.hbm2ddl.halt_on_error is enabled, so a bad entity mapping stops the app at boot; check the startup log for the offending table/column |
<!-- sdlc:auto:end troubleshooting -->
