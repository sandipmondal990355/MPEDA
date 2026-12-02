package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Immutable audit event entry recorded during a vessel trip lifecycle")
@Data
@Builder
public class TripEventResponse {

    public TripEventResponse() {
    }

    public TripEventResponse(UUID id, UUID tripId, String eventType, OffsetDateTime eventAt, UUID actorUserId, Map<String, Object> payload, String clientTransactionId) {
        this.id = id;
        this.tripId = tripId;
        this.eventType = eventType;
        this.eventAt = eventAt;
        this.actorUserId = actorUserId;
        this.payload = payload;
        this.clientTransactionId = clientTransactionId;
    }

    @Schema(description = "Unique identifier of the trip event", example = "d4e5f6a7-1234-4bcd-8ef0-abcdef123456")
    private UUID id;
    @Schema(description = "UUID of the associated trip", example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
    private UUID tripId;
    @Schema(description = "Event type (e.g., TRIP_STARTED, HAUL_CREATED, TRIP_COMPLETED, or custom offline event)", example = "TRIP_STARTED")
    private String eventType;
    @Schema(description = "Timestamp when the event occurred", example = "2026-10-15T05:00:00Z")
    private OffsetDateTime eventAt;
    @Schema(description = "UUID of the user/actor associated with the event", example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f")
    private UUID actorUserId;
    @Schema(description = "JSON payload captured with the event", example = "{\"latitude\":9.96712,\"longitude\":76.24568,\"departureAt\":\"2026-10-15T05:00:00Z\"}")
    private Map<String, Object> payload;
    @Schema(description = "Client idempotency transaction ID if originated via offline sync", example = "evt-dev01-20261015-0001")
    private String clientTransactionId;
}