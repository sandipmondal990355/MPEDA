# logistics-service

Spring Boot 4 / Java 21 / PostgreSQL service for shipments from source locations to processing plants.

## Run

```bash
createdb logistics_db            # or point DB_URL elsewhere
export DB_URL=jdbc:postgresql://localhost:5432/logistics_db DB_USERNAME=postgres DB_PASSWORD=postgres
./gradlew bootRun                # Flyway creates the schema on first start
./gradlew test                   # unit tests need no database
```
Swagger UI: http://localhost:8080/swagger-ui.html

Secured with JWT Bearer tokens (HS256/384/512). Send `Authorization: Bearer <token>`; set the signing key via `JWT_SECRET`. Swagger UI and `/actuator/**` stay open.

## API

| # | Method | Path | Success | Errors |
|---|--------|------|---------|--------|
| 1 | POST | /api/v1/shipments | 201 | 400, 409 (active duplicate: same source+plant+plannedAt) |
| 2 | GET | /api/v1/shipments?status&plantId&dateFrom&dateTo&page&size | 200 | 400 |
| 3 | GET | /api/v1/shipments/{id} | 200 | 404 |
| 4 | POST | /api/v1/shipments/{id}/vehicle | 201 | 400 (also if not CREATED), 404 |
| 5 | POST | /api/v1/shipments/{id}/items | 201 | 400, 404, 409 (duplicate lot, or not CREATED) |
| 6 | POST | /api/v1/shipments/{id}/dispatch | 200 | 400 (no vehicle/items), 404, 409 (not CREATED) |
| 7 | POST | /api/v1/shipments/{id}/arrive | 200 | 400, 404, 409 (not DISPATCHED/IN_TRANSIT) |
| 8 | POST | /api/v1/shipments/{id}/plant-receipt | 201 | 400, 404, 409 (not ARRIVED / already received) |
| 9 | GET | /api/v1/shipments/{id}/receipt | 200 | 404 |
| 10 | GET | /api/v1/shipments/{id}/events?page&size | 200 | 404 |

Lifecycle: `CREATED -> DISPATCHED -> ARRIVED -> RECEIVED`.

## Decisions made where the sheet was silent (please confirm)
* The unlabeled "Yes/No" column was treated as "writes an audit event": every write endpoint appends a row to `logistics_events`
  (SHIPMENT_CREATED, VEHICLE_ASSIGNED, ITEM_ADDED, DISPATCHED, ARRIVED, PLANT_RECEIVED) in the same transaction.
* `shipment_no` format: `SHP-yyyyMMdd-000001` from DB sequence `shipment_no_seq`.
* `dispatchedAt` / `arrivedAt` default to now; latitude and longitude must be sent together.
* Plant receipt accepts an optional `items[{lotId, receivedQuantity}]`; if given, lots must be on the shipment and sum to `receivedQuantity`.
* `dateFrom`/`dateTo` filter `planned_at` by UTC calendar day, both inclusive. `plantId` filters `destination_plant_id`.
* `IN_TRANSIT` and `CANCELLED` exist in the schema but no endpoint sets them yet.
* Extra DB constraint: unique (shipment_id, lot_id) on `shipment_items`.
* Page size is capped at 100.

## Trying the APIs
Import `postman/logistics-service.postman_collection.json` into Postman and run the requests top to bottom
(ids are saved into collection variables automatically). Swagger UI: http://localhost:8080/swagger-ui.html

## Roles (JWT claim `stakeholderType` / `roles`)
* Reads (GET): any stakeholder (MPEDA_OFFICER, VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT)
* Create / assign vehicle / add items / dispatch / arrive: `HAS_VEHICLE_WRITE` (all stakeholder roles)
* Plant receipt (POST): MPEDA_OFFICER or PROCESSING_UNIT
* Missing/invalid token -> 401, wrong role -> 403. Rules live in `SecurityRoles` + `@PreAuthorize` on `ShipmentController`.
