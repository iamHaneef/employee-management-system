package com.example.ems.exception;

/**
 * Wraps low-level database problems (java.sql.SQLException, missing configuration).
 * The original exception is kept as the "cause" so no information is lost.
 */
public class DatabaseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
