package com.mpeda.app.dto.lot;

import com.mpeda.app.dto.CatchQuantityRequest;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload to create a commercial seafood lot from a landing's available catch stock.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateLotRequest {
    @Schema(
            description = "* [REQUIRED] UUID of the source landing (cannot be in REJECTED status)",
            example = "99999999-9999-9999-9999-999999999999",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID landingId;

    @Schema(
            description = "* [REQUIRED] Unique commercial lot number (max 80 chars). Also serves as idempotency key when landingId, quantity, and unit match.",
            example = "LOT-KOC-20260416-001",
            maxLength = 80,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 80)
    private String lotNo;

    @Schema(
            description = "* [REQUIRED] Total lot quantity (minimum 0.001, up to 11 integer digits and 3 fractional digits)",
            example = "200.000",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Schema(
            description = "[OPTIONAL] Measurement unit (defaults to KG when blank; normalized to uppercase; max 20 chars)",
            example = "KG",
            defaultValue = "KG",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 20)
    private String unit;

    /** Optional. When omitted the lot is auto-allocated from the landing, oldest catch first. */
    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] Explicit catch allocations (max 100 items; sum of item quantities must equal lot quantity). When omitted/empty, stock is auto-allocated FIFO from the landing's oldest catch first.",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(implementation = CatchQuantityRequest.class)
    )
    @Size(max = 100)
    private List<@Valid CatchQuantityRequest> items;
}
