//package com.mpeda.app.dto;
//
//import com.mpeda.app.enums.CatchStatus;
//import lombok.AllArgsConstructor;
//import lombok.Builder;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.OffsetDateTime;
//import java.util.List;
//import java.util.UUID;
//
//@Data
//@Builder
//@NoArgsConstructor
//@AllArgsConstructor
//public class CatchResponse {
//
//    private UUID id;
//    private String catchNo;
//    private UUID tripId;
//    private UUID haulId;
//    private UUID speciesId;
//    private BigDecimal quantity;
//    private String unit;
//    private Integer totalBox;
//    private BigDecimal estimatedBoxWeight;
//    private String presentation;
//    private String fishingAreaCode;
//    private LocalDate catchDate;
//    private OffsetDateTime caughtAt;
//    private List<UUID> fishingGear;
//    private CatchStatus status;
//    private String clientTransactionId;
//    private OffsetDateTime createdAt;
//
//    /** Catch location. Filled by create/get/submit, null in search results. */
//    private BigDecimal latitude;
//    private BigDecimal longitude;
//}

package com.mpeda.app.dto;

import com.mpeda.app.enums.CatchStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Catch record response containing species catch details, box metadata, fishing gears, GPS coordinates, and lifecycle status.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatchResponse {

    @Schema(description = "Unique catch record UUID", example = "55555555-5555-5555-5555-555555555555")
    private UUID id;

    @Schema(description = "System-generated unique catch number", example = "CAT-20260415-A1B2C3")
    private String catchNo;

    @Schema(description = "UUID of the associated fishing trip", example = "11111111-1111-1111-1111-111111111111")
    private UUID tripId;

    @Schema(description = "UUID of the fishing haul (if provided)", example = "33333333-3333-3333-3333-333333333333")
    private UUID haulId;

    @Schema(description = "UUID of the caught marine species", example = "22222222-2222-2222-2222-222222222222")
    private UUID speciesId;

    @Schema(description = "Resolved species common/display name from master data", example = "Yellowfin Tuna")
    private String speciesName;

    @Schema(description = "Caught quantity (scaled to 3 decimal places)", example = "250.500")
    private BigDecimal quantity;

    @Schema(description = "Remaining available quantity for procurement (KG) — from latest *_RESERVED or *_CONFIRMED procurement for (catchId, tripId, speciesId), or catch quantity if none exists", example = "175.500")
    private BigDecimal availableQuantity;

    @Schema(description = "Normalized measurement unit", example = "KG")
    private String unit;

    @Schema(description = "Total number of boxes/crates", example = "10")
    private Integer totalBox;

    @Schema(description = "Estimated average weight per box", example = "25.050")
    private BigDecimal estimatedBoxWeight;

    @Schema(description = "Fish presentation form", example = "WHOLE")
    private String presentation;

    @Schema(description = "FAO or MPEDA fishing area code", example = "FAO-51")
    private String fishingAreaCode;

    @Schema(description = "Date of the catch", example = "2026-04-15")
    private LocalDate catchDate;

    @Schema(description = "Timestamp when the catch was recorded at sea", example = "2026-04-15T06:30:00Z")
    private OffsetDateTime caughtAt;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "List of fishing gear UUIDs used for this catch",
                    example = "[\"44444444-4444-4444-4444-444444444444\"]"
            ),
            schema = @Schema(
                    description = "Fishing gear UUID",
                    example = "44444444-4444-4444-4444-444444444444"
            )
    )
    private List<UUID> fishingGear;

    @Schema(
            description = "Current lifecycle status of the catch (DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED)",
            example = "SUBMITTED",
            implementation = CatchStatus.class
    )
    private CatchStatus status;

    @Schema(description = "Composite offline idempotency key (populated only during offline sync)", example = "TXN-TAB01-20260415-001:22222222-2222-2222-2222-222222222222:33333333-3333-3333-3333-333333333333")
    private String clientTransactionId;

    @Schema(description = "Timestamp when the catch record was created", example = "2026-04-15T06:35:00Z")
    private OffsetDateTime createdAt;

    @Schema(description = "GPS latitude in decimal degrees", example = "9.9312328")
    private BigDecimal latitude;

    @Schema(description = "GPS longitude in decimal degrees", example = "76.2673041")
    private BigDecimal longitude;
}