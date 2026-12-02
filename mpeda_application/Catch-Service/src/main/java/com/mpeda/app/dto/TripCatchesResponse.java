package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Aggregated catch summary and species breakdown for a specific fishing trip.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripCatchesResponse {

    @Schema(description = "UUID of the fishing trip", example = "11111111-1111-1111-1111-111111111111")
    private UUID tripId;

    @Schema(description = "Total number of matching catch records for the trip", example = "5")
    private int totalRecords;

    @Schema(description = "Sum of caught quantities across matching records (scaled to 3 decimal places)", example = "1250.750")
    private BigDecimal totalQuantity;

    @ArraySchema(
            arraySchema = @Schema(description = "Detailed list of matching species catch records"),
            schema = @Schema(implementation = CatchResponse.class)
    )
    private List<CatchResponse> speciesDetails;
}
