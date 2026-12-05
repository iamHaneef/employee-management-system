package com.example.ems.exception;

/** Thrown by the service layer when employee input breaks a business rule. */
public class InvalidEmployeeDataException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidEmployeeDataException(String message) {
        super(message);
    }
}
