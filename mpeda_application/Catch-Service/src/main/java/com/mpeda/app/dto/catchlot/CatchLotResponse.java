package com.mpeda.app.dto.catchlot;

import com.mpeda.app.enums.LotStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Species-wise catch lot response with vessel, trip, and owner metadata.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatchLotResponse {

    @Schema(description = "Unique catch lot UUID", example = "cccccccc-cccc-cccc-cccc-cccccccccccc")
    private UUID id;

    @Schema(description = "Unique lot number", example = "CLOT-20261207-A1B2C3D4")
    private String lotNo;

    @Schema(description = "Fishing vessel UUID", example = "33333333-3333-3333-3333-333333333333")
    private UUID vesselId;

    @Schema(description = "Vessel metadata snapshot")
    private Map<String, Object> vesselData;

    @Schema(description = "Fishing trip UUID", example = "94db4b53-628e-4340-bcd4-c028b053daef")
    private UUID tripId;

    @Schema(description = "Trip metadata snapshot")
    private Map<String, Object> tripData;

    @Schema(description = "Marine species UUID", example = "9026192c-c6ad-4164-a952-37ceede32032")
    private UUID speciesId;

    @Schema(description = "Resolved species name from master data", example = "Yellowfin Tuna")
    private String speciesName;

    @Schema(description = "Lot quantity", example = "824.500")
    private BigDecimal quantity;

    @Schema(description = "Normalized measurement unit", example = "KG")
    private String unit;

    @Schema(description = "Buyer UUID", example = "11111111-1111-1111-1111-111111111111")
    private UUID buyerId;

    @Schema(description = "Seller UUID", example = "22222222-2222-2222-2222-222222222222")
    private UUID sellerId;

    @Schema(description = "Vessel owner name or identifier", example = "R. Menon")
    private String vesselOwner;

    @Schema(description = "Lot date/timestamp", example = "2026-12-07T12:00:00Z")
    private OffsetDateTime date;

    @Schema(description = "Lot status", example = "CREATED", implementation = LotStatus.class)
    private LotStatus status;

    @Schema(description = "Creation timestamp", example = "2026-12-07T12:00:00Z")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp", example = "2026-12-07T12:00:00Z")
    private OffsetDateTime updatedAt;
}
