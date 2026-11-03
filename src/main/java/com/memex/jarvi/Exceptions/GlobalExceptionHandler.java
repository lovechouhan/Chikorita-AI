package com.memex.jarvi.Exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;

/**
 * Extends ResponseEntityExceptionHandler so Spring's own 4xx exceptions
 * (malformed JSON, missing request params, unsupported method, unknown route)
 * keep their correct status codes. Without it the catch-all handleGeneric
 * below intercepts them first and reports every one of them as a 500.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {



        @ExceptionHandler(DocumentAlreadyExistsException.class)
        public ResponseEntity<String> handleDocumentAlreadyExists(
                DocumentAlreadyExistsException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(ex.getMessage());
        }

        @ExceptionHandler(DocumentNotFoundException.class)
        public ResponseEntity<String> handleDocumentNotFound(
                DocumentNotFoundException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ex.getMessage());
        }

        @ExceptionHandler(DocumentDeleteException.class)
        public ResponseEntity<String> handleDocumentDelete(
                DocumentDeleteException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ex.getMessage());
        }

        @ExceptionHandler(DocumentProcessingException.class)
        public ResponseEntity<String> handleDocumentProcessing(
                DocumentProcessingException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(ex.getMessage());
        }

        @ExceptionHandler(WebSearchException.class)
        public ResponseEntity<String> handleWebSearch(
                WebSearchException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ex.getMessage());
        }

        @ExceptionHandler(AiServiceException.class)
        public ResponseEntity<String> handleAiService(
                AiServiceException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ex.getMessage());
        }

//        @ExceptionHandler(MaxUploadSizeExceededException.class)
//        public ResponseEntity<String> handleUploadTooLarge(
//                MaxUploadSizeExceededException ex
//        ) {
//            // Not covered by ResponseEntityExceptionHandler, and it must not
//            // fall through to the 500 below - the user needs to know the file
//            // was too big, not that something went wrong.
//            return ResponseEntity
//                    .status(HttpStatus.PAYLOAD_TOO_LARGE)
//                    .body("That file is too large. Maximum size is 25MB per PDF.");
//        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<String> handleBadRequest(
                IllegalArgumentException ex
        ) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(ex.getMessage());
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<String> handleGeneric(
                Exception ex
        ) {

            ex.printStackTrace();

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Something went wrong. Please try again.");
        }

}