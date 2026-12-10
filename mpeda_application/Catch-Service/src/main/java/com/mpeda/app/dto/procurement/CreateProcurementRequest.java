package com.mpeda.app.dto.procurement;

import com.mpeda.app.enums.ProcurementStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload to record catch weight variance and create a procurement entry (locks catch data for 30 minutes while *_RESERVED).")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProcurementRequest {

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
            description = "[OPTIONAL] UUID of the captain (if assigned/applicable)",
            example = "44444444-4444-4444-4444-444444444444",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID captainId;

    @Schema(
            description = "* [REQUIRED] UUID of the marine species",
            example = "9026192c-c6ad-4164-a952-37ceede32032",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "speciesId is required")
    private UUID speciesId;

    @Schema(
            description = "* [REQUIRED] UUID of the fishing vessel",
            example = "33333333-3333-3333-3333-333333333333",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "vesselId is required")
    private UUID vesselId;

    @Schema(
            description = "* [REQUIRED] UUID of the fishing trip",
            example = "94db4b53-628e-4340-bcd4-c028b053daef",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "tripId is required")
    private UUID tripId;

    @Schema(
            description = "* [REQUIRED] UUID of the catch record from catch_records",
            example = "d68f25c6-db81-4c23-85c2-505021a25863",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "catchId is required")
    private UUID catchId;

    @Schema(
            description = "[OPTIONAL] Estimated weight declared by captain (defaults to catch record quantity if omitted)",
            example = "1000.000",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin(value = "0.001", message = "estimatedWeightByCaptain must be greater than 0")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal estimatedWeightByCaptain;

    @Schema(
            description = "* [REQUIRED] Actual weighed/procured weight in KG",
            example = "824.500",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "actualWeight is required")
    @DecimalMin(value = "0.001", message = "actualWeight must be greater than 0")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal actualWeight;

    @Schema(
            description = "[OPTIONAL] Remaining available quantity in KG (auto-calculated from catch quantity minus procured weight if omitted)",
            example = "175.500",
            minimum = "0.000",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin(value = "0.000", message = "availableQuantity must be >= 0")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal availableQuantity;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] List of variance reasons",
                    example = "[\"Moisture / ice loss\", \"Sorting trim\"]",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(description = "Variance reason", example = "Moisture / ice loss")
    )
    @Size(max = 50)
    private List<@NotBlank @Size(max = 500) String> reasons;

    @Schema(
            description = "[OPTIONAL] Additional comment on the weighing/variance",
            example = "Verified at harbour weighing station 2",
            maxLength = 2000,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 2000)
    private String comment;

    @Schema(
            description = "[OPTIONAL] Initial procurement status. When omitted or RESERVED/*_RESERVED, resolves dynamically to <ROLE>_RESERVED from the JWT 'role' claim (e.g., AGENT_RESERVED) and locks the catch for 30 minutes; when CONFIRMED/*_CONFIRMED, resolves to <ROLE>_CONFIRMED without a lock.",
            example = "RESERVED",
            defaultValue = "RESERVED",
            implementation = ProcurementStatus.class,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private String status;
}
