package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Aggregated procurement and variance summary for a specific vessel and trip.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VesselTripProcurementsResponse {

    @Schema(description = "UUID of the fishing vessel", example = "33333333-3333-3333-3333-333333333333")
    private UUID vesselId;

    @Schema(description = "UUID of the fishing trip", example = "94db4b53-628e-4340-bcd4-c028b053daef")
    private UUID tripId;

    @Schema(description = "Total number of matching procurement records", example = "2")
    private int totalRecords;

    @Schema(description = "Sum of estimated weights declared by captain across records (KG)", example = "1050.000")
    private BigDecimal totalEstimatedWeight;

    @Schema(description = "Sum of actual weighed quantities across records (KG)", example = "1014.500")
    private BigDecimal totalActualWeight;

    @Schema(description = "Sum of weight variances across records (KG)", example = "-35.500")
    private BigDecimal totalVariance;

    @ArraySchema(
            arraySchema = @Schema(description = "Detailed list of matching procurement/variance records"),
            schema = @Schema(implementation = ProcurementResponse.class)
    )
    private List<ProcurementResponse> procurements;
}
