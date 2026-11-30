package com.mpeda.app.dto.response;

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
public class VesselOwnerDto {
    private UUID ownerId;
    private String firstName;
    private String middleName;
    private String lastName;
    private String mobileNumber;
    private String email;
}
