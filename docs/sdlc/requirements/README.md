# Product Requirements

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
## Summary

### REQ-STACK · approved · source: requirements:technology stack

Product owner approved an exact technology stack: Spring Boot backend, React frontend, PostgreSQL database, hosted on AWS. No substitutions permitted.

- Backend: Spring Boot 4.1
- Frontend: React 19 -- screens are a sign-in page, shelf list, and book list with read/unread toggle and delete; auth and heavier logic live server-side
- Database: PostgreSQL 16 -- chosen to enforce unique-shelf-name-per-user and book-belongs-to-one-shelf/owner at the DB level
- Cloud: AWS -- runs a small web app plus managed PostgreSQL (RDS); scales down cheaply for personal-scale use, room to grow

### REQ-SERVICES · approved · source: requirements:technology stack (cloud rationale)

Hosting model is a small web application plus a managed PostgreSQL database service (AWS RDS); no other external services are used.

- Web app hosted on AWS, backed by a managed PostgreSQL instance (RDS)
- No email-sending service, no payment/billing service, no file/object storage service -- these are explicitly out of scope

**Related:** REQ-STACK

### REQ-SCOPE · approved · source: requirements:scope

Delivery scope is lightweight (requirements v1). In scope: full account lifecycle minus password reset/deletion, shelf CRUD, book add/toggle/delete, per-user isolation, and server-configured shelf capacity. Out of scope: email, payments, file uploads.

In scope: email/password sign-up, sign-in, sign-out; sign-in page as sole view for signed-out visitors; create/rename/delete shelves (deleting a shelf removes its books); add a book with required title+author; view a shelf's books newest-first with title/author/read status; toggle read/unread; delete a book; per-user isolation with 'not found' for others' data; unique shelf name per user ('name is taken'); shelf capacity limit ('shelf is full'); hashed passwords with server-side sessions; book title/author fixed after creation; shelf limit set by server config (default 50); free app, no billing.
Out of scope: no email sending, no payments, no file uploads (e.g. cover images), no password reset, no account deletion, no shelf sharing.

### REQ-FEAT-AUTH · approved · source: requirements:Sign-in & accounts

Covers account creation, sign-in, sign-out, and restricting signed-out visitors to only the sign-in/sign-up pages.

- Create account: email+password required (both non-blank); rejected if email already registered (told so); success signs the user in.
- Sign in: correct email+password takes user to their shelves; mismatch keeps user signed out with a generic invalid-credentials message (does not reveal if email exists).
- Sign out: ends session, returns to sign-in page; reopening a shelves/books page afterward shows the sign-in page.
- Only sign-in page when signed out: any shelf/book page or action request redirects to sign-in; app root shows only sign-in page with a sign-up option.

### REQ-FEAT-SHELVES · approved · source: requirements:Shelves

Covers creating, renaming, deleting, and listing a signed-in user's own shelves, including name rules and empty states.

- Create shelf: name required, max 100 chars, unique per user; violations: empty name, name >100 chars, or duplicate ('name is taken').
- Rename shelf: same validation rules as create; rejected if new name is empty, too long, or already used by another of the user's shelves.
- Delete shelf: permanently removes the shelf and all its books; no longer appears in the list.
- See my shelves: lists only the user's own shelves; empty state with 'create a shelf' option when the user owns none.

### REQ-FEAT-BOOKS · approved · source: requirements:Books

Covers adding books (with capacity limit), viewing a shelf's books newest-first, toggling read status, deleting books, and that title/author are immutable after creation.

- Add book: title and author both required; starts unread; rejected if title/author blank or shelf already at MAX_BOOKS_PER_SHELF ('shelf is full').
- See shelf's books: listed newest-first with title, author, read/unread status; empty state when shelf has no books.
- Toggle read/unread: flips status, shown updated.
- Delete book: permanently removes it from the shelf.
- Book details fixed after adding: title and author cannot be changed once added; only read-toggle and delete remain available.

### NFR-001 · approved · source: requirements:NFR-001

[security] Passwords must be stored only as hashes, never in readable form.

Each account's password is kept only as a hash so stored data cannot be used to recover the original password.

**Related:** REQ-FEAT-AUTH

### NFR-002 · approved · source: requirements:NFR-002

[security] Sessions must stop granting access once invalid (sign-out or expiry).

Any request made with a signed-out or expired session is treated as signed-out; the user must sign in again.

**Related:** REQ-FEAT-AUTH

### NFR-003 · approved · source: requirements:NFR-003

[security] Private shelf/book pages and actions must be blocked for signed-out visitors.

Every such request is redirected to the sign-in page; no private content is shown to an unauthenticated visitor.

**Related:** REQ-FEAT-AUTH

### NFR-004 · approved · source: requirements:NFR-004

[privacy] Sign-in failures must not reveal whether an email is registered.

A single generic invalid-credentials message is shown regardless of whether the email exists.

**Related:** REQ-FEAT-AUTH

### NFR-005 · approved · source: requirements:NFR-005

[privacy] Each user must see and change only their own shelves and books.

Attempts to view or act on another user's shelf or book are reported as not found; listing endpoints return only the requesting user's data.

**Related:** REQ-FEAT-SHELVES, REQ-FEAT-BOOKS

### NFR-006 · approved · source: requirements:NFR-006

[availability] Shelves and books must persist across sessions and application restarts.

A user's collection remains exactly as left after sign-out/sign-in and after an app restart, stored in PostgreSQL.

**Related:** REQ-FEAT-SHELVES, REQ-FEAT-BOOKS

### NFR-007 · approved · source: requirements:NFR-007

[maintainability] Per-shelf book limit is a server configuration value, defaulting to 50, with no per-user UI control.

MAX_BOOKS_PER_SHELF defaults to 50 when unconfigured; enforced uniformly without any per-user interface setting. Target: default 50 books per shelf.

**Related:** REQ-FEAT-BOOKS
<!-- sdlc:auto:end narrative -->

<!-- sdlc:auto:start summary -->
**Requirements version:** v1  
**Delivery scope:** lightweight  
**Approved:** 2026-12-15

**Capabilities in scope:** Email and password sign-up, sign-in and sign-out, Sign-in page as the only view for signed-out visitors, Create, rename and delete shelves (deleting a shelf removes its books), Add a book to a shelf with required title and author, View a shelf's books newest-first with title, author and read/unread status, Toggle a book read or not-read, Delete a book, Per-user isolation (another user's shelf or book reported as not found), Unique shelf name per user with "name is taken" message, Shelf capacity limit with "shelf is full" message, Email and password login with hashed passwords and server-side sessions, Book title and author fixed after a book is added, Shelf book limit set by server configuration (default 50), No password reset, no account deletion and no shelf sharing, Free app with no payment or billing

**Approved technology stack:**

| Layer | Choice | Rationale |
|---|---|---|
| backend | Spring Boot | — |
| cloud | AWS | A private bookshelf app for individual readers has modest, steady hosting needs, and AWS runs a small web app plus a managed PostgreSQL database (RDS) without fuss. It scales down cheaply for personal-scale use and leaves room to grow if the audience ever widens, so you are not boxed in later. |
| database | PostgreSQL | You named PostgreSQL directly, and it fits the data exactly: users, shelves, and books are simple related tables, and the guarantees you asked for — a shelf name unique per user, and a book belonging to exactly one shelf and one owner — are enforced reliably by the database itself rather than hoped for in code. |
| frontend | React | Your whole product is a handful of plain screens: a sign-in page, a list of shelves, and a list of books with a read/unread toggle and delete. React covers that comfortably and is the standard default, so the interactive bits (toggling a book read, deleting, showing the 'name is taken' and 'shelf is full' messages) stay simple. The heavier page rendering and all the auth work sit in the backend, so the front end here is deliberately light. |
<!-- sdlc:auto:end summary -->

<!-- sdlc:auto:start epics -->
## EPIC-001: User Authentication and Sessions

Self-service signup, sign-in and sign-out for individual readers using email and password. Passwords are stored hashed and sessions are managed server-side. Signed-out visitors can only reach the sign-in page. Assumption: single-scale personal use with self-service signup only — there is no admin role, no password reset (email is out of scope), and no account deletion. Assumption: the app is a server-rendered web application using email+password authentication with hashed passwords and server-side sessions.

### US-001: Sign up with email and password

**Priority:** critical

> As a new visitor, I want to create an account with my email and a password, so that I can start managing my own private bookshelf.

| ID | Given | When | Then |
|---|---|---|---|
| AC-001 | I am a signed-out visitor on the sign-up form | I submit a valid email and a password such as <choose-a-password> | my account is created, my password is stored only in hashed form, and I am signed in |
| AC-002 | an account already exists with the email I enter | I submit the sign-up form with that email | the account is not created and I am told the email is already registered |
| AC-003 | I am on the sign-up form | I submit with the email or the password left blank | the account is not created and I am told both email and password are required |

### US-002: Sign in to my account

**Priority:** critical

> As a registered user, I want to sign in with my email and password, so that I can access my shelves and books.

| ID | Given | When | Then |
|---|---|---|---|
| AC-004 | I have a registered account and I am signed out | I submit my correct email and password | a server-side session is started and I am taken to my shelves |
| AC-005 | I am on the sign-in page | I submit an email and password that do not match a registered account | I am not signed in and I am shown a generic invalid-credentials message that does not reveal whether the email exists |

### US-003: Sign out of my account

**Priority:** high

> As a signed-in user, I want to sign out, so that my session ends and no one can use my account on this device.

| ID | Given | When | Then |
|---|---|---|---|
| AC-006 | I am signed in with an active session | I sign out | my session is ended and I am returned to the sign-in page |
| AC-007 | I have signed out | I try to open a shelves or books page using the back button or a saved link | I am treated as a signed-out visitor and shown the sign-in page |

### US-004: Signed-out visitors see only the sign-in page

**Priority:** critical

> As a signed-out visitor, I want to be restricted to the sign-in (and sign-up) page, so that no private data is reachable without authentication.

| ID | Given | When | Then |
|---|---|---|---|
| AC-008 | I am not signed in | I request any shelf or book page or action | I am redirected to the sign-in page and the private content is not shown |
| AC-009 | I am not signed in | I visit the application root | I see only the sign-in page (with access to sign up) |

### US-005: Sessions end when they are no longer valid

**Priority:** high

> As a security-conscious user, I want my session to stop granting access once it expires or I sign out, so that my account cannot be accessed through a stale session.

| ID | Given | When | Then |
|---|---|---|---|
| AC-010 | I have an active signed-in session | the session expires or I sign out | any further request with that session is treated as signed-out and I must sign in again to continue |

## EPIC-002: Shelf Management

A signed-in user creates, renames and deletes their own shelves. Shelf names are at most 100 characters and must be unique per user, with a "name is taken" message on duplicates. Deleting a shelf also deletes the books on it. Assumption: shelf uniqueness and all rules apply per user, not globally.

### US-006: Create a shelf

**Priority:** critical

> As a signed-in user, I want to create a shelf with a name, so that I can organise my books into a collection.

| ID | Given | When | Then |
|---|---|---|---|
| AC-011 | I am signed in and have no shelf named "To Read" | I create a shelf named "To Read" | the shelf is created under my account and appears in my shelf list |
| AC-012 | I already have a shelf named "To Read" | I try to create another shelf named "To Read" | the shelf is not created and I am told "name is taken" |
| AC-013 | I am creating a shelf | I submit a name longer than 100 characters | the shelf is not created and I am told the name may be at most 100 characters |
| AC-014 | I am creating a shelf | I submit an empty name | the shelf is not created and I am told a name is required |

### US-007: Rename a shelf

**Priority:** high

> As a signed-in user, I want to rename one of my shelves, so that I can correct or update its name.

| ID | Given | When | Then |
|---|---|---|---|
| AC-015 | I own a shelf and the new name is not used by another of my shelves | I rename the shelf to a name of at most 100 characters | the shelf's name is updated |
| AC-016 | I own a shelf and another of my shelves already uses the target name | I rename the shelf to that name | the rename is rejected and I am told "name is taken" |
| AC-017 | I own a shelf | I rename it to an empty name or a name longer than 100 characters | the rename is rejected and I am told the name is required and may be at most 100 characters |

### US-008: Delete a shelf and its books

**Priority:** high

> As a signed-in user, I want to delete one of my shelves, so that I can remove a collection I no longer need.

| ID | Given | When | Then |
|---|---|---|---|
| AC-018 | I own a shelf that contains books | I delete the shelf | the shelf and all of its books are permanently removed from my account |
| AC-019 | I have deleted a shelf | I view my shelf list | the deleted shelf no longer appears |

### US-009: View my shelves

**Priority:** high

> As a signed-in user, I want to see the list of my shelves, so that I can choose one to work with.

| ID | Given | When | Then |
|---|---|---|---|
| AC-020 | I am signed in and own one or more shelves | I open my shelves view | I see only my own shelves |
| AC-021 | I am signed in and own no shelves | I open my shelves view | I see an empty state and the option to create a shelf |

## EPIC-003: Book Management

A signed-in user adds books to their shelves with a required title and author, views a shelf's books newest-first with read/unread status, toggles read state, and deletes books. Title and author are fixed after a book is added. A shelf holds at most MAX_BOOKS_PER_SHELF books (server configuration, default 50); adding to a full shelf is blocked with a "shelf is full" message. Assumption: a book's title and author cannot be edited after creation — the only book actions are add, toggle read/unread, and delete. Assumption: MAX_BOOKS_PER_SHELF is deployment server-side configuration, not a per-user UI setting. File uploads such as cover images are out of scope.

### US-010: Add a book to a shelf

**Priority:** critical

> As a signed-in user, I want to add a book with a title and author to one of my shelves, so that I can record a book in my collection.

| ID | Given | When | Then |
|---|---|---|---|
| AC-022 | I own a shelf that holds fewer than MAX_BOOKS_PER_SHELF books | I add a book with a title and an author | the book is added to that shelf and marked unread by default |
| AC-023 | I am adding a book | I submit with the title or the author left blank | the book is not added and I am told both title and author are required |
| AC-024 | I own a shelf that already holds MAX_BOOKS_PER_SHELF books (default 50) | I try to add another book to it | the book is not added and I am told "shelf is full" |

### US-011: View a shelf's books newest-first

**Priority:** high

> As a signed-in user, I want to see the books on a shelf listed newest-first with their read status, so that I can review my recent additions and reading progress.

| ID | Given | When | Then |
|---|---|---|---|
| AC-025 | I own a shelf that contains books | I open that shelf | its books are listed newest-first, each showing title, author, and read/unread status |
| AC-026 | I own a shelf that contains no books | I open that shelf | I see an empty state indicating there are no books yet |

### US-012: Toggle a book read or not-read

**Priority:** medium

> As a signed-in user, I want to mark a book read or back to not-read, so that I can track which books I have finished.

| ID | Given | When | Then |
|---|---|---|---|
| AC-027 | I own a book currently marked unread | I toggle it to read | the book is shown as read |
| AC-028 | I own a book currently marked read | I toggle it to not-read | the book is shown as unread |

### US-013: Delete a book

**Priority:** medium

> As a signed-in user, I want to delete a book from a shelf, so that I can remove a book I no longer want to track.

| ID | Given | When | Then |
|---|---|---|---|
| AC-029 | I own a book on one of my shelves | I delete it | the book is permanently removed and no longer appears on the shelf |

### US-014: Book title and author are fixed after adding

**Priority:** low

> As a signed-in user, I want the title and author to be unchangeable once a book is added, so that the recorded book details stay as entered, matching the agreed scope.

| ID | Given | When | Then |
|---|---|---|---|
| AC-030 | a book has been added with a title and author | I view the book's available actions | I can only toggle its read status or delete it, with no option to edit its title or author |

## EPIC-004: Per-User Isolation

Strict per-user data isolation: each user sees and changes only their own shelves and books. Any attempt to access another user's shelf or book is reported as not found. Assumption: there is no sharing of shelves or books between users.

### US-015: Access only my own shelves and books

**Priority:** critical

> As a signed-in user, I want to be prevented from seeing or changing other users' data, so that my collection stays private and others' stay private from me.

| ID | Given | When | Then |
|---|---|---|---|
| AC-031 | another user owns a shelf that I do not own | I request that shelf or try to act on it | the shelf is reported as not found |
| AC-032 | another user owns a book that I do not own | I request that book or try to toggle or delete it | the book is reported as not found |
| AC-033 | I am signed in | I list my shelves and books | only shelves and books belonging to my account are returned |

## EPIC-005: Platform, Data Persistence and Scope Boundaries

Non-functional and scope assumptions for the MVP: data persists in PostgreSQL; the app is a free, server-rendered web application; and several features are explicitly excluded. Assumption: the app is free with no payment, billing, or subscription features. Assumption: no password reset, no account deletion, and no shelf sharing. Out of scope: email sending, payments, and file uploads (e.g. book cover images).

### US-016: Persist data reliably in PostgreSQL

**Priority:** high

> As a returning user, I want my shelves and books to still be there after I sign out and back in, so that my collection is durable across sessions.

| ID | Given | When | Then |
|---|---|---|---|
| AC-034 | I have created shelves and books and then signed out | I sign back in later | my shelves and books are shown exactly as I left them, persisted in PostgreSQL |
| AC-035 | the application restarts | I sign in afterwards | my previously saved shelves and books are still present |

### US-017: Shelf capacity set by server configuration

**Priority:** medium

> As a deployer of the app, I want the per-shelf book limit to be set by a server configuration value, so that the capacity can be adjusted at deployment without a per-user UI setting.

| ID | Given | When | Then |
|---|---|---|---|
| AC-036 | MAX_BOOKS_PER_SHELF is not explicitly configured | the application runs | the limit defaults to 50 books per shelf |
| AC-037 | MAX_BOOKS_PER_SHELF is set to a different value in server configuration | a user adds books to a shelf | the configured value is enforced as the maximum and there is no per-user UI control for it |

### US-018: Free app with excluded features honoured

**Priority:** low

> As a user, I want the app to remain free and free of excluded features, so that the MVP stays within its agreed scope.

| ID | Given | When | Then |
|---|---|---|---|
| AC-038 | I am using the app | I move through signup, shelves and books | I am never asked for payment, billing or subscription details |
| AC-039 | I am using the app | I view the available actions | there is no email sending, no file or cover-image upload, no password reset, and no account deletion |
<!-- sdlc:auto:end epics -->
