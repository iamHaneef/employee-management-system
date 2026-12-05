package com.example.ems.dao;

import com.example.ems.entity.Employee;

import java.util.List;
import java.util.Optional;

/** Database operations for employees. Implementations throw DatabaseException on failure. */
public interface EmployeeDAO {

    /** Inserts the employee and returns it with employeeId and createdAt filled in. */
    Employee save(Employee employee);

    Optional<Employee> findById(int employeeId);

    Optional<Employee> findByEmail(String email);

    List<Employee> findAll();

    /** @return true if a row was updated, false if no employee has that id */
    boolean update(Employee employee);

    /** @return true if a row was deleted, false if no employee has that id */
    boolean deleteById(int employeeId);
}
