package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Who performed the action. {@code id} is the identity-service user id (null for system/service actors). */
@Schema(description = "Actor who performed the audited action. For system or background service actors, id may be null.")
public record AuditActor(
        @Schema(
                description = "[OPTIONAL] Identity-service user UUID of the actor. Null for system or automated service actors.",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                nullable = true,
                example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef"
        )
        UUID id,
        @Schema(
                description = "* [REQUIRED] Stakeholder or system actor type (max 40 characters, normalized to uppercase on storage). Allowed stakeholder values: VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER (or SYSTEM for automated processes).",
                requiredMode = Schema.RequiredMode.REQUIRED,
                maxLength = 40,
                example = "VESSEL_OPERATOR"
        )
        @NotBlank @Size(max = 40) String type) {
}
