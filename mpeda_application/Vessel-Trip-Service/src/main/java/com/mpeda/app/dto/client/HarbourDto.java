package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.UUID;

/** Harbour as returned by Master-Data-Service. */
@Schema(description = "Harbour/port details fetched from Master-Data-Service")
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HarbourDto {
    @Schema(description = "Harbour UUID", example = "5d2e9a40-1c7b-4e8a-9f33-112233445566")
    private UUID id;
    @Schema(description = "Harbour short code", example = "KL-COK")
    private String code;
    @Schema(description = "Harbour name", example = "Cochin Fisheries Harbour")
    private String name;
    @Schema(description = "Indian state/UT where the harbour is located", example = "Kerala")
    private String state;
}
