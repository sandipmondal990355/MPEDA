package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** All fields optional: dispatchedAt defaults to "now"; latitude and longitude must be given together. */
@Schema(description = "Optional request payload when dispatching a shipment; entire request body may be omitted. If coordinates are supplied, both latitude and longitude must be provided together.")
public record DispatchRequest(
        @Schema(description = "[OPTIONAL] Actual dispatch timestamp in ISO-8601 format (defaults to current server time if omitted)",
                example = "2026-05-01T09:15:00Z",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        OffsetDateTime dispatchedAt,

        @Schema(description = "[CONDITIONAL] Dispatch GPS latitude in decimal degrees (-90 to 90, up to 7 decimal places). Must be provided together with longitude.",
                example = "9.9312328",
                minimum = "-90",
                maximum = "90",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 7) BigDecimal latitude,

        @Schema(description = "[CONDITIONAL] Dispatch GPS longitude in decimal degrees (-180 to 180, up to 7 decimal places). Must be provided together with latitude.",
                example = "76.2673041",
                minimum = "-180",
                maximum = "180",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 7) BigDecimal longitude) {
}
