<!-- sdlc:auto:start adr -->
# ADR-0004: Use AWS for Cloud

Status: Accepted  
Date: 2026-12-15

## Context and Problem Statement

Which Cloud technology does the project use? Decided in architecture v1.

## Considered Options

- AWS
- Azure
- GCP

## Decision Outcome

Chosen option: AWS, because Runs the small API plus managed PostgreSQL (RDS) cheaply at personal scale with room to grow; S3+CloudFront serves the SPA origin.

## Consequences

More service sprawl than a single PaaS, but keeps the two-origin SPA/API layout and managed database straightforward.
<!-- sdlc:auto:end adr -->