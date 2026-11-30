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

    @Schema(description = "Unique seafood processing plant registration code", example = "PLANT-KL-009")
    @NotBlank(message = "Plant code is required")
    @Size(max = 50, message = "Plant code must not exceed 50 characters")
    private String code;

    @Schema(description = "Commercial registered name of processing facility", example = "Cochin Cold Storage & Processing Works")
    @NotBlank(message = "Plant name is required")
    @Size(max = 250, message = "Plant name must not exceed 250 characters")
    private String name;

    @Schema(description = "Official MPEDA / FSSAI approval license number", example = "MPEDA/PLANT/2026/045")
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNo;

    @Schema(description = "Facility industrial estate physical address", example = "Industrial Estate, Aroor, Alappuzha, Kerala - 688534")
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Schema(description = "Plant operational compliance status", example = "ACTIVE")
    @NotNull(message = "Status must be specified")
    @Builder.Default
    private GeneralStatus status = GeneralStatus.ACTIVE;
}
