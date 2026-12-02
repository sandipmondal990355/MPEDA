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

@Schema(description = "Request payload to record a GPS coordinate ping for an existing fishing haul")
@Data
public class GpsPointRequest {

    public GpsPointRequest() {
    }

    @Schema(
            description = "* [REQUIRED] GPS latitude in decimal degrees (between -90 and 90)",
            example = "9.931233",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "-90",
            maximum = "90"
    )
    @NotNull
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "* [REQUIRED] GPS longitude in decimal degrees (between -180 and 180)",
            example = "76.267304",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "-180",
            maximum = "180"
    )
    @NotNull
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    @Schema(
            description = "* [REQUIRED] Timestamp when the GPS reading was captured (ISO-8601 date-time)",
            example = "2026-10-15T07:15:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime capturedAt;

    @Schema(
            description = "[OPTIONAL] Estimated horizontal GPS accuracy in meters (must be >= 0)",
            example = "4.50",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            minimum = "0"
    )
    @DecimalMin("0")
    private BigDecimal accuracyMeters;
}