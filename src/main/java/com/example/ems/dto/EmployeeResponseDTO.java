package com.example.ems.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Output DTO: what the application returns to the caller. The Entity itself is never exposed.
 */
public class EmployeeResponseDTO {

    private final Integer employeeId;
    private final String name;
    private final String email;
    private final String department;
    private final BigDecimal salary;
    private final LocalDateTime createdAt;

    public EmployeeResponseDTO(Integer employeeId, String name, String email, String department,
                               BigDecimal salary, LocalDateTime createdAt) {
        this.employeeId = employeeId;
        this.name = name;
        this.email = email;
        this.department = department;
        this.salary = salary;
        this.createdAt = createdAt;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getDepartment() {
        return department;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
