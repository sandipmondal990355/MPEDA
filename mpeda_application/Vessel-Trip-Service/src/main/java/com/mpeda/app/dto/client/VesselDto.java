package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.UUID;

/** Vessel as returned by Master-Data-Service. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VesselDto {
    private UUID id;
    private String registrationNo;
    private String name;
    private String callSign;
    private String licenseNo;
    private String homePort;
}
