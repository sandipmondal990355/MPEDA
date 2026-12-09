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

@Schema(description = "All non-cancelled catch lots for an agent on a given date (defaults to today), enriched against all IDs.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentDailyLotsResponse {

    @Schema(description = "Agent (buyer) UUID", example = "11111111-1111-1111-1111-111111111111")
    private UUID agentId;

    @Schema(description = "Enriched agent (buyer) details from identity service")
    private Map<String, Object> agent;

    @Schema(description = "Date for which lots were fetched (YYYY-MM-DD)", example = "2026-12-09")
    private LocalDate date;

    @Schema(description = "Total number of non-cancelled lots for this agent on the date", example = "3")
    private int totalLots;

    @Schema(description = "Sum of actualWeight across all lots (KG)", example = "2129.500")
    private BigDecimal totalActualWeight;

    @ArraySchema(
            arraySchema = @Schema(description = "List of non-cancelled catch lots enriched with vessel, trip, seller, species, and catch details"),
            schema = @Schema(implementation = AgentDailyLotItemResponse.class)
    )
    private List<AgentDailyLotItemResponse> lots;
}
