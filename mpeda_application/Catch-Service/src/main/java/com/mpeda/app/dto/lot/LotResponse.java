package com.mpeda.app.dto.lot;

import com.mpeda.app.enums.LotStatus;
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

@Schema(description = "Commercial seafood lot response including lot identifier, source landing, quantity, status, and catch allocations.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LotResponse {
    @Schema(description = "Unique lot UUID", example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")
    private UUID id;

    @Schema(description = "Unique commercial lot number", example = "LOT-KOC-20260416-001")
    private String lotNo;

    @Schema(description = "Source landing UUID", example = "99999999-9999-9999-9999-999999999999")
    private UUID landingId;

    @Schema(description = "Total quantity in the lot", example = "200.000")
    private BigDecimal quantity;

    @Schema(description = "Normalized measurement unit", example = "KG")
    private String unit;

    @Schema(
            description = "Current lifecycle status of the lot (CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED)",
            example = "CREATED",
            implementation = LotStatus.class
    )
    private LotStatus status;

    @Schema(description = "Timestamp when the lot was created", example = "2026-04-16T10:30:00Z")
    private OffsetDateTime createdAt;

    @ArraySchema(
            arraySchema = @Schema(description = "Source catch allocations comprising this lot"),
            schema = @Schema(implementation = LotItemResponse.class)
    )
    private List<LotItemResponse> items;
}