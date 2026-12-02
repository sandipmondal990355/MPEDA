package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(description = "Standardized API error response envelope returned on validation, security, or runtime failures.")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        @Schema(description = "UTC timestamp when the error occurred.", example = "2026-04-15T10:15:30.123Z")
        OffsetDateTime timestamp,
        @Schema(description = "HTTP status code.", example = "400")
        int status,
        @Schema(description = "HTTP status reason phrase.", example = "Bad Request")
        String error,
        @Schema(description = "Human-readable error summary message.", example = "Validation failed")
        String message,
        @Schema(description = "Request URI path that triggered the error.", example = "/api/v1/audit/events")
        String path,
        @ArraySchema(
                arraySchema = @Schema(description = "Optional list of field-level validation error details (omitted when null).", example = "[\"action: must not be blank\"]", nullable = true),
                schema = @Schema(description = "Field-level validation error detail", example = "action: must not be blank")
        )
        List<String> details) {
}
