package com.mpeda.app.dto.catchlot;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "List of catch lots for a given fishing trip.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripCatchLotsResponse {

    @Schema(description = "Fishing trip UUID", example = "94db4b53-628e-4340-bcd4-c028b053daef")
    private UUID tripId;

    @Schema(description = "Optional agent / buyer UUID filter applied", example = "11111111-1111-1111-1111-111111111111")
    private UUID agentId;

    @Schema(description = "Total number of catch lots for the trip", example = "3")
    private int totalLots;

    @Schema(description = "Sum of quantities across all lots for the trip", example = "1824.500")
    private BigDecimal totalQuantity;

    @ArraySchema(
            arraySchema = @Schema(description = "Species-wise catch lot records"),
            schema = @Schema(implementation = CatchLotResponse.class)
    )
    private List<CatchLotResponse> lots;
}
