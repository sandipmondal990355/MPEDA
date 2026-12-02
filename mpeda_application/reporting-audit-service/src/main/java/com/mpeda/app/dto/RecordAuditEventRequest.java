package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Request payload to record an immutable audit event. correlationId acts as an idempotency key: re-sending the same correlationId + action + entityType + entityId returns the originally stored event (HTTP 200) instead of creating a duplicate (HTTP 201).")
public record RecordAuditEventRequest(
        @Schema(
                description = "* [REQUIRED] Actor details identifying who performed the action.",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull @Valid AuditActor actor,
        @Schema(
                description = "* [REQUIRED] Action performed (max 80 characters, normalized to uppercase on storage). Examples: CREATE, UPDATE, SUBMIT, APPROVE, REJECT, CATCH_RECORDED.",
                requiredMode = Schema.RequiredMode.REQUIRED,
                maxLength = 80,
                example = "CATCH_RECORDED"
        )
        @NotBlank @Size(max = 80) String action,
        @Schema(
                description = "* [REQUIRED] Domain entity type affected (max 60 characters, normalized to uppercase on storage). Examples: CATCH, LOT, PROCUREMENT, SHIPMENT, MPEDA_SUBMISSION.",
                requiredMode = Schema.RequiredMode.REQUIRED,
                maxLength = 60,
                example = "CATCH"
        )
        @NotBlank @Size(max = 60) String entityType,
        @Schema(
                description = "* [REQUIRED] UUID of the affected domain entity.",
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "f47ac10b-58cc-4372-a567-0e02b2c3d479"
        )
        @NotNull UUID entityId,
        @Schema(
                description = "[OPTIONAL] JSON object snapshot of entity state prior to the action (typically null for creation events).",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                nullable = true,
                example = "{\"status\":\"DRAFT\",\"quantity\":1200}"
        )
        Map<String, Object> beforeData,
        @Schema(
                description = "[OPTIONAL] JSON object snapshot of entity state after the action.",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                nullable = true,
                example = "{\"status\":\"RECORDED\",\"quantity\":1250,\"unit\":\"KG\"}"
        )
        Map<String, Object> afterData,
        @Schema(
                description = "[OPTIONAL] Idempotency and distributed tracing key (max 100 characters). When provided, duplicate submissions sharing (correlationId, action, entityType, entityId) return HTTP 200 with the original event.",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                nullable = true,
                maxLength = 100,
                example = "corr-2026-04-15-00042"
        )
        @Size(max = 100) String correlationId,
        @Schema(
                description = "[OPTIONAL] Originating client IPv4 or IPv6 address (max 45 characters). Validated if supplied; defaults to the HTTP caller's remote IP when omitted.",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                nullable = true,
                maxLength = 45,
                example = "192.168.1.45"
        )
        @Size(max = 45) String ipAddress) {
}
