package com.mpeda.app.dto.logistics;

import com.mpeda.app.enums.TransportationStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload to assign transportation for selected catch lots.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignTransportationRequest {

    @Schema(description = "* [REQUIRED] Exporter UUID", example = "11111111-1111-1111-1111-111111111111", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "exporterId is required")
    private UUID exporterId;

    @Schema(description = "* [REQUIRED] Exporter name", example = "Oceanic Marine Exports Pvt Ltd", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "exporterName is required")
    @Size(max = 255)
    private String exporterName;

    @Schema(description = "* [REQUIRED] Exporter mobile number", example = "9876543210", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "mobileNumber is required")
    @Size(max = 20)
    private String mobileNumber;

    @Schema(description = "* [REQUIRED] Vehicle UUID", example = "22222222-2222-2222-2222-222222222222", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "vehicleId is required")
    private UUID vehicleId;

    @Schema(description = "* [REQUIRED] Vehicle registration number", example = "KL-07-CD-4521", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "registrationNumber is required")
    @Size(max = 100)
    private String registrationNumber;

    @Schema(description = "* [REQUIRED] Vehicle details / type", example = "Refrigerated Insulated Truck", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "vehicleDetails is required")
    @Size(max = 255)
    private String vehicleDetails;

    @Schema(description = "* [REQUIRED] Processing plant UUID", example = "33333333-3333-3333-3333-333333333333", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "plantId is required")
    private UUID plantId;

    @Schema(description = "* [REQUIRED] Processing plant address", example = "Plot 12, Willingdon Island, Kochi, Kerala 682003", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "plantAddress is required")
    private String plantAddress;

    @ArraySchema(
            arraySchema = @Schema(description = "* [REQUIRED] Multi-selected lots with per-lot status (defaults to IN_TRANSIT)", requiredMode = Schema.RequiredMode.REQUIRED),
            schema = @Schema(implementation = LogisticsLotItem.class)
    )
    @NotEmpty(message = "At least one lot is required")
    private List<@NotNull(message = "Lot entry cannot be null") @Valid LogisticsLotItem> lots;

    @Schema(description = "[OPTIONAL] Date and time of transportation assignment (defaults to current UTC timestamp if omitted)", example = "2026-12-23T10:30:00Z")
    private OffsetDateTime dateTime;

    @Schema(description = "* [REQUIRED] Agent UUID", example = "44444444-4444-4444-4444-444444444444", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "agentId is required")
    private UUID agentId;

    @Schema(description = "[OPTIONAL] Transportation status (ASSIGNED, RECEIVED, CANCELED; defaults to ASSIGNED)", example = "ASSIGNED", implementation = TransportationStatus.class)
    private TransportationStatus status;

    @Schema(description = "[CONDITIONAL] Remarks (mandatory when status is CANCELED)", example = "Vehicle breakdown before pickup")
    private String remarks;
}
