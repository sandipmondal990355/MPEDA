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
@Schema(description = "Request payload for creating or updating seafood processing plant facilities")
public class ProcessingPlantRequest {

    @Schema(description = "* [REQUIRED] Unique seafood processing plant registration code (max 50 chars)", example = "PLANT-KL-009", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Plant code is required")
    @Size(max = 50, message = "Plant code must not exceed 50 characters")
    private String code;

    @Schema(description = "* [REQUIRED] Commercial registered name of the processing facility (max 250 chars)", example = "Cochin Cold Storage & Processing Works", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Plant name is required")
    @Size(max = 250, message = "Plant name must not exceed 250 characters")
    private String name;

    @Schema(description = "[OPTIONAL] Official MPEDA / FSSAI approval license number (max 100 chars)", example = "MPEDA/PLANT/2026/045", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNo;

    @Schema(description = "[OPTIONAL] Facility industrial estate physical address (max 500 chars)", example = "Industrial Estate, Aroor, Alappuzha, Kerala - 688534", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Schema(description = "* [REQUIRED] Plant operational compliance status (Allowed: ACTIVE, INACTIVE; defaults to ACTIVE)", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE"}, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Status must be specified")
    @Builder.Default
    private GeneralStatus status = GeneralStatus.ACTIVE;
}
