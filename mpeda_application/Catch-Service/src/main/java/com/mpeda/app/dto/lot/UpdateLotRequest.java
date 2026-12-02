package com.mpeda.app.dto.lot;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.enums.LotStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Request payload to update a lot's quantity/unit/items (only when CREATED) and/or transition status. At least one field must be provided.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLotRequest {
    @Schema(
            description = "[OPTIONAL] Updated total lot quantity (only allowed while lot is in CREATED status; minimum 0.001)",
            example = "220.000",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Schema(
            description = "[OPTIONAL] Updated measurement unit (only allowed while lot is in CREATED status; max 20 chars)",
            example = "KG",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 20)
    private String unit;

    /** CREATED -> AVAILABLE or CLOSED, AVAILABLE -> CLOSED. */
    @Schema(
            description = "[OPTIONAL] Target lot status transition. Allowed transitions: CREATED -> AVAILABLE or CLOSED; AVAILABLE -> CLOSED.",
            example = "AVAILABLE",
            implementation = LotStatus.class,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private LotStatus status;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] Replacement catch allocations (only allowed while lot is in CREATED status; max 100 items). Omit to auto-allocate FIFO when quantity/unit changes.",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(implementation = CatchQuantityRequest.class)
    )
    @Size(max = 100)
    private List<@Valid CatchQuantityRequest> items;
}
