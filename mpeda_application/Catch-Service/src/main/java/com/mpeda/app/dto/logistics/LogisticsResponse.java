package com.mpeda.app.dto.logistics;

import com.mpeda.app.enums.TransportationStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Transportation assignment response.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsResponse {

    @Schema(description = "Unique logistics assignment UUID")
    private UUID id;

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

    @ArraySchema(arraySchema = @Schema(description = "Assigned lot IDs"))
    private List<String> lots;

    @Schema(description = "Assigned date and time")
    private OffsetDateTime dateTime;

    @Schema(description = "Received date and time")
    private OffsetDateTime receivedAt;

    @Schema(description = "Agent UUID")
    private UUID agentId;

    @Schema(description = "Transportation status", implementation = TransportationStatus.class)
    private TransportationStatus status;

    @Schema(description = "Cancellation or general remarks")
    private String remarks;

    @Schema(description = "Creation timestamp")
    private OffsetDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;
}
