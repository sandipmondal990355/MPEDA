package com.mpeda.app.exception;

import lombok.Getter;

@Getter
public class FirstTimeLoginException extends RuntimeException {
    private final boolean requiresPasswordReset;
    private final boolean requiresMpinReset;

    public FirstTimeLoginException(String message) {
        super(message);
        this.requiresMpinReset = true;
        this.requiresPasswordReset = false;
    }

    public FirstTimeLoginException(String message, boolean requiresPasswordReset) {
        super(message);
        this.requiresPasswordReset = requiresPasswordReset;
        this.requiresMpinReset = !requiresPasswordReset;
    }
}

