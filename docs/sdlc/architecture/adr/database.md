<!-- sdlc:auto:start adr -->
# ADR-0003: Use PostgreSQL 16 for Database

Status: Accepted  
Date: 2026-12-15

## Context and Problem Statement

Which Database technology does the project use? Decided in architecture v1.

## Considered Options

- PostgreSQL 16
- MySQL
- SQLite

## Decision Outcome

Chosen option: PostgreSQL 16, because Simple related tables with database-enforced guarantees: unique email, unique shelf name per user, and cascade delete of books with their shelf.

## Consequences

A full RDBMS is more than a single-user toy needs, but the integrity constraints remove whole classes of application bugs.
<!-- sdlc:auto:end adr -->