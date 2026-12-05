package com.example.ems.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity: one row of the "employees" table, as a Java object.
 * employeeId and createdAt are null until the database has generated them.
 */
public class Employee {

    private Integer employeeId;
    private String name;
    private String email;
    private String department;
    private BigDecimal salary;
    private LocalDateTime createdAt;

    public Employee() {
    }

    public Employee(Integer employeeId, String name, String email, String department,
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

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public void setSalary(BigDecimal salary) {
        this.salary = salary;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
