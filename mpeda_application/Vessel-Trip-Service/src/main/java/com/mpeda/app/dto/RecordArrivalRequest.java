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
import java.util.UUID;

@Schema(description = "Request payload to record vessel arrival at port and transition an ACTIVE trip to ARRIVED")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecordArrivalRequest {
    @Schema(
            description = "* [REQUIRED] Timestamp of arrival at port (ISO-8601 date-time; must not be before departureAt)",
            example = "2026-10-16T14:30:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime arrivalAt;

    @Schema(
            description = "* [REQUIRED] Arrival GPS latitude in decimal degrees (-90 to 90)",
            example = "9.967120",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "-90",
            maximum = "90"
    )
    @NotNull @DecimalMin("-90")  @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "* [REQUIRED] Arrival GPS longitude in decimal degrees (-180 to 180)",
            example = "76.245680",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "-180",
            maximum = "180"
    )
    @NotNull @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
}