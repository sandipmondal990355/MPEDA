package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Persisted GPS location details for a catch record.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatchLocationResponse {

    @Schema(description = "Unique location record UUID", example = "66666666-6666-6666-6666-666666666666")
    private UUID id;

    @Schema(description = "Parent catch record UUID", example = "55555555-5555-5555-5555-555555555555")
    private UUID catchId;

    @Schema(description = "GPS latitude in decimal degrees", example = "9.9312328")
    private BigDecimal latitude;

    @Schema(description = "GPS longitude in decimal degrees", example = "76.2673041")
    private BigDecimal longitude;

    @Schema(description = "Timestamp when the GPS coordinate was captured", example = "2026-04-15T06:30:00Z")
    private OffsetDateTime capturedAt;
}
