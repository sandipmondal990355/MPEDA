# MPEDA Seafood Traceability - Procurement Service Technical Documentation

**Document Version:** 1.0.0  
**Service Name:** `procurement-service`  
**Base Path:** `/api/v1`  
**Server Port:** `8081`  
**Swagger UI Path:** `/swagger-ui.html`  
**OpenAPI Spec Path:** `/v3/api-docs`  

---

## 1. Executive Summary

The `procurement-service` manages seafood procurement operations, trade transactions, and real-time inventory lot tracking for the **MPEDA Seafood Traceability Technology Solution**. It is responsible for:
- Registering procurement transactions between sellers and buyers/exporters.
- Managing line-item catch lots with unit and weight tracking.
- Maintaining live inventory balances (`total`, `reserved`, `allocated`, `available`).
- Executing atomic lot quantity reservations with idempotency guarantees to prevent double-allocations.
- Managing allocation lifecycle transitions (`RESERVED` -> `CONFIRMED` or `RELEASED`).
- Recording an immutable audit ledger (`quantity_ledger`) tracking all inventory movements.
- Attaching digital purchase verification evidence (invoices, receipts, inspection documents).

---

## 2. Architecture & Design Principles

```
  +-------------------------------------------------------------------------+
  |                          Spring Cloud Gateway                           |
  +-------------------------------------------------------------------------+
                                       |
                                       v  HTTP / API Requests (Port 8081)
  +-------------------------------------------------------------------------+
  |                      Procurement Microservice                           |
  |                                                                         |
  |  +--------------------+   +---------------------+   +----------------+  |
  |  |   SecurityConfig   |   |   OpenApiConfig     |   | GlobalExHandler|  |
  |  | (PermitAll / Dev)  |   | (SpringDoc OpenAPI) |   | (RFC 7807/Err) |  |
  |  +--------------------+   +---------------------+   +----------------+  |
  |                                                                         |
  |  +-------------------------------------------------------------------+  |
  |  |  REST Controllers: ProcurementController, AllocationController,   |  |
  |  |                    QuantityBalanceController (/api/v1/*)          |  |
  |  +-------------------------------------------------------------------+  |
  |                                   |                                     |
  |  +-------------------------------------------------------------------+  |
  |  |              Service Layer (Transactional Logic & SLF4J)           |  |
  |  |  - Pessimistic Locking on Live Lot Quantity Balances              |  |
  |  |  - Idempotent Allocation Reservation Processing                   |  |
  |  |  - Immutable Audit Ledger Creation                                |  |
  |  +-------------------------------------------------------------------+  |
  |                                   |                                     |
  |  +-------------------------------------------------------------------+  |
  |  |       Spring Data JPA Repositories & Specifications (Postgres)    |  |
  |  +-------------------------------------------------------------------+  |
  +-------------------------------------------------------------------------+
                                       |  PostgreSQL Dialect / Flyway
                                       v
  +-------------------------------------------------------------------------+
  |                   PostgreSQL Database (procurement_db)                  |
  +-------------------------------------------------------------------------+
```

### Key Technical Highlights:
- **Framework & Runtime:** Java 21 LTS with Spring Boot `4.1.1` & Spring Cloud Gateway WebMVC compatibility.
- **Database Schema Management:** Automated version-controlled Flyway migration script `V1__init_procurement_schema.sql`.
- **Database Engine:** PostgreSQL with native `UUID` (`gen_random_uuid()`) primary keys and precise `NUMERIC(14,3)` weight/quantity calculations.
- **Concurrency Control & Atomic Reservation:** Uses JPA Pessimistic Locking (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) on `quantity_balances` to eliminate race conditions and avoid double-allocating available lot quantities.
- **Idempotency Protection:** Client-generated `idempotency_key` on allocation requests to ensure duplicate network calls safely return the existing reservation.
- **Validation:** Jakarta Bean Validation (`@Valid`, `@NotNull`, `@NotBlank`, `@DecimalMin`) with structured field-level error messages in responses.
- **Error Response Envelope:** Standardized `ErrorDetails` structure containing timestamp, HTTP status, error classification, message, request path, and field validation maps.
- **Response Wrapper Envelope:** Unified `ApiResponse<T>` and `PagedResponse<T>` wrappers with page metadata (`pageNumber`, `pageSize`, `totalElements`, `totalPages`, `isLast`).
- **Security:** Spring Security configured to allow all endpoints during development (`SecurityConfig`).
- **Logging:** Structured logging via SLF4J (`@Slf4j`) capturing request entry points, unique ID generation, exception tracebacks, and database transaction completions.

---

## 3. Database Schema Reference (`procurement_db`)

### 3.1 Schema ER Diagram

```mermaid
erDiagram
    procurements ||--o{ procurement_items : contains
    procurements ||--o{ purchase_evidence : attaches
    allocations ||--o{ quantity_ledger : references

    procurements {
        UUID id PK
        VARCHAR procurement_no UK
        UUID seller_id
        UUID buyer_id
        TIMESTAMP procurement_date
        VARCHAR status
        TIMESTAMP created_at
    }

    procurement_items {
        UUID id PK
        UUID procurement_id FK
        UUID lot_id
        NUMERIC quantity
        VARCHAR unit
    }

    allocations {
        UUID id PK
        UUID source_lot_id
        UUID buyer_id
        NUMERIC quantity
        VARCHAR unit
        VARCHAR status
        VARCHAR idempotency_key UK
        TIMESTAMP created_at
    }

    quantity_balances {
        UUID id PK
        UUID source_lot_id UK
        NUMERIC total_quantity
        NUMERIC reserved_quantity
        NUMERIC allocated_quantity
        NUMERIC available_quantity
        TIMESTAMP updated_at
    }

    quantity_ledger {
        UUID id PK
        UUID source_lot_id
        UUID allocation_id FK
        VARCHAR entry_type
        NUMERIC quantity
        NUMERIC balance_after
        TIMESTAMP created_at
    }

    purchase_evidence {
        UUID id PK
        UUID procurement_id FK
        UUID document_id
        VARCHAR document_type
        TIMESTAMP created_at
    }
```

---

## 4. Complete API Endpoint Specification

### 4.1 Procurements API (`/api/v1/procurements`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/procurements` | Create procurement & initial line item | `CreateProcurementRequest` | `ApiResponse<ProcurementResponse>` | `201 Created`, `400`, `409` |
| `GET` | `/api/v1/procurements` | Search procurements with pagination & filters | None | `ApiResponse<PagedResponse<ProcurementResponse>>` | `200 OK` |
| `GET` | `/api/v1/procurements/{id}` | Get single procurement details with items & evidence | None | `ApiResponse<ProcurementResponse>` | `200 OK`, `404` |
| `POST` | `/api/v1/procurements/{id}/items` | Add additional line item to procurement | `AddProcurementItemRequest` | `ApiResponse<ProcurementItemResponse>` | `201 Created`, `400`, `404`, `409` |
| `POST` | `/api/v1/procurements/{id}/evidence`| Attach purchase document / invoice evidence | `AttachEvidenceRequest` | `ApiResponse<PurchaseEvidenceResponse>` | `201 Created`, `400`, `404` |

---

### 4.2 Allocations API (`/api/v1/allocations`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/allocations/reserve` | Atomically reserve quantity with idempotency key | `ReserveAllocationRequest` | `ApiResponse<AllocationResponse>` | `201 Created`, `400`, `409` |
| `POST` | `/api/v1/allocations/{id}/confirm` | Confirm reserved allocation | None | `ApiResponse<AllocationResponse>` | `200 OK`, `404`, `409` |
| `POST` | `/api/v1/allocations/{id}/release` | Release reserved allocation back to inventory | `ReleaseAllocationRequest` (optional) | `ApiResponse<AllocationResponse>` | `200 OK`, `404`, `409` |
| `GET` | `/api/v1/allocations/{id}` | Get allocation record by ID | None | `ApiResponse<AllocationResponse>` | `200 OK`, `404` |

---

### 4.3 Quantity Balances & Ledger API (`/api/v1`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/quantity-balances` | Get live quantity balance by lot / criteria | None | `ApiResponse<List<QuantityBalanceResponse>>` | `200 OK` |
| `POST` | `/api/v1/quantity-balances/initialize` | Initialize quantity balance for a source lot | `InitializeBalanceRequest` | `ApiResponse<QuantityBalanceResponse>` | `201 Created`, `400`, `409` |
| `GET` | `/api/v1/quantity-ledger` | Get paginated audit trail of quantity movements | None | `ApiResponse<PagedResponse<QuantityLedgerResponse>>` | `200 OK` |

---

## 5. Sample Request & Response Payload Examples

### 5.1 Create Procurement (`POST /api/v1/procurements`)

**Request Payload:**
```json
{
  "procurementNo": "PROC-2026-0001",
  "sellerId": "d3b07384-d113-4c9b-9c60-a29d33b2a543",
  "buyerId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
  "lotId": "e2f3a4b5-c6d7-8e9f-0a1b-2c3d4e5f6a7b",
  "quantity": 500.000,
  "unit": "KG",
  "procurementDate": "2026-10-12T10:30:00+05:30"
}
```

**Success Response (`201 Created`):**
```json
{
  "success": true,
  "message": "Procurement created successfully",
  "data": {
    "id": "7f1d4a8e-5b23-4c12-9e8a-2c8b7f1d4a8e",
    "procurementNo": "PROC-2026-0001",
    "sellerId": "d3b07384-d113-4c9b-9c60-a29d33b2a543",
    "buyerId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
    "procurementDate": "2026-10-12T10:30:00+05:30",
    "status": "DRAFT",
    "createdAt": "2026-10-12T10:30:00.123+05:30",
    "items": [
      {
        "id": "8a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d",
        "procurementId": "7f1d4a8e-5b23-4c12-9e8a-2c8b7f1d4a8e",
        "lotId": "e2f3a4b5-c6d7-8e9f-0a1b-2c3d4e5f6a7b",
        "quantity": 500.000,
        "unit": "KG"
      }
    ],
    "evidence": []
  },
  "timestamp": "2026-10-12T10:30:00.234+05:30"
}
```

---

### 5.2 Atomically Reserve Allocation (`POST /api/v1/allocations/reserve`)

**Request Payload:**
```json
{
  "sourceLotId": "e2f3a4b5-c6d7-8e9f-0a1b-2c3d4e5f6a7b",
  "buyerId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
  "quantity": 150.000,
  "unit": "KG",
  "idempotencyKey": "res-lot-e2f3-tx-001"
}
```

**Success Response (`201 Created`):**
```json
{
  "success": true,
  "message": "Quantity reserved successfully",
  "data": {
    "id": "9b8a7c6d-5e4f-3a2b-1c0d-9e8f7a6b5c4d",
    "sourceLotId": "e2f3a4b5-c6d7-8e9f-0a1b-2c3d4e5f6a7b",
    "buyerId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
    "quantity": 150.000,
    "unit": "KG",
    "status": "RESERVED",
    "idempotencyKey": "res-lot-e2f3-tx-001",
    "createdAt": "2026-10-12T10:32:00.456+05:30"
  },
  "timestamp": "2026-10-12T10:32:00.567+05:30"
}
```

---

### 5.3 Confirm Allocation (`POST /api/v1/allocations/{id}/confirm`)

**Success Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Allocation confirmed successfully",
  "data": {
    "id": "9b8a7c6d-5e4f-3a2b-1c0d-9e8f7a6b5c4d",
    "sourceLotId": "e2f3a4b5-c6d7-8e9f-0a1b-2c3d4e5f6a7b",
    "buyerId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
    "quantity": 150.000,
    "unit": "KG",
    "status": "CONFIRMED",
    "idempotencyKey": "res-lot-e2f3-tx-001",
    "createdAt": "2026-10-12T10:32:00.456+05:30"
  },
  "timestamp": "2026-10-12T10:35:00.123+05:30"
}
```

---

### 5.4 Attach Procurement Evidence (`POST /api/v1/procurements/{id}/evidence`)

**Request Payload:**
```json
{
  "documentId": "c4d5e6f7-a8b9-0c1d-2e3f-4a5b6c7d8e9f",
  "documentType": "PURCHASE_RECEIPT"
}
```

**Success Response (`201 Created`):**
```json
{
  "success": true,
  "message": "Evidence attached successfully",
  "data": {
    "id": "f1e2d3c4-b5a6-9788-1234-56789abcdef0",
    "procurementId": "7f1d4a8e-5b23-4c12-9e8a-2c8b7f1d4a8e",
    "documentId": "c4d5e6f7-a8b9-0c1d-2e3f-4a5b6c7d8e9f",
    "documentType": "PURCHASE_RECEIPT",
    "createdAt": "2026-10-12T10:40:00.789+05:30"
  },
  "timestamp": "2026-10-12T10:40:00.890+05:30"
}
```

---

### 5.5 Validation Failure Response (`400 Bad Request`)

```json
{
  "timestamp": "2026-10-12T10:45:00.111+05:30",
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid request payload parameters.",
  "path": "/api/v1/allocations/reserve",
  "validationErrors": {
    "sourceLotId": "sourceLotId is required",
    "idempotencyKey": "idempotencyKey is required",
    "quantity": "quantity must be greater than 0"
  }
}
```

---

### 5.6 Insufficient Quantity Error Response (`400 Bad Request`)

```json
{
  "timestamp": "2026-10-12T10:46:00.222+05:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Insufficient available quantity for lot e2f3a4b5-c6d7-8e9f-0a1b-2c3d4e5f6a7b. Requested: 1500.000, Available: 200.000",
  "path": "/api/v1/allocations/reserve",
  "validationErrors": null
}
```

---

## 6. How to Run & Verify

1. **Start PostgreSQL Database:**
   Ensure PostgreSQL server is running on `localhost:5432` with database `procurement_db` and credentials `postgres` / `root` (or set environment variables `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

2. **Run Microservice:**
   ```bash
   ./gradlew bootRun
   ```

3. **Access Swagger UI:**
   Navigate to [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) to interactively view, test, and authenticate against all OpenAPI endpoints.
