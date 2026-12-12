package com.vibeflow.util;

/**
 * Exception thrown when user input or business rules fail validation.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
