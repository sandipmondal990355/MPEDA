package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Standardized error response payload returned when a request fails")
public class ErrorResponse {

    @Schema(description = "Timestamp when the error occurred", example = "2026-04-15T10:20:00Z")
    private OffsetDateTime timestamp;

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Application error code (e.g., BAD_REQUEST, VALIDATION_FAILED, NOT_FOUND, CONFLICT, UNAUTHORIZED, ACCESS_DENIED, MPEDA_ERROR, INTERNAL_ERROR)", example = "VALIDATION_FAILED")
    private String code;

    @Schema(description = "Human-readable error summary", example = "Request validation failed")
    private String message;

    @Schema(description = "Request URI path where the error occurred", example = "/api/v1/submissions")
    private String path;

    @ArraySchema(
            arraySchema = @Schema(description = "Optional list of field-level validation or constraint violation details", example = "[\"entityType: must not be blank\"]"),
            schema = @Schema(description = "Field-level validation or constraint violation detail", example = "entityType: must not be blank")
    )
    private List<String> details;
}
