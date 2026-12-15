# Planning

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
### EPIC-001 · approved · source: planning:EPIC-001

Self-service signup, sign-in and sign-out for individual readers using email and password, with hashed passwords and server-side sessions. Signed-out visitors can only reach the sign-in page.

Assumptions stated: single-scale personal use with self-service signup only -- no admin role, no password reset (email out of scope), no account deletion. The app is assumed to be a server-rendered web application using email+password authentication with hashed passwords and server-side sessions.

**Related:** US-001, US-002, US-003, US-004, US-005

### EPIC-002 · approved · source: planning:EPIC-002

A signed-in user creates, renames and deletes their own shelves, with per-user-unique names up to 100 characters and a 'name is taken' message on duplicates. Deleting a shelf cascades to delete its books.

Assumption stated: shelf-name uniqueness and all shelf rules apply per user, not globally.

**Related:** US-006, US-007, US-008, US-009

### EPIC-003 · approved · source: planning:EPIC-003

A signed-in user adds books (required title and author) to their shelves, views a shelf's books newest-first with read/unread status, toggles read state, and deletes books. A shelf is capped at MAX_BOOKS_PER_SHELF (default 50).

Assumptions stated: a book's title and author cannot be edited after creation -- the only book actions are add, toggle read/unread, and delete; MAX_BOOKS_PER_SHELF is deployment server-side configuration, not a per-user UI setting; file uploads such as cover images are out of scope.

**Related:** US-010, US-011, US-012, US-013, US-014

### EPIC-004 · approved · source: planning:EPIC-004

Strict per-user data isolation: each user sees and changes only their own shelves and books. Any attempt to access another user's shelf or book is reported as not found.

Assumption stated: there is no sharing of shelves or books between users.

**Related:** US-015

### EPIC-005 · approved · source: planning:EPIC-005

Non-functional and scope boundaries for the MVP: data persists in PostgreSQL, the app is a free server-rendered web application, and several features are explicitly excluded.

Assumptions stated: the app is free with no payment, billing, or subscription features; no password reset, no account deletion, no shelf sharing. Out of scope: email sending, payments, and file uploads (e.g. book cover images). Note: US-018 (free app / excluded features honoured) is not clearly placed by goal text into any of the four sprints in the approved plan -- its sprint assignment is unclear from the input.

**Related:** US-016, US-017, US-018

### SPRINT-1 · approved · source: plan:Sprint 1

Sprint 1 goal: authentication foundation -- signup, signin, signout, session expiry, shelf capacity configuration, and data persistence groundwork. Capacity 20 points.

Items inferred from goal-text match (plan input does not explicitly tag items by sprint number): EPIC-001 (unassigned points), US-001 (5, backend-agent), US-002 (5, backend-agent), US-003 (2, backend-agent), US-005 (3, backend-agent), US-016 (2, devops-agent), US-017 (2, devops-agent). Sum of story points = 19, within the 20-point capacity.

**Related:** EPIC-001, US-001, US-002, US-003, US-005, US-016, US-017

### SPRINT-2 · approved · source: plan:Sprint 2

Sprint 2 goal: lock down access for signed-out visitors and deliver full shelf management (create, rename, delete-with-cascade). Capacity 20 points.

Items inferred from goal-text match: US-004 (8, frontend-agent) with its sub-tasks US-004-T1 session-check endpoint (backend-agent), US-004-T2 route guard (frontend-agent), US-004-T3 signed-out root view (frontend-agent); EPIC-002 (unassigned points); US-006 (5, backend-agent), US-007 (3, backend-agent), US-008 (3, backend-agent), US-009 (5, frontend-agent). Sum of story points = 24, which exceeds the stated 20-point capacity -- recorded as given, not reconciled.

**Related:** US-004, US-004-T1, US-004-T2, US-004-T3, EPIC-002, US-006, US-007, US-008, US-009

### SPRINT-3 · approved · source: plan:Sprint 3

Sprint 3 goal: deliver book management -- add books, view a shelf's books newest-first, toggle read status, delete books. Capacity 20 points.

Items inferred from goal-text match: EPIC-003 (unassigned points), US-010 (5, backend-agent), US-011 (5, frontend-agent), US-012 (2, backend-agent), US-013 (2, backend-agent). Sum of story points = 14, within the 20-point capacity.

**Related:** EPIC-003, US-010, US-011, US-012, US-013

### SPRINT-4 · approved · source: plan:Sprint 4

Sprint 4 goal: finish the book-immutability rule and enforce strict per-user isolation across shelves and books. Capacity 20 points.

Items inferred from goal-text match: US-014 (1, frontend-agent), EPIC-004 (unassigned points), US-015 (5, security-agent). Sum of story points = 6, well within the 20-point capacity. US-018 (1, qa-agent) is not clearly matched to this or any sprint's goal text in the input.

**Related:** US-014, EPIC-004, US-015
<!-- sdlc:auto:end narrative -->
