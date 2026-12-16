# Deployment Guide

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start how-it-deploys -->
Pushes to `main` run `.github/workflows/deploy.yml`, which builds the API image (if there is a backend) and deploys the SPA to AWS Amplify. Commits touching only `docs/sdlc/**` don't deploy. Deployments can also be started from the platform's Deployment tab.
<!-- sdlc:auto:end how-it-deploys -->

<!-- sdlc:auto:start environments -->
| Name | Service | Runtime | Scaling | Environment |
|---|---|---|---|---|
| SPA Host | React 19 static build served from S3 + CloudFront | Static assets (CDN) | CDN-managed, single origin for the SPA | dev |
| API Service | Spring Boot 4.1 API | JVM 21 on AWS (ECS Fargate or Elastic Beanstalk), its own origin | 1 instance for dev, horizontally scalable | dev |
| Database | Amazon RDS for PostgreSQL 16 | Managed PostgreSQL 16 | Single db.t-class instance for dev | dev |
<!-- sdlc:auto:end environments -->

<!-- sdlc:auto:start live -->
**Frontend URL:** https://p6e8bbc0ff093.dshared.amplifyapp.local

**Backend URL:** https://6e8bbc0ff093.local.awsapprunner.local

**Database:** PostgreSQL · aisdlc_6e8bbc0ff093

**Version:** 1e09b55ea78c

**Commit:** `1e09b55`

**Finished:** 2026-12-16
<!-- sdlc:auto:end live -->

<!-- sdlc:auto:start topology -->
```mermaid
graph LR
  n_SPA_Host["SPA Host<br/>React 19 static build served from S3 + CloudFront"]
  n_API_Service["API Service<br/>Spring Boot 4.1 API"]
  n_Database["Database<br/>Amazon RDS for PostgreSQL 16"]
  n_SPA_Host -->|"HTTPS"| n_API_Service
  n_API_Service -->|"TLS (PostgreSQL wire protocol)"| n_Database
```
<!-- sdlc:auto:end topology -->
