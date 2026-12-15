<!-- sdlc:auto:start adr -->
# ADR-0002: Use Spring Boot 4.1 for Backend

Status: Accepted  
Date: 2026-12-15

## Context and Problem Statement

Which Backend technology does the project use? Decided in architecture v1.

## Considered Options

- Spring Boot 4.1
- Express
- FastAPI

## Decision Outcome

Chosen option: Spring Boot 4.1, because Hosts all auth, session, authorization and CRUD logic; Spring Data JPA maps the four tables and Spring Security provides BCrypt hashing and the request filter.

## Consequences

Heavier runtime than a scripting backend, but gives strong validation, transactions and mature security for the per-user isolation and session rules.
<!-- sdlc:auto:end adr -->