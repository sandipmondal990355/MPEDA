package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(description = "Standardized error response payload")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        @Schema(description = "Timestamp when the error occurred", example = "2026-05-01T09:15:00Z")
        OffsetDateTime timestamp,

        @Schema(description = "HTTP status code", example = "400")
        int status,

        @Schema(description = "HTTP status reason phrase", example = "Bad Request")
        String error,

        @Schema(description = "Human-readable error summary message", example = "Validation failed")
        String message,

        @Schema(description = "Request URI path that caused the error", example = "/api/v1/shipments")
        String path,

        @ArraySchema(
                schema = @Schema(description = "Field-level validation error detail", example = "plannedAt: must not be null"),
                arraySchema = @Schema(description = "Optional list of field-level validation error details", example = "[\"plannedAt: must not be null\"]")
        )
        List<String> details) {
}

//testing push
