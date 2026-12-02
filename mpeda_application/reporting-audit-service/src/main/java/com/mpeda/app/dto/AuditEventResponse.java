package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Recorded immutable audit event representation.")
public record AuditEventResponse(
        @Schema(description = "Unique identifier of the stored audit event.", example = "8b9c0d1e-2f3a-4b5c-6d7e-8f9a0b1c2d3e")
        UUID id,
        @Schema(description = "UTC timestamp when the audit event was recorded.", example = "2026-04-15T10:15:30.123Z")
        OffsetDateTime eventTime,
        @Schema(description = "Identity-service UUID of the actor who performed the action (null for system actors).", nullable = true, example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
        UUID actorUserId,
        @Schema(description = "Normalized uppercase actor type (e.g., VESSEL_OPERATOR, MPEDA_OFFICER, SYSTEM).", example = "VESSEL_OPERATOR")
        String actorType,
        @Schema(description = "Normalized uppercase action name.", example = "CATCH_RECORDED")
        String action,
        @Schema(description = "Normalized uppercase domain entity type.", example = "CATCH")
        String entityType,
        @Schema(description = "UUID of the affected domain entity.", example = "f47ac10b-58cc-4372-a567-0e02b2c3d479")
        UUID entityId,
        @Schema(description = "Raw JSON snapshot of entity state before the action (null if not supplied).", nullable = true, example = "{\"status\":\"DRAFT\"}")
        @JsonRawValue String beforeData,
        @Schema(description = "Raw JSON snapshot of entity state after the action (null if not supplied).", nullable = true, example = "{\"status\":\"RECORDED\",\"quantity\":1250}")
        @JsonRawValue String afterData,
        @Schema(description = "Optional correlation / idempotency key associated with the event.", nullable = true, example = "corr-2026-04-15-00042")
        String correlationId,
        @Schema(description = "Normalized originating IPv4 or IPv6 address.", nullable = true, example = "192.168.1.45")
        String ipAddress) {
}
