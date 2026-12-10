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

@Schema(description = "Detailed procurement lot lookup response by lotId, enriched with vessel, trip, buyer, seller, species, and catch record details.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LotDetailsResponse {

    @Schema(description = "Generated lot identifier", example = "LOT-20261208-A1B2C3D4")
    private String lotId;

    @Schema(description = "UUID of the fishing vessel", example = "5cf8918a-a6dc-4a8d-872a-df9f8fea9cf8")
    private UUID vesselId;

    @Schema(description = "Resolved vessel name from master data", example = "FV Sagar Jyoti")
    private String vesselName;

    @Schema(description = "Enriched vessel details from master data")
    private Map<String, Object> vessel;

    @Schema(description = "UUID of the fishing trip", example = "07a54759-20de-4eae-a971-0da374885bca")
    private UUID tripId;

    @Schema(description = "Resolved trip number from vessel-trip service", example = "TRP-20261204-620BD7")
    private String tripNo;

    @Schema(description = "Enriched trip details from vessel-trip service")
    private Map<String, Object> trip;

    @Schema(description = "UUID of the buyer (agent / exporter)", example = "683f4bff-18e4-4ca0-920b-5bf3250df29c")
    private UUID buyerId;

    @Schema(description = "Enriched buyer details from identity service")
    private Map<String, Object> buyer;

    @Schema(description = "UUID of the seller (vessel operator / captain)", example = "22222222-2222-2222-2222-222222222222")
    private UUID sellerId;

    @Schema(description = "Enriched seller details from identity service")
    private Map<String, Object> seller;

    @Schema(description = "Optional UUID of the captain", example = "44444444-4444-4444-4444-444444444444")
    private UUID captainId;

    @Schema(description = "Enriched captain details from identity service (empty when captainId is not set)")
    private Map<String, Object> captain;

    @Schema(description = "UUID of the stakeholder who approved/confirmed the procurement", example = "22222222-2222-2222-2222-222222222222")
    private UUID approvedBy;

    @Schema(description = "UUID of the marine species", example = "9026192c-c6ad-4164-a952-37ceede32032")
    private UUID speciesId;

    @Schema(description = "Resolved species name from master data", example = "Indian mackerel")
    private String speciesName;

    @Schema(description = "Enriched species details (FAO code, common name, scientific name, active) from master data")
    private Map<String, Object> species;

    @Schema(description = "Total number of procurement records in this lot", example = "1")
    private int totalRecords;

    @Schema(description = "Sum of estimated weights declared by captain across lot records (KG)", example = "250.000")
    private BigDecimal totalEstimatedWeight;

    @Schema(description = "Sum of actual weighed quantities across lot records (KG)", example = "240.000")
    private BigDecimal totalActualWeight;

    @Schema(description = "Sum of weight variances across lot records (KG)", example = "-10.000")
    private BigDecimal totalVariance;

    @Schema(description = "Sum of available quantities across lot records (KG)", example = "10.000")
    private BigDecimal totalAvailableQuantity;

    @ArraySchema(
            arraySchema = @Schema(description = "Procurement items belonging to this lotId with enriched seller, species, and catch details"),
            schema = @Schema(implementation = CatchLotItemResponse.class)
    )
    private List<CatchLotItemResponse> procurements;
}
