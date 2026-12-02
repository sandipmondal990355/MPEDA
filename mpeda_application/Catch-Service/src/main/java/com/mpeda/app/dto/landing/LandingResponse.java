package com.mpeda.app.dto.landing;

import com.mpeda.app.enums.LandingStatus;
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

@Schema(description = "Landing event response including harbour metadata, GPS coordinates, status, and landed catch items.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandingResponse {
    @Schema(description = "Unique landing event UUID", example = "99999999-9999-9999-9999-999999999999")
    private UUID id;

    @Schema(description = "UUID of the fishing trip", example = "11111111-1111-1111-1111-111111111111")
    private UUID tripId;

    @Schema(description = "UUID of the landing centre", example = "77777777-7777-7777-7777-777777777777")
    private UUID landingCentreId;

    @Schema(description = "Timestamp when the landing occurred", example = "2026-04-16T08:00:00Z")
    private OffsetDateTime landedAt;

    @Schema(description = "Landing GPS latitude in decimal degrees", example = "9.9390930")
    private BigDecimal latitude;

    @Schema(description = "Landing GPS longitude in decimal degrees", example = "76.2602200")
    private BigDecimal longitude;

    @Schema(
            description = "Current status of the landing (OPEN, CLOSED, REJECTED)",
            example = "OPEN",
            implementation = LandingStatus.class
    )
    private LandingStatus status;

    @ArraySchema(
            arraySchema = @Schema(description = "Catch line items attached to this landing"),
            schema = @Schema(implementation = LandingItemResponse.class)
    )
    private List<LandingItemResponse> items;
}