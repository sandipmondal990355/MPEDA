package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** Envelope used by Master-Data-Service and Identity-Service: { success, message, data }. */
@Schema(description = "Upstream API response envelope used by Master-Data-Service and Identity-Service")
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MasterApiResponse<T> {
    @Schema(description = "Indicates whether the upstream call succeeded", example = "true")
    private boolean success;
    @Schema(description = "Upstream status message", example = "Success")
    private String message;
    @Schema(description = "Upstream response payload")
    private T data;
}
