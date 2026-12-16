# Developer Guide

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start status -->
_Up to date._
<!-- sdlc:auto:end status -->

<!-- sdlc:auto:start source -->
Generated from commit `73d2fd4` · model `claude-sonnet-5`
<!-- sdlc:auto:end source -->

<!-- sdlc:auto:start overview -->
This repository holds two generated applications for a personal bookshelf product: a Vite + React 19 single-page frontend (`frontend/`) built from an approved UI design, and a Spring Boot 4.1 / Java 21 backend (`backend/`) exposing a REST API backed by JPA entities (User, Shelve, Book, Session) over PostgreSQL (with an H2 fallback when no database URL is configured). The backend implements email/password signup and sign-in with server-side session tokens validated by a servlet filter, and CRUD endpoints for shelves and books enforcing per-user ownership and a configurable per-shelf book limit (MAX_BOOKS_PER_SHELF). The frontend talks to the API through a generated openapi-fetch client (from the backend's OpenAPI document) and a session guard that attaches the stored bearer token to every call.
<!-- sdlc:auto:end overview -->

<!-- sdlc:auto:start prerequisites -->
- Java 21 JDK (backend build/run; Maven itself is provided via the bundled mvnw wrapper)
- Node.js and npm (frontend build/run)
- Docker and Docker Compose (to run the PostgreSQL 16 database via docker-compose.yml)
<!-- sdlc:auto:end prerequisites -->

<!-- sdlc:auto:start setup -->
1. Clone the repository and copy .env.example to .env, filling in values as needed (e.g. MAX_BOOKS_PER_SHELF, database connection settings).
2. Start the database: run `docker compose up -d db` from the repo root (Postgres 16, exposed on localhost:5432).
3. Start the backend: `cd backend && sh mvnw spring-boot:run` (listens on PORT, default 8000; falls back to an in-memory H2 database if no database URL is set).
4. Start the frontend: `cd frontend && npm install && npm run dev` (serves the SPA via Vite; set VITE_API_BASE_URL if the backend isn't on the default http://localhost:8000).
<!-- sdlc:auto:end setup -->

<!-- sdlc:auto:start run -->
| Name | Command | Description |
|---|---|---|
| frontend dev | `cd frontend && npm run dev` | Starts the Vite dev server for the React SPA. |
| frontend build | `cd frontend && npm run build` | Bundles the frontend for production (does not typecheck). |
| frontend preview | `cd frontend && npm run preview` | Serves the production build locally. |
| backend run | `cd backend && sh mvnw spring-boot:run` | Runs the Spring Boot API locally. |
| db up | `docker compose up -d db` | Starts the PostgreSQL 16 container used by the backend. |
| generate API client | `cd frontend && npm run gen:api` | Regenerates frontend/src/api/openapi.json and schema.ts from the backend's OpenAPI export. |
<!-- sdlc:auto:end run -->

<!-- sdlc:auto:start structure -->
| Path | Purpose |
|---|---|
| `.devcontainer` | Dev container configuration for a consistent local/CI dev environment. |
| `.quorq` | Platform metadata for the Quorq AI SDLC generation process (handoff/project-start records). |
| `backend` | Spring Boot 4.1 / Java 21 API service (Maven project). |
| `backend/src/main/java/app` | Application entry point, health check, API/auth controllers, services, DTOs, security filter. |
| `backend/src/main/java/app/model` | JPA entities (User, Shelve, Book, Session) and their Spring Data repositories. |
| `backend/src/test/java/app` | Unit and integration (*IT) tests, including per-user-story acceptance tests. |
| `backend/docker` | HealthCheck.java used by the container's Docker HEALTHCHECK. |
| `frontend` | Vite + React 19 single-page application (approved UI design). |
| `frontend/src/screens` | One module per approved screen (SignIn, SignUp, Shelves, ShelfDetail). |
| `frontend/src/blocks` | Reusable UI building blocks (forms, tables, lists, page composition) the screens are built from. |
| `frontend/src/api` | Generated OpenAPI client (client.ts, schema.ts, openapi.json) and the session-guard that attaches the auth token. |
| `frontend/src/lib` | Cross-cutting helpers: API base URL/session token storage, brand tokens, icons, navigation, UI primitives. |
| `frontend/e2e` | Playwright end-to-end specs and support fixtures. |
| `docker-compose.yml` | Local PostgreSQL 16 service definition for backend development. |
<!-- sdlc:auto:end structure -->

<!-- sdlc:auto:start conventions -->
- Backend handlers are grouped by domain: AuthController/AuthService for signup, ApiController/ShelfService for session, shelves and books; DTOs (request/response records/classes) live alongside their controller in the same package.
- JPA entities are plain annotated classes with getters/setters; repositories are thin JpaRepository interfaces with derived query methods (e.g. findByUserOrderByCreatedAtDesc, existsByUserAndName).
- Per-user data isolation is enforced at the repository layer via findByIdAndUser-style lookups, returning 404 for another user's resources rather than 403.
- Session auth is a bearer token: the backend issues it on signin/signup and validates it per-request in SessionAuthenticationFilter; the frontend stores it in localStorage (src/lib/api.ts) and attaches it to every generated-client call via a session guard (src/api/session-guard.ts).
- Server configuration (HOST, PORT, MAX_BOOKS_PER_SHELF) is read from environment variables with defaults in application.properties; there is no per-user override for the shelf book limit.
- Frontend API types/client are generated, not hand-written: run `npm run gen:api` after backend API changes to refresh openapi.json and schema.ts.
- Backend code is formatted/checked with Spotless (google-java-format) and Checkstyle; frontend with ESLint and Prettier.
<!-- sdlc:auto:end conventions -->

<!-- sdlc:auto:start testing -->
| Name | Command | Description |
|---|---|---|
| frontend unit tests | `cd frontend && npm test` | Runs Vitest component tests colocated with the components they cover. |
| frontend lint | `cd frontend && npm run lint` | Runs ESLint over the frontend; this is the gate the platform runs during development. |
| frontend e2e | `cd frontend && npm run test:e2e:install && npm run test:e2e` | Installs the Chromium browser then runs Playwright acceptance specs from e2e/, building/serving the app (and starting the backend) automatically unless E2E_BASE_URL is set. |
| backend tests | `cd backend && sh mvnw test` | Runs JUnit unit tests and *IT integration tests (including per-user-story acceptance tests). |
| backend style checks | `cd backend && sh mvnw checkstyle:check spotless:check` | Verifies Checkstyle rules and Spotless formatting; `sh mvnw spotless:apply` auto-fixes formatting. |
<!-- sdlc:auto:end testing -->

<!-- sdlc:auto:start troubleshooting -->
| Problem | Solution |
|---|---|
| Backend starts but data isn't persisted between runs. | No DATABASE_URL is set, so the app falls back to an in-memory H2 database. Run `docker compose up -d db` and set DATABASE_URL (see .env.example) to use PostgreSQL. |
| `npm run build` succeeds but deployment or CI later fails on type errors. | The build script does not typecheck; run `cd frontend && npm run typecheck` (tsc --noEmit) to catch issues before relying on build output. |
| Playwright e2e tests fail immediately with a missing browser error. | Run `npm run test:e2e:install` once to fetch Chromium before `npm run test:e2e`. |
| Frontend requests fail or hit the wrong backend. | Set VITE_API_BASE_URL (frontend/src/lib/api.ts) to the backend's URL; it defaults to http://localhost:8000. |
| Signed-in screens keep bouncing back to /sign-in. | The SPA calls GET /me to validate the stored session token on every protected route; ensure the backend is running and the token in localStorage hasn't expired/been revoked (sign in again). |
<!-- sdlc:auto:end troubleshooting -->
