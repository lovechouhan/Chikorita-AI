package com.memex.jarvi.Exceptions;

public class DocumentAlreadyExistsException extends RuntimeException{

    public DocumentAlreadyExistsException() {
        super("Document already exists");
    }
    public DocumentAlreadyExistsException(String message) {
        super(message);
    }
}
