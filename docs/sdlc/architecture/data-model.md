# Data Model

<!-- sdlc:auto:start entities -->
### users

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| email | varchar(255) | False | — | False |
| password_hash | varchar(100) | False | — | False |
| created_at | timestamptz | False | — | False |

### sessions

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| token | varchar(64) | True | — | False |
| user_id | bigint | False | users.id | False |
| created_at | timestamptz | False | — | False |
| expires_at | timestamptz | False | — | False |

### shelves

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| user_id | bigint | False | users.id | False |
| name | varchar(100) | False | — | False |
| created_at | timestamptz | False | — | False |

### books

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| shelf_id | bigint | False | shelves.id | False |
| user_id | bigint | False | users.id | False |
| title | varchar(255) | False | — | False |
| author | varchar(255) | False | — | False |
| is_read | boolean | False | — | False |
| created_at | timestamptz | False | — | False |
<!-- sdlc:auto:end entities -->

<!-- sdlc:auto:start relationships -->
| Source | Target | Type |
|---|---|---|
| users | sessions | one-to-many |
| users | shelves | one-to-many |
| shelves | books | one-to-many |
| users | books | one-to-many |
<!-- sdlc:auto:end relationships -->

<!-- sdlc:auto:start er-diagram -->
```mermaid
erDiagram
  users {
    bigint id PK
    varchar_255_ email
    varchar_100_ password_hash
    timestamptz created_at
  }
  sessions {
    varchar_64_ token PK
    bigint user_id FK
    timestamptz created_at
    timestamptz expires_at
  }
  shelves {
    bigint id PK
    bigint user_id FK
    varchar_100_ name
    timestamptz created_at
  }
  books {
    bigint id PK
    bigint shelf_id FK
    bigint user_id FK
    varchar_255_ title
    varchar_255_ author
    boolean is_read
    timestamptz created_at
  }
  users ||--o{ sessions : "one-to-many"
  users ||--o{ shelves : "one-to-many"
  shelves ||--o{ books : "one-to-many"
  users ||--o{ books : "one-to-many"
```
<!-- sdlc:auto:end er-diagram -->
