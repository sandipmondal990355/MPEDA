package com.mpeda.app.exception;

/** A downstream service (Master-Data / Identity) failed or could not be reached. */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message) { super(message); }
    public ExternalServiceException(String message, Throwable cause) { super(message, cause); }
}
