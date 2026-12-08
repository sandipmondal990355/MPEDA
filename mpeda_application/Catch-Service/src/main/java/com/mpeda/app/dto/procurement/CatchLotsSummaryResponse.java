package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Enriched species-wise catch lots summary for the Select Catch LOT's screen.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatchLotsSummaryResponse {

    @Schema(description = "UUID of the fishing vessel", example = "5cf8918a-a6dc-4a8d-872a-df9f8fea9cf8")
    private UUID vesselId;

    @Schema(description = "Enriched vessel details from master data")
    private Map<String, Object> vessel;

    @Schema(description = "UUID of the fishing trip", example = "07a54759-20de-4eae-a971-0da374885bca")
    private UUID tripId;

    @Schema(description = "Enriched trip details from vessel-trip service")
    private Map<String, Object> trip;

    @Schema(description = "UUID of the buyer (agent)", example = "683f4bff-18e4-4ca0-920b-5bf3250df29c")
    private UUID buyerId;

    @Schema(description = "Enriched buyer details from identity service")
    private Map<String, Object> buyer;

    @Schema(description = "Total number of generated lots", example = "3")
    private int totalLots;

    @Schema(description = "Sum of actualWeight across all lots (KG)", example = "702.000")
    private BigDecimal totalActualWeight;

    @ArraySchema(
            arraySchema = @Schema(description = "List of generated catch lots with enriched seller, species, and catch details"),
            schema = @Schema(implementation = CatchLotItemResponse.class)
    )
    private List<CatchLotItemResponse> lots;
}
