# Architecture

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
## Overview

### ARCH-001 · approved · source: architecture:summary

Overall architecture for the bookshelf app: React 19 SPA, Spring Boot 4.1 REST API, PostgreSQL 16 database, deployed on AWS. Authentication uses server-side sessions keyed by an opaque bearer token; per-user isolation, shelf-name uniqueness, and shelf capacity are enforced server-side and in the database.

Approved v1 architecture. Since the SPA and API are served from separate origins, auth uses an opaque bearer token issued at login and sent as Authorization: Bearer on every call; sign-out or expiry revokes it server-side. Passwords stored only as BCrypt hashes. Shelf-name uniqueness per user and shelf ownership are enforced by database constraints; per-shelf book limit is a server config value MAX_BOOKS_PER_SHELF (default 50). Explicitly out of scope: email, payments, file uploads.

**Related:** US-001, US-002, US-003, US-004, US-005, US-006, US-007, US-008, US-009, US-010, US-011, US-012, US-013, US-014, US-015, US-016, US-017, US-018

### ARCH-002 · approved · source: architecture:components:web

The Bookshelf SPA (React 19) renders sign-in/sign-up and, once authenticated, the shelves and books screens.

Stores the opaque session token and sends it as Authorization: Bearer on every API call. Displays the 'name is taken', 'shelf is full', and generic invalid-credentials messages returned by the API.

**Related:** US-001, US-002, US-003, US-004, US-007, US-010, US-011, US-016

### ARCH-003 · approved · source: architecture:components:api

The Bookshelf API (Spring Boot 4.1) handles sign-up/sign-in/sign-out, session tokens, shelf and book CRUD, per-user authorization, shelf-name uniqueness, and shelf capacity enforcement.

Other users' data is reported as not found rather than forbidden, per the per-user isolation requirement. Spring Data JPA maps the four tables; Spring Security provides BCrypt hashing and the request filter that resolves the bearer token to a user.

**Related:** US-001, US-002, US-003, US-005, US-006, US-007, US-008, US-009, US-012, US-013, US-014, US-015, US-016, US-017

### ARCH-004 · approved · source: architecture:components:db

PostgreSQL 16 provides durable storage of users, sessions, shelves, and books, enforcing shelf-name uniqueness per user and foreign-key ownership.

Ensures collections persist across sign-outs and restarts. Database constraints back the per-user unique shelf name rule and cascade-delete books when a shelf is deleted.

**Related:** US-005, US-007, US-014, US-015, US-017

### ARCH-005 · approved · source: architecture:critical_paths:signup_signin

Sign-up requires unique email and password, hashes the password with BCrypt, creates the account, and issues a session token. Sign-in verifies credentials and returns a generic invalid-credentials message on mismatch without revealing whether the email exists.

On sign-up: email and password required, email must be unique, password BCrypt-hashed, account created, session token issued. On sign-in: credentials verified against stored hash; any mismatch (wrong password or unknown email) yields the same generic error, deliberately not disclosing which field was wrong.

**Related:** US-001, US-002

### ARCH-006 · approved · source: architecture:critical_paths:add_book

Adding a book resolves the session token to the user, confirms shelf ownership (else not found), requires title and author, and enforces MAX_BOOKS_PER_SHELF before inserting the book as unread.

If the shelf is at capacity the API returns 'shelf is full' instead of inserting. If the requesting user does not own the shelf, the API responds as if the shelf does not exist, enforcing per-user isolation.

**Related:** US-008, US-009, US-015, US-016, US-017

### ARCH-007 · approved · source: architecture:critical_paths:create_shelf

Creating a shelf requires a name of at most 100 characters; a per-user unique database constraint rejects duplicate names with 'name is taken'.

Name required, max 100 chars, enforced at both application and database level via a per-user unique constraint on shelf name.

**Related:** US-005, US-006, US-007

### ARCH-008 · approved · source: architecture:entities

Data model has four tables: users, sessions, shelves, books, linked by foreign keys to enforce ownership and support session-based auth.

users: id, email, password_hash, created_at. sessions: token, user_id, created_at, expires_at. shelves: id, user_id, name, created_at. books: id, shelf_id, user_id, title, author, is_read, created_at.

**Related:** US-001, US-002, US-003, US-005, US-006, US-007, US-008, US-009, US-012, US-013, US-014, US-015, US-017

### ARCH-009 · approved · source: architecture:endpoints

REST API surface covers auth (signup/signin/signout, /me), shelf CRUD, and book CRUD, all scoped to the signed-in user's own resources.

POST /auth/signup (create account, email+password required, email unique, returns session token); POST /auth/signin (verify credentials, generic error on mismatch); POST /auth/signout (revoke current token); GET /me (current user, gates private views); GET /shelves and POST /shelves (list / create, name required/max 100/unique per user); PATCH /shelves/{shelfId} and DELETE /shelves/{shelfId} (rename/delete owned shelf, delete cascades to books); GET /shelves/{shelfId}/books and POST /shelves/{shelfId}/books (list newest-first with title/author/read status; add requires title+author, blocked when full); PATCH /books/{bookId} (toggle read status only, title/author immutable); DELETE /books/{bookId} (delete owned book).

**Related:** US-001, US-002, US-003, US-004, US-005, US-006, US-007, US-008, US-009, US-010, US-011, US-012, US-013, US-014, US-015, US-016

### ARCH-010 · approved · source: architecture:deployment_nodes

Three deployment nodes: a CDN-served SPA, a containerized/managed API service, and managed PostgreSQL, each on its own origin/infrastructure.

SPA Host: React 19 static build served from S3 + CloudFront (CDN). API Service: Spring Boot 4.1 on JVM 21, AWS ECS Fargate or Elastic Beanstalk, its own origin. Database: Amazon RDS for PostgreSQL 16 (managed).

### ARCH-011 · approved · source: architecture:technology:frontend

React 19 chosen for the frontend over Vue and Svelte for a small set of screens with light interactivity.

Rationale: handful of screens (sign-in, shelf list, book list with read toggle and delete); React stores the opaque session token and renders the 'name is taken' and 'shelf is full' messages.

**Related:** US-001, US-002, US-010, US-011, US-012, US-013, US-014, US-007, US-016

### ARCH-012 · approved · source: architecture:technology:backend

Spring Boot 4.1 chosen for the backend over Express and FastAPI to host all auth, session, authorization, and CRUD logic.

Rationale: Spring Data JPA maps the four tables; Spring Security provides BCrypt password hashing and the bearer-token request filter.

**Related:** US-001, US-002, US-003, US-015

### ARCH-013 · approved · source: architecture:technology:database

PostgreSQL 16 chosen over MySQL and SQLite for database-enforced guarantees on simple related tables.

Rationale: unique email constraint, unique shelf name per user constraint, and cascade delete of books with their shelf.

**Related:** US-005, US-007, US-014

### ARCH-014 · approved · source: architecture:technology:cloud

AWS chosen over Azure and GCP to run the API and managed PostgreSQL cheaply at personal scale with room to grow.

Rationale: RDS runs managed PostgreSQL cheaply; S3+CloudFront serves the SPA origin.
<!-- sdlc:auto:end narrative -->

<!-- sdlc:auto:start building-blocks -->
## Building Block View

| ID | Name | Technology | Responsibility | Depends on |
|---|---|---|---|---|
| web | Bookshelf SPA | React 19 | Renders the sign-in/sign-up page and, once authenticated, the shelves and books screens; stores the opaque session token and sends it as Authorization: Bearer on every API call; shows the 'name is taken', 'shelf is full', and generic invalid-credentials messages. | api |
| api | Bookshelf API | Spring Boot 4.1 | Spring Boot REST API handling sign-up/sign-in/sign-out, server-side session tokens, shelf and book CRUD, per-user authorization (other users' data reported as not found), shelf-name uniqueness, and shelf capacity enforcement. | db |
| db | PostgreSQL Database | PostgreSQL 16 | Durable storage of users, sessions, shelves, and books; enforces shelf-name uniqueness per user and foreign-key ownership so the collection persists across sign-outs and restarts. | — |

```mermaid
graph TD
  c_web["Bookshelf SPA"]
  c_api["Bookshelf API"]
  c_db["PostgreSQL Database"]
  c_web --> c_api
  c_api --> c_db
```
<!-- sdlc:auto:end building-blocks -->

<!-- sdlc:auto:start runtime -->
## Runtime View

### Sign up and sign in

A visitor submits email and password. On sign-up, email and password are required and the email must be unique; the password is BCrypt-hashed, the account created, and a session token issued. On sign-in, credentials are verified and a generic invalid-credentials message is returned on mismatch without revealing whether the email exists.

- **Components:** web, api, db
- **Modules:** AuthController, AuthService, UserRepository, SessionService, PasswordEncoder
- **Key functions:** signUp(email, password), signIn(email, password), issueSession(userId), hashPassword(raw)

```mermaid
sequenceDiagram
  participant U as SPA
  participant A as API
  participant D as DB
  U->>A: POST /auth/signup email, password
  A->>D: SELECT user by email
  D-->>A: none
  A->>A: hash password with BCrypt
  A->>D: INSERT user
  A->>D: INSERT session token
  A-->>U: 201 token in body
  U->>U: store token, send as Bearer next calls
```

### Add a book with capacity check

An authenticated user adds a book to a shelf they own. The API resolves the session token to the user, confirms the shelf belongs to that user (else not found), requires title and author, counts existing books against MAX_BOOKS_PER_SHELF, and either inserts the book marked unread or returns 'shelf is full'.

- **Components:** web, api, db
- **Modules:** BookController, BookService, ShelfRepository, BookRepository, AuthTokenFilter
- **Key functions:** addBook(shelfId, title, author), assertOwnedShelf(userId, shelfId), countBooks(shelfId), resolveSession(token)

```mermaid
sequenceDiagram
  participant U as SPA
  participant A as API
  participant D as DB
  U->>A: POST /shelves/42/books Bearer token
  A->>D: find session, load user
  A->>D: SELECT shelf 42 for user
  D-->>A: shelf found
  A->>D: COUNT books on shelf
  D-->>A: count
  A->>A: compare with MAX_BOOKS_PER_SHELF
  A->>D: INSERT book read=false
  A-->>U: 201 book created
```

### Create shelf with unique name

An authenticated user creates a shelf. Name is required and at most 100 characters; a per-user unique constraint rejects duplicates with 'name is taken'.

- **Components:** web, api, db
- **Modules:** ShelfController, ShelfService, ShelfRepository
- **Key functions:** createShelf(userId, name), validateName(name)

```mermaid
sequenceDiagram
  participant U as SPA
  participant A as API
  participant D as DB
  U->>A: POST /shelves name Bearer token
  A->>A: validate name length and non-empty
  A->>D: INSERT shelf user_id, name
  D-->>A: unique violation or ok
  A-->>U: 201 created or 409 name is taken
```
<!-- sdlc:auto:end runtime -->

<!-- sdlc:auto:start deployment-view -->
## Deployment View

| Name | Service | Runtime | Scaling | Environment |
|---|---|---|---|---|
| SPA Host | React 19 static build served from S3 + CloudFront | Static assets (CDN) | CDN-managed, single origin for the SPA | dev |
| API Service | Spring Boot 4.1 API | JVM 21 on AWS (ECS Fargate or Elastic Beanstalk), its own origin | 1 instance for dev, horizontally scalable | dev |
| Database | Amazon RDS for PostgreSQL 16 | Managed PostgreSQL 16 | Single db.t-class instance for dev | dev |

| Source | Target | Protocol |
|---|---|---|
| SPA Host | API Service | HTTPS |
| API Service | Database | TLS (PostgreSQL wire protocol) |

```mermaid
graph LR
  n_SPA_Host["SPA Host<br/>React 19 static build served from S3 + CloudFront"]
  n_API_Service["API Service<br/>Spring Boot 4.1 API"]
  n_Database["Database<br/>Amazon RDS for PostgreSQL 16"]
  n_SPA_Host -->|"HTTPS"| n_API_Service
  n_API_Service -->|"TLS (PostgreSQL wire protocol)"| n_Database
```
<!-- sdlc:auto:end deployment-view -->

<!-- sdlc:auto:start decisions -->
## Architecture Decisions

| Layer | Choice | ADR |
|---|---|---|
| Frontend | React 19 | [ADR-0001](adr/frontend.md) |
| Backend | Spring Boot 4.1 | [ADR-0002](adr/backend.md) |
| Database | PostgreSQL 16 | [ADR-0003](adr/database.md) |
| Cloud | AWS | [ADR-0004](adr/cloud.md) |
<!-- sdlc:auto:end decisions -->

<!-- sdlc:auto:start links -->
## Related Documents

- [Data Model](data-model.md)
- [API Specification](api/openapi.yaml)
- [Architecture Decision Records](adr/README.md)
<!-- sdlc:auto:end links -->
