package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.VesselStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Fishing vessel master record response")
public class VesselResponse {
    @Schema(description = "Unique identifier of the fishing vessel", example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Official maritime registration number", example = "IND-KL-02-MM-1042")
    private String registrationNo;

    @Schema(description = "Registered name of the fishing vessel", example = "Ocean Sagar Pride")
    private String name;

    @Schema(description = "IMO unique identifier", example = "IMO9876543")
    private String imoNo;

    @Schema(description = "UUID of registered vessel owner / operator", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID ownerId;

    @Schema(description = "Flag state of the registered vessel", example = "INDIA")
    private String flagCountry;

    @Schema(description = "Valid fishing license / permit number", example = "FISH/EXP/LIC/2026/089")
    private String licenseNo;

    @Schema(description = "Size of the vessel (e.g., length overall / class)", example = "12 m")
    private String size;

    @Schema(description = "Operational status of the vessel (ACTIVE, INACTIVE, SUSPENDED, REJECT)", example = "ACTIVE")
    private VesselStatus status;

    @Schema(description = "Record creation timestamp in ISO-8601 format", example = "2026-11-01T10:00:00+05:30")
    private OffsetDateTime createdAt;

    @Schema(description = "Record last update timestamp in ISO-8601 format", example = "2026-11-01T10:00:00+05:30")
    private OffsetDateTime updatedAt;

    @Schema(description = "Radio call sign of the vessel", example = "VWXY")
    private String callSign;
//    private String fishingGear;
    @Schema(description = "Home port / harbour master details", implementation = HarbourResponse.class)
    private HarbourResponse homePort;

    @Schema(description = "Registered address of the vessel", example = "123 Ocean Drive, Kochi, Kerala, India")
    private String address;

    @ArraySchema(
            arraySchema = @Schema(description = "List of associated fishing gear master details"),
            schema = @Schema(description = "Fishing gear master details", implementation = FishingGearResponse.class)
    )
    private List<FishingGearResponse> fishingGear;
}
