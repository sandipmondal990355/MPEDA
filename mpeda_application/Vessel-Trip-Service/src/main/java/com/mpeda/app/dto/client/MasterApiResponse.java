package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** Envelope used by Master-Data-Service and Identity-Service: { success, message, data }. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MasterApiResponse<T> {
    private boolean success;
    private String message;
    private T data;
}
