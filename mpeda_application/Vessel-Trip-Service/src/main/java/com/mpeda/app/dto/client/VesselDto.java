package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.UUID;

/** Vessel as returned by Master-Data-Service. */
@Schema(description = "Fishing vessel metadata fetched from Master-Data-Service")
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VesselDto {
    @Schema(description = "Vessel UUID", example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f")
    private UUID id;
    @Schema(description = "Official vessel registration number", example = "IND-KL-07-MM-1042")
    private String registrationNo;
    @Schema(description = "Registered vessel name", example = "MV Sagar Queen")
    private String name;
    @Schema(description = "Radio call sign", example = "VT2345")
    private String callSign;
    @Schema(description = "Fishing license number", example = "LIC-KL-2026-8891")
    private String licenseNo;
    @Schema(description = "Home port / harbour details", implementation = HarbourDto.class)
    private HarbourDto homePort;
}
