package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Single generated catch lot item with enriched seller, species, and catch details.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatchLotItemResponse {

    @Schema(description = "Procurement record UUID")
    private UUID procurementId;

    @Schema(description = "Generated lot identifier", example = "LOT-20261208-A1B2C3D4")
    private String lotId;

    @Schema(description = "Species UUID")
    private UUID speciesId;

    @Schema(description = "Resolved species name from master data", example = "Indian mackerel")
    private String speciesName;

    @Schema(description = "Source catch record UUID")
    private UUID catchId;

    @Schema(description = "Enriched catch record details")
    private Map<String, Object> catchRecord;

    @Schema(description = "Seller UUID")
    private UUID sellerId;

    @Schema(description = "Enriched seller details from identity service")
    private Map<String, Object> seller;

    @Schema(description = "Optional captain UUID")
    private UUID captainId;

    @Schema(description = "Enriched captain details from identity service")
    private Map<String, Object> captain;

    @Schema(description = "UUID of the stakeholder who approved/confirmed this procurement")
    private UUID approvedBy;

    @Schema(description = "Weight estimated by captain (KG)", example = "250.000")
    private BigDecimal estimatedWeightByCaptain;

    @Schema(description = "Actual weighed quantity (KG)", example = "240.000")
    private BigDecimal actualWeight;

    @Schema(description = "Weight variance (KG)", example = "-10.000")
    private BigDecimal variance;

    @Schema(description = "Remaining available quantity (KG)", example = "10.000")
    private BigDecimal availableQuantity;

    @ArraySchema(arraySchema = @Schema(description = "Variance reasons"))
    private List<String> reasons;

    @Schema(description = "Additional comment")
    private String comment;

    @Schema(description = "Procurement status", example = "AGENT_RESERVED")
    private String status;

    @Schema(description = "True when actively locked under *_RESERVED hold")
    private boolean locked;

    @Schema(description = "Confirmation timestamp")
    private OffsetDateTime confirmedAt;

    @Schema(description = "Creation timestamp")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;
}
