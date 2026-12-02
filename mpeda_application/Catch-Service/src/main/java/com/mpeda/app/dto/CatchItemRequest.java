//package com.mpeda.app.dto;
//
//import jakarta.validation.constraints.*;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.math.BigDecimal;
//import java.util.UUID;
//
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//public class CatchItemRequest {
//
//    @NotNull
//    private UUID speciesId;
//
//    @NotNull
//    @DecimalMin("0.001")
//    @Digits(integer = 11, fraction = 3)
//    private BigDecimal quantity;
//
//    /** Defaults to KG when blank. */
//    @Size(max = 20)
//    private String unit;
//}


package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Individual species catch item with quantity, box metadata, fishing gear, and GPS coordinates.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchItemRequest {

    @Schema(
            description = "* [REQUIRED] UUID of the marine species from master data",
            example = "22222222-2222-2222-2222-222222222222",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID speciesId;

    @Schema(
            description = "* [REQUIRED] Caught quantity (minimum 0.001, up to 11 integer digits and 3 fractional digits)",
            example = "250.500",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    /** Defaults to KG when blank. */
    @Schema(
            description = "[OPTIONAL] Unit of measurement (defaults to KG when blank; normalized to uppercase, max 20 chars)",
            example = "KG",
            defaultValue = "KG",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 20)
    private String unit;

    @Schema(
            description = "[OPTIONAL] UUID of the fishing haul associated with this species catch",
            example = "33333333-3333-3333-3333-333333333333",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID haulId;

    @Schema(
            description = "[OPTIONAL] Total number of boxes/crates used for this catch item (minimum 1)",
            example = "10",
            minimum = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Min(1)
    private Integer totalBox;

    @Schema(
            description = "[OPTIONAL] Estimated average weight per box (minimum 0.001, up to 11 integer digits and 3 fractional digits)",
            example = "25.050",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal estimatedBoxWeight;

    @Schema(
            description = "[OPTIONAL] Fish presentation state (e.g., WHOLE, GUTTED, HEAD_ON, FILLET; max 100 chars)",
            example = "WHOLE",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 100)
    private String presentation;

    @Schema(
            description = "[OPTIONAL] Timestamp when the catch was hauled aboard (ISO-8601 with offset); also sets GPS capturedAt",
            example = "2026-04-15T06:30:00Z",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private OffsetDateTime caughtAt;

    @Schema(
            description = "[OPTIONAL] FAO or MPEDA fishing zone/area code (max 50 chars)",
            example = "FAO-51",
            maxLength = 50,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 50)
    private String fishingAreaCode;

    @Schema(
            description = "* [REQUIRED] Catch GPS latitude in decimal degrees (-90 to 90)",
            example = "9.9312328",
            minimum = "-90",
            maximum = "90",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "* [REQUIRED] Catch GPS longitude in decimal degrees (-180 to 180)",
            example = "76.2673041",
            minimum = "-180",
            maximum = "180",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    /** IDs of fishing gears selected from the gear master. */
    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] List of fishing gear UUIDs selected from the gear master",
                    example = "[\"44444444-4444-4444-4444-444444444444\"]",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(
                    description = "Fishing gear UUID",
                    example = "44444444-4444-4444-4444-444444444444"
            )
    )
    private List<UUID> fishingGear;
}