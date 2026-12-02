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
@Schema(description = "Request payload to create a new procurement order with an initial purchased line item. Fields marked with * are mandatory.")
public class CreateProcurementRequest {

    @Schema(description = "[OPTIONAL] Custom procurement reference number (auto-generated as PROC-<timestamp>-<suffix> if omitted)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "PROC-2026-0001")
    private String procurementNo;

    @NotNull(message = "sellerId is required")
    @Schema(description = "* [REQUIRED] Logical seller stakeholder UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "11111111-1111-1111-1111-111111111111")
    private UUID sellerId;

    @NotNull(message = "buyerId is required")
    @Schema(description = "* [REQUIRED] Logical buyer / exporter stakeholder UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "22222222-2222-2222-2222-222222222222")
    private UUID buyerId;

    @NotNull(message = "lotId is required")
    @Schema(description = "* [REQUIRED] Catch service source lot UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "33333333-3333-3333-3333-333333333333")
    private UUID lotId;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Schema(description = "* [REQUIRED] Purchased quantity (must be >= 0.001)", requiredMode = Schema.RequiredMode.REQUIRED, example = "500.000")
    private BigDecimal quantity;

    @Builder.Default
    @Schema(description = "[OPTIONAL] Unit of measurement (defaults to KG if omitted)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "KG", defaultValue = "KG")
    private String unit = "KG";

    @Schema(description = "[OPTIONAL] Procurement timestamp in ISO-8601 format (defaults to current UTC/offset time if omitted)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "2026-06-15T10:30:00Z")
    private OffsetDateTime procurementDate;
}
