package com.memex.jarvi.Exceptions;

public class WebSearchException
        extends RuntimeException {

    public WebSearchException(String message) {
        super(message);
    }

    public WebSearchException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}