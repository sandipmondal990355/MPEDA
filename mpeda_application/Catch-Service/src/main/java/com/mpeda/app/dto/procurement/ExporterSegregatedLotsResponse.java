package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Non-cancelled catch lots for all Agents linked under an Exporter, segregated into procurement (not yet in logistics) and logistic (present in logistics) lists.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExporterSegregatedLotsResponse {

    @Schema(description = "Exporter UUID", example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808")
    private UUID exporterId;

    @Schema(description = "Enriched exporter details from identity service")
    private Map<String, Object> exporter;

    @Schema(description = "Date filter (YYYY-MM-DD, IST), or null when all records are fetched", example = "2026-12-15")
    private LocalDate date;

    @Schema(description = "Total number of active agents linked under this exporter", example = "2")
    private int totalAgents;

    @ArraySchema(arraySchema = @Schema(description = "List of active agent UUIDs linked under this exporter"))
    private List<UUID> agentIds;

    @ArraySchema(arraySchema = @Schema(description = "Enriched details of active agents linked under this exporter"))
    private List<Map<String, Object>> agents;

    @Schema(description = "Total number of non-cancelled lots across both lists", example = "6")
    private int totalLots;

    @Schema(description = "Number of lots remaining in procurement (not yet in logistics)", example = "2")
    private int totalProcurementLots;

    @Schema(description = "Number of lots present in logistics", example = "4")
    private int totalLogisticLots;

    @Schema(description = "Sum of actualWeight across all lots (KG)", example = "2450.000")
    private BigDecimal totalActualWeight;

    @ArraySchema(
            arraySchema = @Schema(description = "Lots not yet present in logistics (includes procurement status)"),
            schema = @Schema(implementation = AgentDailyLotItemResponse.class)
    )
    private List<AgentDailyLotItemResponse> procurement;

    @ArraySchema(
            arraySchema = @Schema(description = "Lots present in logistics (includes transportationStatus)"),
            schema = @Schema(implementation = AgentDailyLotItemResponse.class)
    )
    private List<AgentDailyLotItemResponse> logistic;
}
