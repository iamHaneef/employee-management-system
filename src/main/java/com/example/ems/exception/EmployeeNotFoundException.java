package com.example.ems.exception;

/** Thrown by the service layer when no employee exists for the requested id. */
public class EmployeeNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EmployeeNotFoundException(int employeeId) {
        super("Employee not found with id " + employeeId);
    }
}
