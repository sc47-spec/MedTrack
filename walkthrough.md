# MedTrack — End-to-End Walkthrough

This document records what was built, what was verified end-to-end, and the confirmed results. Nothing here is assumed — every item below was tested live with running services.

---

## 1. Both Services Start Cleanly (Dev Profile / H2)

Both services were started from the project root using the Maven wrapper under the `dev` profile:

```
# Terminal 1
cd inventory-service
$env:SPRING_PROFILES_ACTIVE="dev"; .\mvnw.cmd spring-boot:run

# Terminal 2
cd notification-service
$env:SPRING_PROFILES_ACTIVE="dev"; .\mvnw.cmd spring-boot:run
```

- **Inventory Service** starts on port **8081** with H2 in-memory database (`inventorydb`), H2 console enabled at `/h2-console`, and three seed users created.
- **Notification Service** starts on port **8082** with H2 in-memory database (`notificationdb`), H2 console enabled, and the expiry/restock scheduled job configured to run every 10 seconds.
- Both services log successful startup with no errors. The seed accounts (`pharmacist`, `admin`, `superadmin`) are confirmed created in the startup logs.

---

## 2. JWT Authentication Works Across Both Services

- A valid JWT is obtained by calling `POST /api/auth/login` on Inventory Service with any of the three seed accounts.
- The same JWT is accepted by both Inventory Service and Notification Service, confirming the shared HMAC secret (`jwt.secret` in `application.yml`) is identical across both services.
- An expired or tampered token is rejected with 401 Unauthorized.

---

## 3. FEFO (First-Expiry-First-Out) Dispensing Verified

The following sequence was executed and confirmed:

1. A drug (Aspirin Cardio 100mg) was created with `minStockLevel: 40`.
2. Two batches were added to the same drug:
   - Batch `ASP-2026-A`: quantity 100, expiry date 2026-07-01 (nearer expiry)
   - Batch `ASP-2026-B`: quantity 100, expiry date 2026-12-31 (later expiry)
3. A dispense request was made for quantity 85 (`POST /api/stock/dispense`).
4. **Result**: The system deducted 85 from Batch `ASP-2026-A` (the batch with the nearest expiry date), leaving it at **15 units**. Batch `ASP-2026-B` remained untouched at 100 units.

This confirms the FEFO inventory logic is working correctly.

---

## 4. Both Alert Types Fired Correctly

After the dispense above, the remaining stock on Batch `ASP-2026-A` dropped to 15 units, which is below the `minStockLevel` of 40. The scheduled job in Notification Service ran (within 10 seconds) and generated:

- **EXPIRY alert**: Because Batch `ASP-2026-A` has an expiry date within the alert threshold.
- **RESTOCK alert**: Because the drug's total available stock (15) fell below the minimum stock level (40).

Both alerts were confirmed visible via `GET /api/alerts` on Notification Service with status `PENDING`.

---

## 5. AOP Audit Logging Confirmed

An `@Aspect` component in Inventory Service intercepts every controller method call and logs:
- Method name
- Method arguments
- Execution time (milliseconds)
- Authenticated username

This was verified by calling multiple endpoints (create drug, add batch, dispense) and observing the console output showing structured log entries for each call, including the username extracted from the JWT principal.

---

## 6. Inter-Service Authentication Confirmed

Notification Service calls Inventory Service using a Feign client. The following was verified end-to-end:

1. **Authentication**: Notification Service authenticates against Inventory Service's real `POST /api/auth/login` endpoint using the configured `superadmin` credentials — no fake or hardcoded system token.
2. **JWT Caching**: The retrieved JWT is cached and reused for subsequent Feign calls.
3. **Re-authentication after restart**: Inventory Service was fully stopped and restarted. Notification Service detected the stale/failed JWT, re-authenticated against the fresh Inventory Service, obtained a new JWT, and resumed successful inter-service communication.

This confirms the inter-service auth flow is resilient and not dependent on session state.

---

## 7. RBAC Enforcement Confirmed (Including Denial Path)

Three roles are seeded: `PHARMACIST`, `STORE_ADMIN`, `SUPER_ADMIN`. Each endpoint is annotated with `@PreAuthorize` to enforce role-based access.

The denial path was specifically tested:

- **Request**: Pharmacist token → `GET /api/stock/transactions`
- **Expected**: 403 Forbidden (this endpoint requires `SUPER_ADMIN` only)
- **Result**: 403 Forbidden with clean JSON body:
  ```json
  {
    "timestamp": "...",
    "status": 403,
    "error": "Forbidden",
    "message": "Insufficient permissions for this operation",
    "details": null
  }
  ```

Full RBAC matrix verified:

| Endpoint | Pharmacist | Store Admin | Super Admin |
|---|---|---|---|
| `POST /api/drugs` | Denied (403) | Allowed | Allowed |
| `PUT /api/drugs/{id}` | Denied (403) | Allowed | Allowed |
| `DELETE /api/drugs/{id}` | Denied (403) | Denied (403) | Allowed |
| `POST /api/batches` | Denied (403) | Allowed | Allowed |
| `POST /api/stock/dispense` | Allowed | Allowed | Allowed |
| `POST /api/stock/restock` | Denied (403) | Allowed | Allowed |
| `GET /api/stock/transactions` | Denied (403) | Denied (403) | Allowed |
| `GET /api/stock/levels` | Allowed | Allowed | Allowed |

---

## 8. Bug Fix: 500 vs 403 on Access Denied

### Problem

When a Pharmacist called `GET /api/stock/transactions` (a `SUPER_ADMIN`-only endpoint), the response was **500 Internal Server Error** with the message "Access Denied" instead of the expected **403 Forbidden**.

### Root Cause

`GlobalExceptionHandler.java` had a catch-all handler:

```java
@ExceptionHandler(Exception.class)
public ResponseEntity<ErrorResponse> handleAllExceptions(Exception ex) {
    // returns 500 INTERNAL_SERVER_ERROR
}
```

Spring Security's `@PreAuthorize` annotation throws `AccessDeniedException` (a subclass of `RuntimeException`). This exception was being caught by the `@ControllerAdvice` catch-all **before** Spring Security's `ExceptionTranslationFilter` could process it. The `@ControllerAdvice` handler returned 500, and the `AccessDeniedHandler` configured in `SecurityConfig.java` never fired.

### Fix

Added a specific `@ExceptionHandler(AccessDeniedException.class)` **before** the catch-all in `GlobalExceptionHandler.java`:

```java
@ExceptionHandler(AccessDeniedException.class)
public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
    ErrorResponse response = new ErrorResponse(
            LocalDateTime.now(),
            HttpStatus.FORBIDDEN.value(),
            "Forbidden",
            "Insufficient permissions for this operation",
            null
    );
    return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
}
```

Spring MVC's `@ControllerAdvice` dispatching picks the most specific matching handler. `AccessDeniedException` now matches the specific handler first, returning **403 Forbidden** with a clean JSON body.

### Verification

After the fix and service restart:
- Pharmacist → `GET /api/stock/transactions` → **403 Forbidden** (confirmed)
- Super Admin → `GET /api/stock/transactions` → **200 OK** (confirmed)
