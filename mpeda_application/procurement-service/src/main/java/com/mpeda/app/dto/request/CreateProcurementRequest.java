package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to create a new procurement with initial purchased item")
public class CreateProcurementRequest {

    @Schema(description = "Optional custom procurement number (auto-generated if omitted)", example = "PROC-2026-0001")
    private String procurementNo;

    @NotNull(message = "sellerId is required")
    @Schema(description = "Logical seller reference UUID", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID sellerId;

    @NotNull(message = "buyerId is required")
    @Schema(description = "Logical buyer/exporter reference UUID", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID buyerId;

    @NotNull(message = "lotId is required")
    @Schema(description = "Catch service lot ID reference", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID lotId;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Schema(description = "Purchased quantity", example = "500.000", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal quantity;

    @Builder.Default
    @Schema(description = "Unit of measurement", example = "KG", defaultValue = "KG")
    private String unit = "KG";

    @Schema(description = "Procurement timestamp (defaults to current time if omitted)")
    private OffsetDateTime procurementDate;
}
