package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        OffsetDateTime eventTime,
        UUID actorUserId,
        String actorType,
        String action,
        String entityType,
        UUID entityId,
        @JsonRawValue String beforeData,
        @JsonRawValue String afterData,
        String correlationId,
        String ipAddress) {
}
