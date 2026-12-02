package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.GeneralStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Seafood transport vehicle master record response")
public class VehicleResponse {
    @Schema(description = "Unique identifier of the vehicle", example = "7fa85f64-5717-4562-b3fc-2c963f66afa5")
    private UUID id;

    @Schema(description = "Motor vehicle official registration number plate", example = "KL-07-CB-4589")
    private String registrationNo;

    @Schema(description = "Seafood transport vehicle classification", example = "REFRIGERATED_TRUCK")
    private String vehicleType;

    @Schema(description = "Registered commercial transport vehicle owner or logistics partner", example = "Kerala Coastal Logistics Ltd")
    private String ownerName;

    @Schema(description = "Vehicle operating status (ACTIVE, INACTIVE)", example = "ACTIVE")
    private GeneralStatus status;
}
