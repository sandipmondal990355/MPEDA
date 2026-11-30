# reporting-audit-service

Spring Boot 4 / Java 21 / PostgreSQL (JDBC + Flyway). Secured with JWT Bearer tokens (send `Authorization: Bearer <token>`; signing key via `JWT_SECRET`). Port **8090**.

## Structure
`entity/` (5 JPA entities = the 5 tables), `repository/` (Spring Data repositories + two SQL query classes for the report/dashboard aggregates),
`service/`, `controller/`, `dto/`, `exception/`, `db/migration/` (Flyway).

## Run
```bash
createdb reporting_audit_db        # DB settings: src/main/resources/application.yaml
./gradlew bootRun                  # Flyway creates the tables and seeds report_definitions
./gradlew test                     # unit tests, no database needed
```
Swagger UI: http://localhost:8090/swagger-ui.html

## APIs
| # | Method | Path | Codes |
|---|--------|------|-------|
| 1 | POST | /api/v1/audit/events | 201 created, 200 idempotent replay, 400 |
| 2 | GET | /api/v1/audit/events?entityType&entityId&actorId&dateFrom&dateTo&page&size | 200, 400 |
| 3 | GET | /api/v1/reports/traceability?lotId&format | 200, 400, 404 (no snapshot for the lot) |
| 4 | GET | /api/v1/reports/catch?dateFrom&dateTo&vesselId&speciesId&format | 200, 400 |
| 5 | GET | /api/v1/reports/procurement?dateFrom&dateTo&buyerId&sellerId&format | 200, 400 |
| 6 | GET | /api/v1/reports/transport?dateFrom&dateTo&plantId&format | 200, 400 |
| 7 | GET | /api/v1/reports/mpeda-submissions?dateFrom&dateTo&status&format | 200, 400 |
| 8 | GET | /api/v1/reports/quantity-balance?sourceId&speciesId&format | 200, 400 (bad format/uuid) |
| 9 | GET | /api/v1/dashboard/summary?dateFrom&dateTo | 200, 400 |
| 10 | GET | /api/v1/audit/entity/{entityType}/{entityId} | 200, 404 |

`format` = JSON (default) or CSV (CSV text is returned in the `csv` field). Optional header `X-User-Id` is stored as `report_runs.requested_by`.

## How the reports get their data (assumption - please confirm)
This service owns only audit/report tables; catch, procurement, transport etc. live in other services. So the reports are built
from the audit events those services post to API 1, using this convention (`entityType` / `action` / `afterData` keys):

| Report | entityType | action | afterData keys used |
|--------|-----------|--------|---------------------|
| catch | CATCH_RECORD | CREATED | vesselId, speciesId, quantity, unit |
| procurement | PROCUREMENT | CREATED | buyerId, sellerId, lotId, quantity, unit, amount |
| transport | SHIPMENT | any | plantId, status, vehicleId |
| mpeda-submissions | MPEDA_SUBMISSION | any (latest event per submission = current state) | status, referenceNo, lotId |
| quantity-balance | QUANTITY_LEDGER | CREDIT / DEBIT | sourceId, speciesId, quantity (positive) |
| traceability | - | - | audit events whose entityId or afterData.lotId is the lot (+ the latest `traceability_snapshots` row if one exists; 404 only if neither exists) |

Other decisions: dateFrom/dateTo required (UTC days, inclusive) for catch/procurement/transport/mpeda; entityType/action/actor.type are
upper-cased; `correlationId` is the idempotency key for API 1 (unique with action+entity); event time is always server time;
the caller's IP is stored when `ipAddress` is not sent; each report call is logged in `report_runs`; reports return at most 10,000 rows
(`truncated=true` if more); the entity timeline returns at most 1,000 events (oldest first); calling the dashboard without dates
(last 30 days) also saves/overwrites today's row in `dashboard_snapshots`; `report_definitions.query_definition` only documents the source -
the SQL is in code, never executed from the database. No API writes `traceability_snapshots` (none in the sheet), so the traceability report is built from audit events and uses a snapshot only if another process has stored one.

## Roles (JWT claim `stakeholderType` / `roles`)
* `/api/v1/reports/**`, `/api/v1/dashboard/**`, `GET /api/v1/audit/**`: MPEDA_OFFICER only
* `POST /api/v1/audit/events`: any stakeholder (so other services/users can record events)
* Missing/invalid token -> 401, wrong role -> 403. Rules live in `SecurityRoles` + `@PreAuthorize` on the controllers.
