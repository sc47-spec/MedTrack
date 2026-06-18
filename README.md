# MedTrack: Pharmacy Inventory & Expiry Alerts Backend

MedTrack is a Spring Boot backend microservices system designed for pharmacies and small clinics. It tracks medicine stock across batches, automatically detects approaching expiry dates, and raises restock and expiry alerts.

The system is split into two communicating microservices:
1. **Inventory Service (Port 8081)**: Owns drug details, batches, user authentication, and transaction logging.
2. **Notification Service (Port 8082)**: Coordinates alert delivery, dismissals, and houses a scheduled background checker job.

---

## System Architecture

```
Client (Postman / Frontend)
        │
        ▼
┌───────────────────┐        REST Call        ┌────────────────────────┐
│ Inventory Service │ ◄──────────────────────►│  Notification Service  │
│    (Port 8081)    │                         │      (Port 8082)       │
└─────────┬─────────┘                         └───────────┬────────────┘
          │                                               │
          ▼                                               ▼
     H2 / MySQL                                      H2 / MySQL
 (Inventory Schema)                             (Notification Schema)
```

- **Stateless JWT Security**: A shared signature HMAC key secures both services. Endpoints are strictly annotated with `@PreAuthorize` based on roles.
- **Inter-service Authentication**: The Notification Service scheduled scheduler uses a configured username and password to log in via `/api/auth/login`, retrieves a JWT, caches it, and injects it via a custom Feign `RequestInterceptor` on all outgoing Feign requests to Inventory Service.
- **Audit Trails (AOP)**: An `@Aspect` logs caller username, method parameters, and execution duration for every REST endpoint.

---

## Microservices Configuration

The system uses Spring Boot active profiles (`dev` and `docker`) to support seamless local H2 runs and containerized MySQL runs.

### 1. Default/Development Profile (`dev`)
- **Database**: H2 (In-memory, requires zero installation).
- **H2 Console Path**: `/h2-console`
- **Scheduler Delay**: Runs every 10 seconds (for fast verification of expiry/restock alerts).

### 2. Containerized Profile (`docker`)
- **Database**: MySQL 8.0.
- **Scheduler Delay**: Configured with a daily cron expression (`0 0 0 * * *`) for production deployment.

---

## Seed Accounts & Roles

At startup, three test users are automatically registered in the database:

| Username | Password | Role | Permissions |
|---|---|---|---|
| `pharmacist` | `pharmacist123` | `PHARMACIST` | View stock, dispense medicine, view alerts, dismiss alerts. |
| `admin` | `admin123` | `STORE_ADMIN` | All pharmacist permissions + create/update drugs and batches, restock. |
| `superadmin` | `superadmin123` | `SUPER_ADMIN` | Full backend access, create users, view stock transactions audit log. |

---

## Prerequisites
- **Java**: JDK 21 or higher.
- **Maven**: A Maven wrapper (`mvnw` / `mvnw.cmd`) is included in each service directory — no separate Maven installation required.

---

## How to Run

### Method 1: Local Development (H2 In-Memory)
1. **Start the Inventory Service**:
   ```bash
   cd inventory-service
   $env:SPRING_PROFILES_ACTIVE="dev"; .\mvnw.cmd spring-boot:run
   ```
   Service starts on port **8081**.
2. **Start the Notification Service**:
   ```bash
   cd ../notification-service
   $env:SPRING_PROFILES_ACTIVE="dev"; .\mvnw.cmd spring-boot:run
   ```
   Service starts on port **8082**.

### Method 2: Containerized Execution (MySQL)
Run the following command in the root folder (where `docker-compose.yml` resides):
```bash
docker-compose up --build
```
This builds both microservice containers and launches them alongside a shared MySQL database container.

**Note**: Docker Compose is provided as a deployment option and has been validated for syntax and configuration correctness. It was not run locally due to a Docker installation issue on the development machine. This should be verified by a teammate or on a machine with Docker installed before final deployment.

---

## Step-by-Step Demo Steps

Follow this workflow using the provided **`postman_collection.json`** to observe the expiry alerts firing live:

### 1. Authenticate and Setup JWT
1. Call **`Auth -> Login - Store Admin`** (`POST /api/auth/login`).
2. Copy the `token` from the response.
3. In Postman, click on the **MedTrack API Collection** folder, navigate to **Variables**, and paste the token into the `bearer_token` variable value. Save the variables.

### 2. Register a Drug
1. Call **`Drugs -> Create Drug`** (`POST /api/drugs`).
   *This registers Aspirin 100mg with a minimum stock level of 40.*

### 3. Add an Expiring Batch (To trigger Expiry Alert)
1. Call **`Batches -> Add Batch`** (`POST /api/batches`).
   *This adds a batch `ASP-2026-A` with quantity 100, but sets the `expiryDate` to a very close date (e.g. next week or within 30 days).*
2. Look at the console logs of **`notification-service`**. Within 10 seconds, the scheduled job will execute and log:
   `[Warn] Generated EXPIRY alert for drug: Aspirin Cardio 100mg`

### 4. Verify Expiry Alert
1. Call **`Alerts -> Get Pending Alerts`** (`GET http://localhost:8082/api/alerts`).
2. You should see a pending `EXPIRY` alert details:
   ```json
   {
       "id": 1,
       "type": "EXPIRY",
       "drugId": 1,
       "message": "Drug 'Aspirin Cardio 100mg' (Batch 'ASP-2026-A') is expiring soon...",
       "status": "PENDING"
   }
   ```

### 5. Dispense Medicine to Trigger Restock Alert
1. Call **`Stock -> Dispense Medicine`** (`POST /api/stock/dispense`) with quantity `85` (deducting from the batch of 100).
   *Remaining stock: 15. Since 15 is less than the minStockLevel (40), a restock condition is met.*
2. Check the logs or wait 10 seconds. The scheduled task will generate a `RESTOCK` alert.
3. Call **`Alerts -> Get Pending Alerts`**. You will now see two alerts: one `EXPIRY` and one `RESTOCK`.

### 6. Dismiss Alerts
1. Call **`Alerts -> Dismiss Alert`** (`PUT http://localhost:8082/api/alerts/1/dismiss`).
2. Retrieve pending alerts again — the dismissed alert is gone from the pending list.

### 7. Audit Log Access
1. Call **`Auth -> Login - Super Admin`** to authenticate as `superadmin`, and update your Postman token.
2. Call **`Stock -> Get Transaction History`** (`GET /api/stock/transactions`) to review the immutable ledger of stock transactions.
3. Attempting to call this endpoint as `pharmacist` will return a `403 Forbidden` response, verifying the role-based access control.
