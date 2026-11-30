package com.mpeda.app.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

/**
 * correlationId doubles as the idempotency key: re-sending the same correlationId + action + entityType + entityId
 * returns the originally stored event instead of creating a duplicate.
 */
public record RecordAuditEventRequest(
        @NotNull @Valid AuditActor actor,
        @NotBlank @Size(max = 80) String action,
        @NotBlank @Size(max = 60) String entityType,
        @NotNull UUID entityId,
        Map<String, Object> beforeData,
        Map<String, Object> afterData,
        @Size(max = 100) String correlationId,
        @Size(max = 45) String ipAddress) {
}
