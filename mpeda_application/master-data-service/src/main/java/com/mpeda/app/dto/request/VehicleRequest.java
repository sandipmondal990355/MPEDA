package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.mpeda.app.entity.enums.GeneralStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for registering or updating transport vehicles")
public class VehicleRequest {

    @Schema(description = "* [REQUIRED] Motor vehicle official registration number plate (max 30 chars)", example = "KL-07-CB-4589", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Registration number is required")
    @Size(max = 30, message = "Registration number must not exceed 30 characters")
    private String registrationNo;

    @Schema(description = "* [REQUIRED] Seafood transport vehicle classification (e.g., INSULATED_VAN, REFRIGERATED_TRUCK, REEFER_CONTAINER; max 50 chars)", example = "REFRIGERATED_TRUCK", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Vehicle type is required")
    @Size(max = 50, message = "Vehicle type must not exceed 50 characters")
    private String vehicleType;

    @Schema(description = "* [REQUIRED] Registered commercial transport vehicle owner or logistics partner (max 200 chars)", example = "Kerala Coastal Logistics Ltd", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Owner name is required")
    @Size(max = 200, message = "Owner name must not exceed 200 characters")
    private String ownerName;

    @Schema(description = "* [REQUIRED] Vehicle operating status (Allowed: ACTIVE, INACTIVE; defaults to ACTIVE)", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE"}, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Status must be specified")
    @Builder.Default
    private GeneralStatus status = GeneralStatus.ACTIVE;
}
