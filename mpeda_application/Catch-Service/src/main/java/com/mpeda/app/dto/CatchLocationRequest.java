package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Lat/long record submitted with a catch. capturedAt defaults to caughtAt, then to now. */
@Schema(description = "GPS coordinate payload associated with a catch record.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchLocationRequest {

    @Schema(
            description = "* [REQUIRED] GPS latitude in decimal degrees (-90 to 90)",
            example = "9.9312328",
            minimum = "-90",
            maximum = "90",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "* [REQUIRED] GPS longitude in decimal degrees (-180 to 180)",
            example = "76.2673041",
            minimum = "-180",
            maximum = "180",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    @Schema(
            description = "[OPTIONAL] Timestamp when coordinates were captured (defaults to caughtAt, then current UTC time)",
            example = "2026-04-15T06:30:00Z",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private OffsetDateTime capturedAt;
}