package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import com.mpeda.app.entity.enums.VesselStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for updating fishing vessel details")
public class VesselUpdateRequest {

    @Schema(description = "Official maritime registration number (e.g. MMD or State Fisheries Department)", example = "IND-KL-02-MM-1042")
    @NotBlank(message = "Registration number is required")
    @Size(max = 80, message = "Registration number must not exceed 80 characters")
    private String registrationNo;

    @Schema(description = "Registered name of the fishing vessel", example = "Ocean Sagar Pride")
    @NotBlank(message = "Vessel name is required")
    @Size(max = 200, message = "Vessel name must not exceed 200 characters")
    private String name;

    @Schema(description = "IMO (International Maritime Organization) unique identifier if applicable", example = "IMO9876543")
    @Size(max = 20, message = "IMO number must not exceed 20 characters")
    private String imoNo;

    @Schema(description = "UUID of registered vessel owner / operator", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Owner ID is required")
    private UUID ownerId;

    @Schema(description = "Flag state of the registered vessel", example = "INDIA")
    @NotBlank(message = "Flag country is required")
    @Size(max = 100, message = "Flag country must not exceed 100 characters")
    @Builder.Default
    private String flagCountry = "INDIA";

    @Schema(description = "Valid fishing license / permit number", example = "FISH/EXP/LIC/2026/089")
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNo;

    @Schema(description = "Size of the vessel (e.g. length overall / class)", example = "12 m")
    @Size(max = 100, message = "Size must not exceed 100 characters")
    private String size;

    @Schema(description = "Radio call sign of the vessel", example = "VWXY")
    @Size(max = 50, message = "Call sign must not exceed 50 characters")
    private String callSign;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "List of fishing gear UUIDs (fetch valid IDs from GET /api/v1/gears)",
                    example = "[\"3fa85f64-5717-4562-b3fc-2c963f66afa6\"]"
            ),
            schema = @Schema(
                    description = "Fishing gear UUID",
                    example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
            )
    )
    @Size(max = 500, message = "Fishing gear list must not exceed 500 items")
    private List<UUID> fishingGear;

    @Schema(description = "Registered address of the vessel", example = "123 Ocean Drive, Kochi, Kerala, India")
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Schema(description = "UUID of the home port / harbour (fetch valid IDs from GET /api/v1/harbours)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID homePort;

    @Schema(description = "Operational status of the vessel", example = "ACTIVE")
    @NotNull(message = "Vessel status must be specified")
    @Builder.Default
    private VesselStatus status = VesselStatus.ACTIVE;
}
