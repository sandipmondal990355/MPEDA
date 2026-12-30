package com.mpeda.app.dto.logistics;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mpeda.app.enums.TransportationStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Transportation assignment response.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsResponse {

    @Schema(description = "Unique logistics assignment UUID")
    private UUID logisticId;

    @Schema(description = "Exporter UUID")
    private UUID exporterId;

    @Schema(description = "Exporter name")
    private String exporterName;

    @Schema(description = "Exporter mobile number")
    private String mobileNumber;

    @Schema(description = "Vehicle UUID")
    private UUID vehicleId;

    @Schema(description = "Vehicle registration number")
    private String registrationNumber;

    @Schema(description = "Vehicle details / type")
    private String vehicleDetails;

    @Schema(description = "Processing plant UUID")
    private UUID plantId;

    @Schema(description = "Processing plant address")
    private String plantAddress;

    @ArraySchema(
            arraySchema = @Schema(description = "Assigned lots with per-lot status"),
            schema = @Schema(implementation = LogisticsLotItem.class)
    )
    private List<LogisticsLotItem> lots;

    @Schema(description = "Assigned date and time")
    private OffsetDateTime dateTime;

    @Schema(description = "Received date and time")
    private OffsetDateTime receivedAt;

    @Schema(description = "Agent UUID")
    private UUID agentId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Enriched agent details from identity service")
    private Map<String, Object> agent;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @ArraySchema(arraySchema = @Schema(description = "Species details per lot ID"))
    private List<LotSpeciesDto> lotDetails;

    @Schema(description = "Transportation status", implementation = TransportationStatus.class)
    private TransportationStatus status;

    @Schema(description = "Cancellation or general remarks")
    private String remarks;

    @Schema(description = "Creation timestamp")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;

    @Schema(description = "Lot ID with resolved species details")
    public record LotSpeciesDto(
            @Schema(description = "Lot ID", example = "LOT-20261209-301DA56D")
            String lotId,

            @Schema(description = "Species UUID")
            UUID speciesId,

            @Schema(description = "Species name", example = "Bombay duck")
            String speciesName
    ) {
    }
}
