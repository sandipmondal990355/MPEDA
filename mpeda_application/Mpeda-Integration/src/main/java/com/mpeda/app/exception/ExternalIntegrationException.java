package com.mpeda.app.exception;

import lombok.Getter;

@Getter
public class ExternalIntegrationException extends RuntimeException {

    private final Integer externalHttpStatus;
    private final String externalCode;

    public ExternalIntegrationException(String message, Integer externalHttpStatus, String externalCode) {
        super(message);
        this.externalHttpStatus = externalHttpStatus;
        this.externalCode = externalCode;
    }

    public ExternalIntegrationException(String message, Throwable cause) {
        super(message, cause);
        this.externalHttpStatus = null;
        this.externalCode = "NETWORK_ERROR";
    }
}