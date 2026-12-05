package com.example.ems.dto;

import java.math.BigDecimal;

/**
 * Input DTO: the data a caller (here, the console menu) sends in to create or update an employee.
 * It has no id and no createdAt because the caller must not choose them.
 */
public class EmployeeRequestDTO {

    private String name;
    private String email;
    private String department;
    private BigDecimal salary;

    public EmployeeRequestDTO() {
    }

    public EmployeeRequestDTO(String name, String email, String department, BigDecimal salary) {
        this.name = name;
        this.email = email;
        this.department = department;
        this.salary = salary;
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
}
