# Planning

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
### EPIC-001 · approved · source: planning:EPIC-001

Self-service signup, sign-in and sign-out for individual readers using email and password, with hashed passwords and server-side sessions.

Signed-out visitors can only reach the sign-in page. Assumptions: single-scale personal use, self-service signup only, no admin role, no password reset, no account deletion; server-rendered web app with email+password auth and server-side sessions.

**Related:** US-001, US-002, US-003, US-004, US-005

### EPIC-002 · approved · source: planning:EPIC-002

A signed-in user creates, renames and deletes their own shelves, with per-user-unique names up to 100 characters.

Deleting a shelf also deletes its books. Assumption: shelf-name uniqueness and all shelf rules apply per user, not globally.

**Related:** US-006, US-007, US-008, US-009

### EPIC-003 · approved · source: planning:EPIC-003

A signed-in user adds books (title+author required) to shelves, views them newest-first with read status, toggles read/unread, and deletes books.

A shelf holds at most MAX_BOOKS_PER_SHELF books (server config, default 50); over-limit adds are blocked with 'shelf is full'. Assumptions: title/author immutable after creation (only toggle/delete remain); MAX_BOOKS_PER_SHELF is deployment-side config, not per-user UI; file uploads (e.g. covers) out of scope.

**Related:** US-010, US-011, US-012, US-013, US-014

### EPIC-004 · approved · source: planning:EPIC-004

Strict per-user data isolation: each user sees and changes only their own shelves and books.

Any attempt to access another user's shelf or book is reported as not found. Assumption: no sharing of shelves or books between users.

**Related:** US-015

### EPIC-005 · approved · source: planning:EPIC-005

Non-functional and scope boundaries for the MVP: durable PostgreSQL persistence, free server-rendered app, and explicit feature exclusions.

Assumptions: free app with no payment/billing/subscription features; no password reset, no account deletion, no shelf sharing. Out of scope: email sending, payments, file uploads (e.g. cover images).

**Related:** US-016, US-017, US-018
<!-- sdlc:auto:end narrative -->
