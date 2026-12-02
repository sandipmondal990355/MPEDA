package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload to partially update an existing catch record in DRAFT or SUBMITTED status. At least one updatable field must be provided.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCatchRequest {

    @Schema(
            description = "* [REQUIRED] UUID of the catch record to update",
            example = "55555555-5555-5555-5555-555555555555",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID catchId;

    @Schema(
            description = "[OPTIONAL] Updated marine species UUID",
            example = "22222222-2222-2222-2222-222222222222",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID speciesId;

    @Schema(
            description = "[OPTIONAL] Updated fishing haul UUID",
            example = "33333333-3333-3333-3333-333333333333",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID haulId;

    @Schema(
            description = "[OPTIONAL] Updated catch quantity (minimum 0.001, up to 11 integer digits and 3 fractional digits)",
            example = "275.000",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Schema(
            description = "[OPTIONAL] Updated measurement unit (normalized to uppercase; blank defaults to KG; max 20 chars)",
            example = "KG",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 20)
    private String unit;

    @Schema(
            description = "[OPTIONAL] Updated total box count (minimum 1)",
            example = "11",
            minimum = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Min(1)
    private Integer totalBox;

    @Schema(
            description = "[OPTIONAL] Updated estimated weight per box (minimum 0.001)",
            example = "25.000",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal estimatedBoxWeight;

    @Schema(
            description = "[OPTIONAL] Updated presentation form (pass blank string to clear; max 100 chars)",
            example = "GUTTED",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 100)
    private String presentation;

    @Schema(
            description = "[OPTIONAL] Updated fishing area code (pass blank string to clear; max 50 chars)",
            example = "FAO-51",
            maxLength = 50,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 50)
    private String fishingAreaCode;

    @Schema(
            description = "[OPTIONAL] Updated catch date (YYYY-MM-DD)",
            example = "2026-04-15",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private LocalDate catchDate;

    @Schema(
            description = "[OPTIONAL] Updated catch timestamp (ISO-8601 with offset)",
            example = "2026-04-15T07:00:00Z",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private OffsetDateTime caughtAt;

    /** Omit to keep existing, [] to clear. */
    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] Updated list of fishing gear UUIDs. Omit (null) to keep existing gears; pass empty array [] to clear.",
                    example = "[\"44444444-4444-4444-4444-444444444444\"]",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(
                    description = "Fishing gear UUID",
                    example = "44444444-4444-4444-4444-444444444444"
            )
    )
    private List<UUID> fishingGear;

    @Schema(
            description = "[CONDITIONAL] Updated GPS latitude (-90 to 90). Must be provided together with longitude.",
            example = "9.9400000",
            minimum = "-90",
            maximum = "90",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "[CONDITIONAL] Updated GPS longitude (-180 to 180). Must be provided together with latitude.",
            example = "76.2700000",
            minimum = "-180",
            maximum = "180",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
}