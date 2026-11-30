package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.UUID;

/** User as returned by Identity-Service (/api/v1/user-management/{id}). */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentityUserDto {
    private UUID id;
    private String firstName;
    private String middleName;
    private String lastName;
    private String fullName;
    private String mobileNumber;
}
