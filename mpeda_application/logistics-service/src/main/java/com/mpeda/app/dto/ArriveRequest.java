package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** All fields optional: arrivedAt defaults to "now"; latitude and longitude must be given together. */
@Schema(description = "Optional request payload when recording shipment arrival at destination plant; entire request body may be omitted. If coordinates are supplied, both latitude and longitude must be provided together.")
public record ArriveRequest(
        @Schema(description = "[OPTIONAL] Actual arrival timestamp in ISO-8601 format (defaults to current server time if omitted; must not be before dispatchedAt)",
                example = "2026-05-01T14:45:00Z",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        OffsetDateTime arrivedAt,

        @Schema(description = "[CONDITIONAL] Arrival GPS latitude in decimal degrees (-90 to 90, up to 7 decimal places). Must be provided together with longitude.",
                example = "9.9674120",
                minimum = "-90",
                maximum = "90",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 7) BigDecimal latitude,

        @Schema(description = "[CONDITIONAL] Arrival GPS longitude in decimal degrees (-180 to 180, up to 7 decimal places). Must be provided together with latitude.",
                example = "76.2451090",
                minimum = "-180",
                maximum = "180",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 7) BigDecimal longitude) {
}
  // Hello