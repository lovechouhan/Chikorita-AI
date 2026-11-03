package com.memex.jarvi.Exceptions;

public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException(String message) {
        super(message);
    }

    public DocumentNotFoundException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
