<!-- sdlc:auto:start adr -->
# ADR-0001: Use React 19 for Frontend

Status: Accepted  
Date: 2026-12-15

## Context and Problem Statement

Which Frontend technology does the project use? Decided in architecture v1.

## Considered Options

- React 19
- Vue
- Svelte

## Decision Outcome

Chosen option: React 19, because A handful of screens (sign-in, shelf list, book list with read toggle and delete) with light interactivity; React stores the opaque session token and renders the 'name is taken' and 'shelf is full' messages.

## Consequences

Delivered as a Vite SPA on its own origin, so it sends Authorization: Bearer rather than relying on cookies; no SSR, which is fine for this small private app.
<!-- sdlc:auto:end adr -->