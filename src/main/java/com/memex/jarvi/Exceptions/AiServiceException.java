package com.memex.jarvi.Exceptions;

public class AiServiceException
        extends RuntimeException {

    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
