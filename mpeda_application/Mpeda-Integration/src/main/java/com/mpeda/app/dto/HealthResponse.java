package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Health status of configured external MPEDA integration endpoints")
public class HealthResponse {

    @Schema(description = "Overall integration availability status (UP when at least one active endpoint exists, otherwise DOWN)", example = "UP", allowableValues = {"UP", "DOWN"})
    private String status;

    @Schema(description = "Count of active MPEDA integration endpoints configured in the database", example = "1")
    private long activeEndpoints;

    @Schema(description = "Timestamp when the health check was evaluated", example = "2026-04-15T12:00:00Z")
    private OffsetDateTime checkedAt;

    @Schema(description = "Human-readable health summary message", example = "MPEDA integration endpoints available")
    private String message;
}