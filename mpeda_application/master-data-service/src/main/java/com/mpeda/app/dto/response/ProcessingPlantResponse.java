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
@Schema(description = "Seafood processing plant master record response")
public class ProcessingPlantResponse {
    @Schema(description = "Unique identifier of the processing plant", example = "1ca85f64-5717-4562-b3fc-2c963f66afa2")
    private UUID id;

    @Schema(description = "Unique seafood processing plant registration code", example = "PLANT-KL-009")
    private String code;

    @Schema(description = "Commercial registered name of the processing facility", example = "Cochin Cold Storage & Processing Works")
    private String name;

    @Schema(description = "Official MPEDA / FSSAI approval license number", example = "MPEDA/PLANT/2026/045")
    private String licenseNo;

    @Schema(description = "Facility industrial estate physical address", example = "Industrial Estate, Aroor, Alappuzha, Kerala - 688534")
    private String address;

    @Schema(description = "Plant operational compliance status (ACTIVE, INACTIVE)", example = "ACTIVE")
    private GeneralStatus status;
}
