package com.mpeda.app.dto.landing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Individual catch quantity line item recorded within a landing event.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandingItemResponse {
    @Schema(description = "Unique landing item UUID", example = "88888888-8888-8888-8888-888888888888")
    private UUID id;

    @Schema(description = "Parent landing UUID", example = "99999999-9999-9999-9999-999999999999")
    private UUID landingId;

    @Schema(description = "Source catch record UUID", example = "55555555-5555-5555-5555-555555555555")
    private UUID catchId;

    @Schema(description = "Landed quantity from the catch record", example = "250.500")
    private BigDecimal quantity;

    @Schema(description = "Measurement unit matching the catch record", example = "KG")
    private String unit;
}
