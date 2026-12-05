package com.example.ems.mapper;

import com.example.ems.dto.EmployeeRequestDTO;
import com.example.ems.dto.EmployeeResponseDTO;
import com.example.ems.entity.Employee;

import java.util.Locale;

/** Converts between DTOs and the Entity. Only copies and tidies data; no business rules here. */
public final class EmployeeMapper {

    private EmployeeMapper() {
    }

    /**
     * Request DTO -> Entity. Text is trimmed and the email is lower-cased so that
     * "Asha@Example.com " and "asha@example.com" count as the same email.
     * Call this AFTER validation (the fields are assumed to be non-null).
     */
    public static Employee toEntity(EmployeeRequestDTO request) {
        Employee employee = new Employee();
        employee.setName(request.getName().trim());
        employee.setEmail(request.getEmail().trim().toLowerCase(Locale.ROOT));
        employee.setDepartment(request.getDepartment().trim());
        employee.setSalary(request.getSalary());
        return employee;
    }

    /** Entity -> Response DTO. */
    public static EmployeeResponseDTO toResponseDTO(Employee employee) {
        return new EmployeeResponseDTO(
                employee.getEmployeeId(),
                employee.getName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getSalary(),
                employee.getCreatedAt());
    }
}
