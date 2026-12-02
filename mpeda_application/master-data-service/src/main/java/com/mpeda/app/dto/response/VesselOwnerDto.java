package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Vessel owner details, taken from the CAPTAIN's JWT claims (issued by Identity-Service).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Vessel owner profile details resolved from CAPTAIN JWT claims")
public class VesselOwnerDto {
    @Schema(description = "UUID of the vessel owner", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID ownerId;

    @Schema(description = "Owner first name", example = "Rajesh")
    private String firstName;

    @Schema(description = "Owner middle name", example = "Kumar")
    private String middleName;

    @Schema(description = "Owner last name", example = "Nair")
    private String lastName;

    @Schema(description = "Owner registered mobile number", example = "+919876543210")
    private String mobileNumber;

    @Schema(description = "Owner registered email address", example = "rajesh.nair@coastalboats.in")
    private String email;
}
