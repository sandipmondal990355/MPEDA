package com.mpeda.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Who performed the action. {@code id} is the identity-service user id (null for system/service actors). */
public record AuditActor(
        UUID id,
        @NotBlank @Size(max = 40) String type) {
}
