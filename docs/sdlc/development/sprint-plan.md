# Sprint Plan

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start sprints -->
## Sprint 1: Sprint 1

Authentication foundation: signup, signin, signout, session expiry, shelf capacity configuration, and data persistence groundwork.

Capacity: 20 points · Committed: 20

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-001 | Story | Sign up with email and password | 5 | backend-agent | — |
| US-002 | Story | Sign in to my account | 5 | backend-agent | US-001 |
| US-003 | Story | Sign out of my account | 2 | backend-agent | US-002 |
| US-005 | Story | Sessions end when they are no longer valid | 3 | backend-agent | US-002, US-003 |
| US-016 | Story | Persist data reliably in PostgreSQL | 2 | devops-agent | US-001 |
| US-017 | Story | Shelf capacity set by server configuration | 2 | devops-agent | — |
| US-018 | Story | Free app with excluded features honoured | 1 | qa-agent | — |

## Sprint 2: Sprint 2

Lock down access for signed-out visitors and deliver full shelf management (create, rename, delete-with-cascade).

Capacity: 20 points · Committed: 19

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-004 | Story | Signed-out visitors see only the sign-in page | 8 | frontend-agent | US-002, US-003 |
| ↳ US-004-T1 | Task | Implement session-check endpoint | — | backend-agent | — |
| ↳ US-004-T2 | Task | Add route guard for private pages | — | frontend-agent | — |
| ↳ US-004-T3 | Task | Build signed-out root view | — | frontend-agent | — |
| US-006 | Story | Create a shelf | 5 | backend-agent | US-002 |
| US-007 | Story | Rename a shelf | 3 | backend-agent | US-006 |
| US-008 | Story | Delete a shelf and its books | 3 | backend-agent | US-006 |

## Sprint 3: Sprint 3

Deliver book management: add books, view a shelf's books newest-first, toggle read status, delete books.

Capacity: 20 points · Committed: 19

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-009 | Story | View my shelves | 5 | frontend-agent | US-006 |
| US-010 | Story | Add a book to a shelf | 5 | backend-agent | US-006, US-017 |
| US-011 | Story | View a shelf's books newest-first | 5 | frontend-agent | US-010 |
| US-012 | Story | Toggle a book read or not-read | 2 | backend-agent | US-010 |
| US-013 | Story | Delete a book | 2 | backend-agent | US-010 |

## Sprint 4: Sprint 4

Finish book-immutability rule and enforce strict per-user isolation across shelves and books.

Capacity: 20 points · Committed: 6

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-014 | Story | Book title and author are fixed after adding | 1 | frontend-agent | US-010 |
| US-015 | Story | Access only my own shelves and books | 5 | security-agent | US-006, US-010 |

## Unscheduled

_Nothing unscheduled._
<!-- sdlc:auto:end sprints -->
