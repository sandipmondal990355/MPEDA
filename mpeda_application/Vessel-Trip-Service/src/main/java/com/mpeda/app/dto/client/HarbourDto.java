package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.UUID;

/** Harbour as returned by Master-Data-Service. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HarbourDto {
    private UUID id;
    private String code;
    private String name;
    private String state;
}
