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
import java.util.UUID;

@Schema(description = "Archived cancellation entry from procurement_cancellations with full procurement snapshot.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcurementCancellationResponse {

    @Schema(description = "Unique cancellation record UUID")
    private UUID id;

    @Schema(description = "Cancelled procurement UUID")
    private UUID procurementId;

    @Schema(description = "UUID of the buyer (AGENT or EXPORTER)")
    private UUID buyerId;

    @Schema(description = "UUID of the seller (vessel operator / captain)")
    private UUID sellerId;

    @Schema(description = "Optional UUID of the captain")
    private UUID captainId;

    @Schema(description = "UUID of the stakeholder who cancelled the procurement (null on automatic expiry)")
    private UUID canceledBy;

    @Schema(description = "UUID of the marine species")
    private UUID speciesId;

    @Schema(description = "UUID of the fishing vessel")
    private UUID vesselId;

    @Schema(description = "UUID of the fishing trip")
    private UUID tripId;

    @Schema(description = "UUID of the source catch record")
    private UUID catchId;

    @Schema(description = "Weight estimated by captain (KG)")
    private BigDecimal estimatedWeightByCaptain;

    @Schema(description = "Actual weighed/procured weight at cancellation time (KG)")
    private BigDecimal actualWeight;

    @Schema(description = "Calculated weight variance at cancellation time")
    private BigDecimal variance;

    @Schema(description = "Available quantity at cancellation time (KG)")
    private BigDecimal availableQuantity;

    @ArraySchema(
            arraySchema = @Schema(description = "List of reasons stored in procurement_cancellations"),
            schema = @Schema(description = "Reason item", example = "Moisture / ice loss")
    )
    private List<String> reasons;

    @Schema(description = "Additional comment")
    private String comment;

    @Schema(description = "Cancellation status", example = "CANCELLED")
    private String status;

    @Schema(description = "Reason for cancellation or lock expiry", example = "30-minute reservation lock expired")
    private String cancelledReason;

    @Schema(description = "Timestamp when the reservation lock started")
    private OffsetDateTime lockedAt;

    @Schema(description = "Timestamp when the reservation lock was scheduled to expire")
    private OffsetDateTime lockedUntil;

    @Schema(description = "Timestamp when confirmed (null for cancelled reservations)")
    private OffsetDateTime confirmedAt;

    @Schema(description = "Timestamp when cancelled")
    private OffsetDateTime cancelledAt;

    @Schema(description = "Original procurement creation timestamp")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;
}
