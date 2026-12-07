package com.mpeda.app.dto.catchlot;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Request item to generate a species-wise catch lot from the Actual Weight page.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCatchLotRequest {

    @Schema(
            description = "* [REQUIRED] UUID of the fishing vessel",
            example = "33333333-3333-3333-3333-333333333333",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "vesselId is required")
    private UUID vesselId;

    @Schema(
            description = "[OPTIONAL] Additional vessel metadata; enriched automatically from vessel_trip DB when omitted",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private Map<String, Object> vesselData;

    @Schema(
            description = "* [REQUIRED] UUID of the fishing trip",
            example = "94db4b53-628e-4340-bcd4-c028b053daef",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "tripId is required")
    private UUID tripId;

    @Schema(
            description = "[OPTIONAL] Additional trip metadata; enriched automatically from vessel_trip DB when omitted",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private Map<String, Object> tripData;

    @Schema(
            description = "* [REQUIRED] UUID of the marine species",
            example = "9026192c-c6ad-4164-a952-37ceede32032",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "speciesId is required")
    private UUID speciesId;

    @Schema(
            description = "* [REQUIRED] Lot quantity for this species (must be > 0)",
            example = "824.500",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Schema(
            description = "[OPTIONAL] Measurement unit (defaults to KG)",
            example = "KG",
            defaultValue = "KG",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 20)
    private String unit;

    @Schema(
            description = "* [REQUIRED] UUID of the buyer (AGENT or EXPORTER)",
            example = "11111111-1111-1111-1111-111111111111",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "buyerId is required")
    private UUID buyerId;

    @Schema(
            description = "* [REQUIRED] UUID of the seller (vessel operator / captain)",
            example = "22222222-2222-2222-2222-222222222222",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "sellerId is required")
    private UUID sellerId;

    @Schema(
            description = "[OPTIONAL] Vessel owner name or ID (enriched from vessel_trip DB when omitted)",
            example = "R. Menon",
            maxLength = 255,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 255)
    private String vesselOwner;

    @Schema(
            description = "[OPTIONAL] Lot date/timestamp (defaults to current UTC timestamp if omitted)",
            example = "2026-12-07T12:00:00Z",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private OffsetDateTime date;

    @Schema(
            description = "[OPTIONAL] Custom unique lot number (auto-generated if omitted)",
            example = "CLOT-20261207-A1B2C3D4",
            maxLength = 80,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 80)
    private String lotNo;
}
