# MPEDA Seafood Traceability - Master Data Service Technical Documentation

**Document Version:** 1.0.0  
**Service Name:** `master-data-service`  
**Base Path:** `/api/v1`  
**Swagger UI Path:** `/swagger-ui.html`  
**OpenAPI Spec Path:** `/v3/api-docs`  

---

## 1. Executive Summary

The `master-data-service` serves as the centralized master data registry for the **MPEDA Seafood Traceability Technology Solution**. It manages core reference lookups (FAO Species, Fishing Gears, Landing Harbours, Landing Centres, Fishing Vessels, Registered Exporters, Seafood Processing Plants, Transport Vehicles, and General System Reference Values).

---

## 2. Architecture & Design Principles

```
  +-------------------------------------------------------------------------+
  |                          Spring Cloud Gateway                           |
  +-------------------------------------------------------------------------+
                                       |
                                       v  HTTP / API Requests
  +-------------------------------------------------------------------------+
  |                      Master Data Microservice                           |
  |                                                                         |
  |  +--------------------+   +---------------------+   +----------------+  |
  |  |   SecurityConfig   |   |   OpenApiConfig     |   | GlobalExHandler|  |
  |  | (PermitAll / Dev)  |   | (SpringDoc OpenAPI) |   | (RFC 7807/Err) |  |
  |  +--------------------+   +---------------------+   +----------------+  |
  |                                                                         |
  |  +-------------------------------------------------------------------+  |
  |  |               REST Controllers (/api/v1/*)                        |  |
  |  +-------------------------------------------------------------------+  |
  |                                   |                                     |
  |  +-------------------------------------------------------------------+  |
  |  |              Service Layer (Transactional Logic & SLF4J)           |  |
  |  +-------------------------------------------------------------------+  |
  |                                   |                                     |
  |  +-------------------------------------------------------------------+  |
  |  |             Spring Data JPA Repositories & Specifications         |  |
  |  +-------------------------------------------------------------------+  |
  +-------------------------------------------------------------------------+
                                       |  PostgreSQL Dialect / Flyway
                                       v
  +-------------------------------------------------------------------------+
  |                    PostgreSQL Database (masterdata_db)                  |
  +-------------------------------------------------------------------------+
```

### Key Technical Highlights:
- **Framework & Runtime:** Java 21 LTS with Spring Boot `4.1.1` & Spring Cloud Gateway WebMVC compatibility.
- **Database Schema Management:** Automated version-controlled Flyway migration script `V1__init_master_data_schema.sql`.
- **Database Engine:** PostgreSQL with native `UUID` (`gen_random_uuid()`) primary keys and spatial `NUMERIC(10,7)` latitude/longitude coordinates.
- **Validation:** Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Size`, `@NotNull`, `@Pattern`) with structured field-level error messages in responses.
- **Error Response Envelope:** Standardized `ErrorDetails` structure containing timestamp, HTTP status, error classification, message, request path, and field validation maps.
- **Response Wrapper Envelope:** Unified `ApiResponse<T>` and `PagedResponse<T>` wrappers with page metadata (`pageNumber`, `pageSize`, `totalElements`, `totalPages`, `isLast`).
- **Security:** Spring Security configured to allow all endpoints during development (`SecurityConfig`).
- **Logging:** Structured logging via SLF4J (`@Slf4j`) capturing request entry points, unique ID generation, exception tracebacks, and database transaction completions.

---

## 3. Database Schema Reference (`masterdata_db`)

### 3.1 Schema ER Diagram

```mermaid
erDiagram
    harbours ||--o{ landing_centres : contains
    species {
        UUID id PK
        VARCHAR faocode UK
        VARCHAR common_name
        VARCHAR scientific_name
        BOOLEAN active
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    fishing_gears {
        UUID id PK
        VARCHAR code UK
        VARCHAR name
        VARCHAR description
        BOOLEAN active
    }
    harbours {
        UUID id PK
        VARCHAR code UK
        VARCHAR name
        VARCHAR state
        VARCHAR country
        NUMERIC latitude
        NUMERIC longitude
        BOOLEAN active
    }
    landing_centres {
        UUID id PK
        UUID harbour_id FK
        VARCHAR code UK
        VARCHAR name
        NUMERIC latitude
        NUMERIC longitude
        BOOLEAN active
    }
    vessels {
        UUID id PK
        VARCHAR registration_no UK
        VARCHAR name
        VARCHAR imo_no UK
        UUID owner_id
        VARCHAR flag_country
        VARCHAR license_no UK
        VARCHAR size
        VARCHAR status
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    exporters {
        UUID id PK
        VARCHAR code UK
        VARCHAR name
        VARCHAR license_no UK
        VARCHAR address
        VARCHAR status
    }
    processing_plants {
        UUID id PK
        VARCHAR code UK
        VARCHAR name
        VARCHAR license_no UK
        VARCHAR address
        VARCHAR status
    }
    vehicles {
        UUID id PK
        VARCHAR registration_no UK
        VARCHAR vehicle_type
        VARCHAR owner_name
        VARCHAR status
    }
    hauls {
        UUID id PK
        VARCHAR name
        UUID trip_id
        VARCHAR haul_no
        UUID gear_id FK
        TIMESTAMP started_at
        TIMESTAMP ended_at
        VARCHAR area_code
        VARCHAR status
    }
    reference_values {
        UUID id PK
        VARCHAR type
        VARCHAR code
        VARCHAR label
        INTEGER sort_order
        BOOLEAN active
    }
```

---

## 4. Complete API Endpoint Specification

### 4.1 Species API (`/api/v1/species`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/species` | Search species with pagination | None | `ApiResponse<PagedResponse<SpeciesResponse>>` | `200 OK` |
| `POST` | `/api/v1/species` | Create new FAO species | `SpeciesRequest` | `ApiResponse<SpeciesResponse>` | `201 Created` |
| `PUT` | `/api/v1/species/{id}` | Update existing species | `SpeciesRequest` | `ApiResponse<SpeciesResponse>` | `200 OK` |
| `GET` | `/api/v1/species/{id}` | Get single species details | None | `ApiResponse<SpeciesResponse>` | `200 OK` |
| `DELETE`| `/api/v1/species/{id}` | Delete species entry | None | `ApiResponse<Void>` | `200 OK` |

---

### 4.2 Fishing Gear API (`/api/v1/gears`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/gears` | List fishing gears | None | `ApiResponse<PagedResponse<FishingGearResponse>>` | `200 OK` |
| `POST` | `/api/v1/gears` | Create fishing gear | `FishingGearRequest` | `ApiResponse<FishingGearResponse>` | `201 Created` |
| `PUT` | `/api/v1/gears/{id}` | Update fishing gear | `FishingGearRequest` | `ApiResponse<FishingGearResponse>` | `200 OK` |
| `GET` | `/api/v1/gears/{id}` | Get gear by ID | None | `ApiResponse<FishingGearResponse>` | `200 OK` |

---

### 4.3 Harbours API (`/api/v1/harbours`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/harbours` | List harbour master data | None | `ApiResponse<PagedResponse<HarbourResponse>>` | `200 OK` |
| `POST` | `/api/v1/harbours` | Create harbour | `HarbourRequest` | `ApiResponse<HarbourResponse>` | `201 Created` |
| `PUT` | `/api/v1/harbours/{id}` | Update harbour | `HarbourRequest` | `ApiResponse<HarbourResponse>` | `200 OK` |
| `GET` | `/api/v1/harbours/{id}` | Get harbour by ID | None | `ApiResponse<HarbourResponse>` | `200 OK` |

---

### 4.4 Landing Centres API (`/api/v1/landing-centres`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/landing-centres` | List landing centres | None | `ApiResponse<PagedResponse<LandingCentreResponse>>` | `200 OK` |
| `POST` | `/api/v1/landing-centres` | Create landing centre | `LandingCentreRequest` | `ApiResponse<LandingCentreResponse>` | `201 Created` |
| `PUT` | `/api/v1/landing-centres/{id}` | Update landing centre | `LandingCentreRequest` | `ApiResponse<LandingCentreResponse>` | `200 OK` |
| `GET` | `/api/v1/landing-centres/{id}` | Get landing centre by ID | None | `ApiResponse<LandingCentreResponse>` | `200 OK` |

---

### 4.5 Fishing Vessels API (`/api/v1/vessels`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/vessels` | Search fishing vessels | None | `ApiResponse<PagedResponse<VesselResponse>>` | `200 OK` |
| `POST` | `/api/v1/vessels` | Register new vessel | `VesselRequest` | `ApiResponse<VesselResponse>` | `201 Created` |
| `PUT` | `/api/v1/vessels/{id}` | Update vessel details | `VesselUpdateRequest` | `ApiResponse<VesselResponse>` | `200 OK` |
| `GET` | `/api/v1/vessels/{id}` | Get vessel by ID | None | `ApiResponse<VesselResponse>` | `200 OK` |

---

### 4.6 Exporters API (`/api/v1/exporters`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/exporters` | List exporter master data | None | `ApiResponse<PagedResponse<ExporterResponse>>` | `200 OK` |
| `POST` | `/api/v1/exporters` | Register exporter | `ExporterRequest` | `ApiResponse<ExporterResponse>` | `201 Created` |
| `PUT` | `/api/v1/exporters/{id}` | Update exporter | `ExporterRequest` | `ApiResponse<ExporterResponse>` | `200 OK` |
| `GET` | `/api/v1/exporters/{id}` | Get exporter by ID | None | `ApiResponse<ExporterResponse>` | `200 OK` |

---

### 4.7 Processing Plants API (`/api/v1/plants`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/plants` | List processing plants | None | `ApiResponse<PagedResponse<ProcessingPlantResponse>>` | `200 OK` |
| `POST` | `/api/v1/plants` | Register processing plant | `ProcessingPlantRequest` | `ApiResponse<ProcessingPlantResponse>` | `201 Created` |
| `PUT` | `/api/v1/plants/{id}` | Update processing plant | `ProcessingPlantRequest` | `ApiResponse<ProcessingPlantResponse>` | `200 OK` |
| `GET` | `/api/v1/plants/{id}` | Get plant by ID | None | `ApiResponse<ProcessingPlantResponse>` | `200 OK` |

---

### 4.8 Transport Vehicles API (`/api/v1/vehicles`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/vehicles` | List transport vehicles | None | `ApiResponse<PagedResponse<VehicleResponse>>` | `200 OK` |
| `POST` | `/api/v1/vehicles` | Register vehicle | `VehicleRequest` | `ApiResponse<VehicleResponse>` | `201 Created` |
| `PUT` | `/api/v1/vehicles/{id}` | Update vehicle | `VehicleRequest` | `ApiResponse<VehicleResponse>` | `200 OK` |
| `GET` | `/api/v1/vehicles/{id}` | Get vehicle by ID | None | `ApiResponse<VehicleResponse>` | `200 OK` |

---

### 4.9 Reference Values API (`/api/v1/reference-values`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/reference-values` | Get reference value lookups | None | `ApiResponse<List<ReferenceValueResponse>>` | `200 OK` |
| `POST` | `/api/v1/reference-values` | Create reference value | `ReferenceValueRequest` | `ApiResponse<ReferenceValueResponse>` | `201 Created` |
| `PUT` | `/api/v1/reference-values/{id}` | Update reference value | `ReferenceValueRequest` | `ApiResponse<ReferenceValueResponse>` | `200 OK` |
| `GET` | `/api/v1/reference-values/{id}` | Get reference value by ID | None | `ApiResponse<ReferenceValueResponse>` | `200 OK` |

---

### 4.10 Hauls API (`/api/v1/hauls`)

| Method | Endpoint | Description | Request Body | Response Model | HTTP Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/hauls` | List hauls (filters: `search`, `tripId`, `gearId`, `areaCode`, `status`) | None | `ApiResponse<PagedResponse<HaulResponse>>` | `200 OK` |
| `POST` | `/api/v1/hauls` | Create haul | `HaulRequest` | `ApiResponse<HaulResponse>` | `201 Created` |
| `PUT` | `/api/v1/hauls/{id}` | Update haul | `HaulRequest` | `ApiResponse<HaulResponse>` | `200 OK` |
| `GET` | `/api/v1/hauls/{id}` | Get haul by ID | None | `ApiResponse<HaulResponse>` | `200 OK` |

`name` and `haul_no` are mandatory, `trip_id` is an optional reference to a trip (held in another service, so no DB foreign key), `status` is `OPEN` or `CLOSED` (default `OPEN`), `gear_id` references `fishing_gears.id`, and `ended_at` must not be before `started_at`.

---

## 5. Sample Request & Response Payload Examples

### 5.1 Create Species (`POST /api/v1/species`)

**Request Payload:**
```json
{
  "faocode": "PN2",
  "commonName": "Penaeus vannamei",
  "scientificName": "Litopenaeus vannamei",
  "active": true
}
```

**Success Response (`201 Created`):**
```json
{
  "success": true,
  "message": "Species created successfully",
  "data": {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "faocode": "PN2",
    "commonName": "Penaeus vannamei",
    "scientificName": "Litopenaeus vannamei",
    "active": true,
    "createdAt": "2026-10-06T12:00:00.000+05:30",
    "updatedAt": "2026-10-06T12:00:00.000+05:30"
  },
  "timestamp": "2026-10-06T12:00:00.123+05:30"
}
```

### 5.2 Validation Failure Response (`400 Bad Request`)

```json
{
  "timestamp": "2026-10-06T12:01:15.456+05:30",
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid request payload parameters.",
  "path": "/api/v1/species",
  "validationErrors": {
    "faocode": "FAO Code is required",
    "commonName": "Common name must not exceed 200 characters"
  }
}
```

---

## 6. How to Run & Verify

1. **Start PostgreSQL Database:**
   Ensure PostgreSQL server is running on `localhost:5432` with database `masterdata_db` and credentials `postgres` / `root` (or set environment variables `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

2. **Run Microservice:**
   ```bash
   ./gradlew bootRun
   ```

3. **Access Swagger UI:**
   Navigate to [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) to interactively view and test all OpenAPI endpoints.
