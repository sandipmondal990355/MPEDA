package com.mpeda.app.dto.procurement;

import com.fasterxml.jackson.annotation.JsonInclude;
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

@Schema(description = "Single catch lot item for an agent on a given day, enriched with vessel, trip, seller, species, and catch details.")
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class AgentDailyLotItemResponse {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Procurement record UUID")
    private UUID procurementId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Logistics record UUID (populated for logistic items)")
    private UUID logisticId;

    @Schema(description = "Generated lot identifier", example = "LOT-20261209-A1B2C3D4")
    private String lotId;

    @Schema(description = "Agent (buyer) UUID")
    private UUID agentId;

    @Schema(description = "Enriched agent (buyer) details from identity service")
    private Map<String, Object> agent;

    @Schema(description = "Fishing vessel UUID")
    private UUID vesselId;

    @Schema(description = "Enriched vessel details from master data")
    private Map<String, Object> vessel;

    @Schema(description = "Fishing trip UUID")
    private UUID tripId;

    @Schema(description = "Enriched trip details from vessel-trip service")
    private Map<String, Object> trip;

    @Schema(description = "Species UUID")
    private UUID speciesId;

    @Schema(description = "Resolved species name from master data", example = "Yellowfin Tuna")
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

    @Schema(description = "UUID of the stakeholder who approved/confirmed this procurement")
    private UUID approvedBy;

    @Schema(description = "Weight estimated by captain (KG)", example = "1000.000")
    private BigDecimal estimatedWeightByCaptain;

    @Schema(description = "Actual weighed quantity (KG)", example = "824.500")
    private BigDecimal actualWeight;

    @Schema(description = "Weight variance (KG)", example = "-175.500")
    private BigDecimal variance;

    @Schema(description = "Remaining available quantity (KG)", example = "175.500")
    private BigDecimal availableQuantity;

    @ArraySchema(arraySchema = @Schema(description = "Variance reasons"))
    private List<String> reasons;

    @Schema(description = "Additional comment")
    private String comment;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Procurement status (never CANCELLED)", example = "AGENT_RESERVED")
    private String status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Latest transportation status from logistics table (ASSIGNED, RECEIVED, CANCELED, or NOT_ASSIGNED)", example = "ASSIGNED")
    private String transportationStatus;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Exporter UUID from logistics table")
    private UUID exporterId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Exporter name from logistics table")
    private String exporterName;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Exporter mobile number from logistics table")
    private String mobileNumber;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Vehicle UUID from logistics table")
    private UUID vehicleId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Vehicle registration number from logistics table")
    private String registrationNumber;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Vehicle details from logistics table")
    private String vehicleDetails;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Processing plant UUID from logistics table")
    private UUID plantId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Processing plant address from logistics table")
    private String plantAddress;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @ArraySchema(arraySchema = @Schema(description = "Lot IDs in the logistics record"))
    private List<String> logisticsLots;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Assigned timestamp from logistics table")
    private OffsetDateTime assignedAt;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Received timestamp from logistics table")
    private OffsetDateTime receivedAt;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Remarks from logistics table")
    private String remarks;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Creation timestamp from logistics table")
    private OffsetDateTime logisticsCreatedAt;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Last update timestamp from logistics table")
    private OffsetDateTime logisticsUpdatedAt;

    @Schema(description = "True when actively locked under *_RESERVED hold")
    private boolean locked;

    @Schema(description = "Confirmation timestamp")
    private OffsetDateTime confirmedAt;

    @Schema(description = "Creation timestamp")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;
}
