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

@Schema(description = "All non-cancelled catch lots for all Agents linked under an Exporter on a given date (defaults to today), enriched with procurement and logistics statuses.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExporterDailyLotsResponse {

    @Schema(description = "Exporter UUID", example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808")
    private UUID exporterId;

    @Schema(description = "Enriched exporter details from identity service")
    private Map<String, Object> exporter;

    @Schema(description = "Date for which lots were fetched (YYYY-MM-DD)", example = "2026-12-24")
    private LocalDate date;

    @Schema(description = "Total number of active agents linked under this exporter", example = "2")
    private int totalAgents;

    @ArraySchema(arraySchema = @Schema(description = "List of active agent UUIDs linked under this exporter"))
    private List<UUID> agentIds;

    @ArraySchema(arraySchema = @Schema(description = "Enriched details of active agents linked under this exporter"))
    private List<Map<String, Object>> agents;

    @Schema(description = "Total number of non-cancelled lots across all linked agents on the date", example = "3")
    private int totalLots;

    @Schema(description = "Sum of actualWeight across all lots (KG)", example = "2129.500")
    private BigDecimal totalActualWeight;

    @ArraySchema(
            arraySchema = @Schema(description = "List of non-cancelled catch lots with both procurement status and logistics transportationStatus"),
            schema = @Schema(implementation = AgentDailyLotItemResponse.class)
    )
    private List<AgentDailyLotItemResponse> lots;
}
