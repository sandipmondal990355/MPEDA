package com.mpeda.app.dto.procurement;

import com.mpeda.app.enums.ProcurementStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Procurement and weight variance record with 30-minute reservation lock metadata.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcurementResponse {

    @Schema(description = "Unique procurement UUID", example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private UUID id;

    @Schema(description = "UUID of the buyer (AGENT or EXPORTER)", example = "11111111-1111-1111-1111-111111111111")
    private UUID buyerId;

    @Schema(description = "UUID of the seller (vessel operator / captain)", example = "22222222-2222-2222-2222-222222222222")
    private UUID sellerId;

    @Schema(description = "UUID of the marine species", example = "9026192c-c6ad-4164-a952-37ceede32032")
    private UUID speciesId;

    @Schema(description = "Resolved species name from master data", example = "Yellowfin Tuna")
    private String speciesName;

    @Schema(description = "UUID of the fishing vessel", example = "33333333-3333-3333-3333-333333333333")
    private UUID vesselId;

    @Schema(description = "UUID of the fishing trip", example = "94db4b53-628e-4340-bcd4-c028b053daef")
    private UUID tripId;

    @Schema(description = "UUID of the source catch record", example = "d68f25c6-db81-4c23-85c2-505021a25863")
    private UUID catchId;

    @Schema(description = "Weight estimated by captain (KG)", example = "1000.000")
    private BigDecimal estimatedWeightByCaptain;

    @Schema(description = "Actual weighed/procured weight (KG)", example = "824.500")
    private BigDecimal actualWeight;

    @Schema(description = "Calculated weight variance (actualWeight - estimatedWeightByCaptain)", example = "-175.500")
    private BigDecimal variance;

    @Schema(description = "Remaining available quantity (KG)", example = "175.500")
    private BigDecimal availableQuantity;

    @Schema(description = "Variance reason / remarks", example = "Moisture / ice loss")
    private String remarks;

    @Schema(description = "Additional comment", example = "Verified at harbour weighing station 2")
    private String comment;

    @ArraySchema(
            arraySchema = @Schema(description = "Supporting evidence photo URLs or document IDs"),
            schema = @Schema(description = "Document ID or photo reference", example = "doc-uuid-1")
    )
    private List<String> supportingEvidence;

    @Schema(description = "Procurement status (RESERVED, CONFIRMED, CANCELLED)", example = "RESERVED", implementation = ProcurementStatus.class)
    private ProcurementStatus status;

    @Schema(description = "True when catch data is actively locked under a 30-minute RESERVED hold", example = "true")
    private boolean locked;

    @Schema(description = "Timestamp when the 30-minute reservation lock started", example = "2026-12-07T11:45:00Z")
    private OffsetDateTime lockedAt;

    @Schema(description = "Timestamp when the 30-minute reservation lock expires (null once CONFIRMED or CANCELLED)", example = "2026-12-07T12:15:00Z")
    private OffsetDateTime lockedUntil;

    @Schema(description = "Timestamp when the procurement was confirmed", example = "2026-12-07T11:55:00Z")
    private OffsetDateTime confirmedAt;

    @Schema(description = "Creation timestamp", example = "2026-12-07T11:45:00Z")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp", example = "2026-12-07T11:45:00Z")
    private OffsetDateTime updatedAt;
}
