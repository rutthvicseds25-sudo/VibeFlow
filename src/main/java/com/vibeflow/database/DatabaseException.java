package com.vibeflow.database;

/**
 * Unchecked exception wrapping SQL/JDBC persistence errors for clean service and UI handling.
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }

    public DatabaseException(String message) {
        super(message);
    }
}
