# MedTrack — Project Progress

## Phase 1: Project Setup and Architecture
- [x] Initialize Spring Boot multi-module project
- [x] Configure shared JWT secret across services
- [x] Set up dev and docker profiles

## Phase 2: Inventory Service Core
- [x] Drug entity, repository, and CRUD endpoints
- [x] Batch entity with expiry date tracking
- [x] Stock transaction entity and dispensing logic
- [x] FEFO (First-Expiry-First-Out) dispensing algorithm
- [x] H2 and MySQL datasource configuration

## Phase 3: Notification Service Core
- [x] Alert entity (EXPIRY, RESTOCK types)
- [x] Alert CRUD endpoints (create, list, dismiss)
- [x] Scheduled expiry/restock checker job
- [x] Feign client for inter-service communication with Inventory Service

## Phase 4: Security
- [x] JWT authentication filter (JwtFilter)
- [x] SecurityConfig with endpoint-level access rules
- [x] Role-based access control: PHARMACIST, STORE_ADMIN, SUPER_ADMIN
- [x] Seed accounts created at startup
- [x] Inter-service auth: Notification Service authenticates via /api/auth/login, caches JWT

## Phase 5: Cross-Cutting Concerns
- [x] AOP audit logging (method name, args, execution time, username)
- [x] Global exception handler with structured error responses
- [x] Bean validation on DTOs

## Phase 6: Docker
- [x] Inventory Service Dockerfile (multi-stage, JDK 21 pinned)
- [x] Notification Service Dockerfile (multi-stage, JDK 21 pinned)
- [x] docker-compose.yml with MySQL 8.0, both services, correct networking

## Phase 7: Verification and Documentation
- [x] Verify local compilation and execution (both services start cleanly under dev profile)
- [x] Write walkthrough.md (confirmed results for all verified features)

### Verification Evidence Summary
- Both services start cleanly on ports 8081/8082 under the dev profile (H2).
- JWT auth confirmed across both services via shared HMAC secret.
- FEFO dispensing confirmed: batch 100 → 15 units, picking nearest expiry.
- EXPIRY and RESTOCK alerts both fired correctly via the scheduled job.
- AOP logging confirmed: method name, args, execution time, username all logged.
- Inter-service auth confirmed: real /api/auth/login, JWT caching, re-auth after restart.
- RBAC confirmed: Pharmacist → GET /api/stock/transactions → 403 Forbidden (clean JSON).
- 500-vs-403 bug found and fixed (see walkthrough.md for root cause).
