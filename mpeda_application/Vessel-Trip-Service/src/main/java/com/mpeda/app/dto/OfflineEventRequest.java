package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Individual offline trip event captured on a mobile/edge device for batch synchronization")
@Data
public class OfflineEventRequest {

    public OfflineEventRequest() {
    }

    @Schema(
            description = "* [REQUIRED] Unique client-generated idempotency key for this event (max 100 chars). Reusing the same key for a different trip triggers a 409 Conflict.",
            example = "evt-dev01-20261015-0001",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 100
    )
    @NotBlank
    @Size(max = 100)
    private String clientTransactionId;

    @Schema(
            description = "* [REQUIRED] UUID of the trip this offline event belongs to",
            example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID tripId;

    @Schema(
            description = "* [REQUIRED] Event type identifier (max 50 chars)",
            example = "HAUL_STARTED",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 50
    )
    @NotBlank
    @Size(max = 50)
    private String eventType;

    @Schema(
            description = "* [REQUIRED] Timestamp when the event occurred offline on the device (ISO-8601 date-time)",
            example = "2026-10-15T08:45:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime eventAt;

    @Schema(
            description = "[OPTIONAL] UUID of the user who triggered the event on the device",
            example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID actorUserId;

    @Schema(
            description = "[OPTIONAL] Arbitrary JSON key-value metadata associated with the event",
            example = "{\"haulNo\":\"HAUL-002\",\"latitude\":9.9412,\"longitude\":76.1189,\"notes\":\"Net deployed\"}",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private Map<String, Object> payload;
}