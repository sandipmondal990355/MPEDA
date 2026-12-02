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

    @Schema(description = "* [REQUIRED] Official maritime registration number (e.g., MMD or State Fisheries Department; max 80 chars)", example = "IND-KL-02-MM-1042", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Registration number is required")
    @Size(max = 80, message = "Registration number must not exceed 80 characters")
    private String registrationNo;

    @Schema(description = "* [REQUIRED] Registered name of the fishing vessel (max 200 chars)", example = "Ocean Sagar Pride", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Vessel name is required")
    @Size(max = 200, message = "Vessel name must not exceed 200 characters")
    private String name;

    @Schema(description = "[OPTIONAL] IMO (International Maritime Organization) unique identifier if applicable (max 20 chars)", example = "IMO9876543", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 20, message = "IMO number must not exceed 20 characters")
    private String imoNo;

    @Schema(description = "* [REQUIRED] UUID of registered vessel owner / operator", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Owner ID is required")
    private UUID ownerId;

    @Schema(description = "* [REQUIRED] Flag state of the registered vessel (max 100 chars; defaults to INDIA)", example = "INDIA", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Flag country is required")
    @Size(max = 100, message = "Flag country must not exceed 100 characters")
    @Builder.Default
    private String flagCountry = "INDIA";

    @Schema(description = "[OPTIONAL] Valid fishing license / permit number (max 100 chars)", example = "FISH/EXP/LIC/2026/089", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNo;

    @Schema(description = "[OPTIONAL] Size of the vessel (e.g., length overall / class; max 100 chars)", example = "12 m", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "Size must not exceed 100 characters")
    private String size;

    @Schema(description = "[OPTIONAL] Radio call sign of the vessel (max 50 chars)", example = "VWXY", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "Call sign must not exceed 50 characters")
    private String callSign;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] List of fishing gear UUIDs (fetch valid IDs from GET /api/v1/gears; max 500 items)",
                    example = "[\"3fa85f64-5717-4562-b3fc-2c963f66afa6\"]",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(
                    description = "Fishing gear UUID",
                    example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
            )
    )
    @Size(max = 500, message = "Fishing gear list must not exceed 500 items")
    private List<UUID> fishingGear;

    @Schema(description = "[OPTIONAL] Registered address of the vessel (max 500 chars)", example = "123 Ocean Drive, Kochi, Kerala, India", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Schema(description = "[OPTIONAL] UUID of the home port / harbour (fetch valid IDs from GET /api/v1/harbours)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private UUID homePort;

    @Schema(description = "* [REQUIRED] Operational status of the vessel (Allowed: ACTIVE, INACTIVE, SUSPENDED, REJECT; defaults to ACTIVE)", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE", "SUSPENDED", "REJECT"}, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Vessel status must be specified")
    @Builder.Default
    private VesselStatus status = VesselStatus.ACTIVE;
}
