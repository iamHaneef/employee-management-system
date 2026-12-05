package com.example.ems.service;

import com.example.ems.dto.EmployeeRequestDTO;
import com.example.ems.dto.EmployeeResponseDTO;

import java.util.List;

/** Business operations for employees. Works only with DTOs. */
public interface EmployeeService {

    EmployeeResponseDTO addEmployee(EmployeeRequestDTO request);

    List<EmployeeResponseDTO> getAllEmployees();

    EmployeeResponseDTO getEmployeeById(int employeeId);

    EmployeeResponseDTO updateEmployee(int employeeId, EmployeeRequestDTO request);

    void deleteEmployee(int employeeId);
}
