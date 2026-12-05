package com.example.ems.service;

import com.example.ems.dao.EmployeeDAO;
import com.example.ems.dto.EmployeeRequestDTO;
import com.example.ems.dto.EmployeeResponseDTO;
import com.example.ems.entity.Employee;
import com.example.ems.exception.EmployeeNotFoundException;
import com.example.ems.exception.InvalidEmployeeDataException;
import com.example.ems.mapper.EmployeeMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Business rules live here: validation, duplicate-email check, DTO/Entity conversion. */
public class EmployeeServiceImpl implements EmployeeService {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 150;
    private static final int MAX_DEPARTMENT_LENGTH = 100;
    // Matches the column NUMERIC(12,2): at most 10 digits before the decimal point.
    private static final BigDecimal MAX_SALARY = new BigDecimal("9999999999.99");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final EmployeeDAO employeeDAO;

    /** The DAO is passed in ("dependency injection by hand"), which lets tests use a fake DAO. */
    public EmployeeServiceImpl(EmployeeDAO employeeDAO) {
        this.employeeDAO = employeeDAO;
    }

    @Override
    public EmployeeResponseDTO addEmployee(EmployeeRequestDTO request) {
        validate(request);
        Employee employee = EmployeeMapper.toEntity(request);

        if (employeeDAO.findByEmail(employee.getEmail()).isPresent()) {
            throw new InvalidEmployeeDataException("Email already in use: " + employee.getEmail());
        }

        Employee saved = employeeDAO.save(employee);
        return EmployeeMapper.toResponseDTO(saved);
    }

    @Override
    public List<EmployeeResponseDTO> getAllEmployees() {
        return employeeDAO.findAll().stream()
                .map(EmployeeMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public EmployeeResponseDTO getEmployeeById(int employeeId) {
        Employee employee = employeeDAO.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
        return EmployeeMapper.toResponseDTO(employee);
    }

    @Override
    public EmployeeResponseDTO updateEmployee(int employeeId, EmployeeRequestDTO request) {
        Employee existing = employeeDAO.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        validate(request);
        Employee updated = EmployeeMapper.toEntity(request);
        updated.setEmployeeId(employeeId);
        updated.setCreatedAt(existing.getCreatedAt());

        // The email may stay the same, but it must not belong to a DIFFERENT employee.
        boolean emailTakenByOther = employeeDAO.findByEmail(updated.getEmail())
                .map(other -> !other.getEmployeeId().equals(employeeId))
                .orElse(false);
        if (emailTakenByOther) {
            throw new InvalidEmployeeDataException("Email already in use: " + updated.getEmail());
        }

        if (!employeeDAO.update(updated)) {
            // The row disappeared between the read above and this update.
            throw new EmployeeNotFoundException(employeeId);
        }
        return EmployeeMapper.toResponseDTO(updated);
    }

    @Override
    public void deleteEmployee(int employeeId) {
        if (!employeeDAO.deleteById(employeeId)) {
            throw new EmployeeNotFoundException(employeeId);
        }
    }

    private void validate(EmployeeRequestDTO request) {
        if (request == null) {
            throw new InvalidEmployeeDataException("Employee data must not be null");
        }
        requireText("Name", request.getName(), MAX_NAME_LENGTH);
        requireText("Email", request.getEmail(), MAX_EMAIL_LENGTH);
        requireText("Department", request.getDepartment(), MAX_DEPARTMENT_LENGTH);

        if (!EMAIL_PATTERN.matcher(request.getEmail().trim()).matches()) {
            throw new InvalidEmployeeDataException("Email format is invalid: " + request.getEmail());
        }

        BigDecimal salary = request.getSalary();
        if (salary == null || salary.signum() <= 0) {
            throw new InvalidEmployeeDataException("Salary must be greater than zero");
        }
        if (salary.compareTo(MAX_SALARY) > 0) {
            throw new InvalidEmployeeDataException("Salary must not exceed " + MAX_SALARY);
        }
    }

    private void requireText(String fieldName, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidEmployeeDataException(fieldName + " must not be empty");
        }
        if (value.trim().length() > maxLength) {
            throw new InvalidEmployeeDataException(
                    fieldName + " must not be longer than " + maxLength + " characters");
        }
    }
}
