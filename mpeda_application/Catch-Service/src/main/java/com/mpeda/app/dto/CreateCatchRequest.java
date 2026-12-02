//package com.mpeda.app.dto;
//
//import jakarta.validation.Valid;
//import jakarta.validation.constraints.*;
//import lombok.AllArgsConstructor;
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
//@NoArgsConstructor
//@AllArgsConstructor
//public class CreateCatchRequest {
//
//    @NotNull
//    private UUID tripId;
//
//    /** One haul per catch, shared by all species rows. */
//    private UUID haulId;
//
//    private LocalDate catchDate;
//
//    @Min(1)
//    private Integer totalBox;
//
//    @DecimalMin("0.001")
//    @Digits(integer = 11, fraction = 3)
//    private BigDecimal estimatedBoxWeight;
//
//    @Size(max = 100)
//    private String presentation;
//
//    @Size(max = 50)
//    private String fishingAreaCode;
//
//    private OffsetDateTime caughtAt;
//
//    /** IDs of fishing gears selected from the gear master. */
//    private List<UUID> fishingGear;
//
//    /** Offline idempotency key for the whole request (optional). */
//    @Size(max = 60)
//    private String clientTransactionId;
//
//    @NotNull
//    @DecimalMin("-90") @DecimalMax("90")
//    private BigDecimal latitude;
//
//    @NotNull
//    @DecimalMin("-180") @DecimalMax("180")
//    private BigDecimal longitude;
//
//    @NotEmpty
//    @Size(max = 50)
//    private List<@Valid CatchItemRequest> items;
//}

package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload to record one or more species catch entries for a fishing trip.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateCatchRequest {

    @Schema(
            description = "* [REQUIRED] UUID of the fishing trip",
            example = "11111111-1111-1111-1111-111111111111",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID tripId;

    @Schema(
            description = "[OPTIONAL] Date of the catch in ISO-8601 format (YYYY-MM-DD)",
            example = "2026-04-15",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private LocalDate catchDate;

    /** Offline idempotency key for the whole request (optional). */
    @Schema(
            description = "[CONDITIONAL] Client-generated idempotency key (max 60 chars). Ignored on POST /api/v1/catches; * [REQUIRED] for every record inside POST /api/v1/catches/offline-sync.",
            example = "TXN-TAB01-20260415-001",
            maxLength = 60,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 60)
    private String clientTransactionId;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "* [REQUIRED] List of species catch items (1 to 50 items; each speciesId + haulId combination must be unique within the request)",
                    requiredMode = Schema.RequiredMode.REQUIRED
            ),
            schema = @Schema(implementation = CatchItemRequest.class)
    )
    @NotEmpty
    @Size(max = 50)
    private List<@Valid CatchItemRequest> items;
}