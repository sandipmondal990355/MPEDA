package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request payload to start a new ACTIVE fishing trip with departure port, captain, crew count, and GPS coordinates")
@Data @NoArgsConstructor @AllArgsConstructor
public class StartTripRequest {
    @Schema(
            description = "* [REQUIRED] UUID of the fishing vessel (from Master-Data-Service)",
            example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID vesselId;

    @Schema(
            description = "* [REQUIRED] UUID of the vessel master / captain user (from Identity-Service)",
            example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID masterUserId;

    @Schema(
            description = "* [REQUIRED] Full name of the vessel captain/skipper (max 150 chars)",
            example = "Ramesh Nair",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 150
    )
    @NotBlank @Size(max = 150)
    private String captainName;

    @Schema(
            description = "* [REQUIRED] UUID of the departure harbour/port (from Master-Data-Service)",
            example = "5d2e9a40-1c7b-4e8a-9f33-112233445566",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID departurePortId;

    @Schema(
            description = "* [REQUIRED] Actual departure timestamp (ISO-8601 date-time; used with vesselId and masterUserId for idempotent replay)",
            example = "2026-10-15T05:00:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime departureAt;

    @Schema(
            description = "* [REQUIRED] Local departure wall-clock time (HH:mm:ss)",
            type = "string",
            format = "time",
            example = "10:30:00",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private LocalTime departureTime;

    @Schema(
            description = "* [REQUIRED] Expected return timestamp (ISO-8601 date-time; must not be before departureAt)",
            example = "2026-10-17T18:00:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime expectedReturnAt;

    @Schema(
            description = "* [REQUIRED] Total crew members onboard including captain (1 to 500)",
            example = "8",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "1",
            maximum = "500"
    )
    @NotNull @Min(1) @Max(500)
    private Integer crewMemberSize;

    @Schema(
            description = "* [REQUIRED] Departure GPS latitude in decimal degrees (-90 to 90)",
            example = "9.967120",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "-90",
            maximum = "90"
    )
    @NotNull @DecimalMin("-90")  @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "* [REQUIRED] Departure GPS longitude in decimal degrees (-180 to 180)",
            example = "76.245680",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "-180",
            maximum = "180"
    )
    @NotNull @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
}