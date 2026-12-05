package com.example.ems.dao;

import com.example.ems.config.DBConnection;
import com.example.ems.entity.Employee;
import com.example.ems.exception.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of EmployeeDAO.
 * Every method opens a connection, runs one PreparedStatement and closes everything
 * automatically with try-with-resources.
 */
public class EmployeeDAOImpl implements EmployeeDAO {

    private static final String COLUMNS = "employee_id, name, email, department, salary, created_at";

    private static final String INSERT_SQL =
            "INSERT INTO employees (name, email, department, salary) VALUES (?, ?, ?, ?) "
                    + "RETURNING employee_id, created_at";
    private static final String SELECT_BY_ID_SQL =
            "SELECT " + COLUMNS + " FROM employees WHERE employee_id = ?";
    private static final String SELECT_BY_EMAIL_SQL =
            "SELECT " + COLUMNS + " FROM employees WHERE email = ?";
    private static final String SELECT_ALL_SQL =
            "SELECT " + COLUMNS + " FROM employees ORDER BY employee_id";
    private static final String UPDATE_SQL =
            "UPDATE employees SET name = ?, email = ?, department = ?, salary = ? WHERE employee_id = ?";
    private static final String DELETE_SQL =
            "DELETE FROM employees WHERE employee_id = ?";

    @Override
    public Employee save(Employee employee) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {

            statement.setString(1, employee.getName());
            statement.setString(2, employee.getEmail());
            statement.setString(3, employee.getDepartment());
            statement.setBigDecimal(4, employee.getSalary());

            // INSERT ... RETURNING gives back the values the database generated.
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                employee.setEmployeeId(resultSet.getInt("employee_id"));
                employee.setCreatedAt(resultSet.getObject("created_at", LocalDateTime.class));
            }
            return employee;
        } catch (SQLException e) {
            throw new DatabaseException("Could not save employee", e);
        }
    }

    @Override
    public Optional<Employee> findById(int employeeId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, employeeId);
            return queryForOptional(statement);
        } catch (SQLException e) {
            throw new DatabaseException("Could not read employee with id " + employeeId, e);
        }
    }

    @Override
    public Optional<Employee> findByEmail(String email) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_EMAIL_SQL)) {

            statement.setString(1, email);
            return queryForOptional(statement);
        } catch (SQLException e) {
            throw new DatabaseException("Could not read employee by email", e);
        }
    }

    @Override
    public List<Employee> findAll() {
        List<Employee> employees = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                employees.add(mapRow(resultSet));
            }
            return employees;
        } catch (SQLException e) {
            throw new DatabaseException("Could not read employees", e);
        }
    }

    @Override
    public boolean update(Employee employee) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {

            statement.setString(1, employee.getName());
            statement.setString(2, employee.getEmail());
            statement.setString(3, employee.getDepartment());
            statement.setBigDecimal(4, employee.getSalary());
            statement.setInt(5, employee.getEmployeeId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update employee with id " + employee.getEmployeeId(), e);
        }
    }

    @Override
    public boolean deleteById(int employeeId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, employeeId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete employee with id " + employeeId, e);
        }
    }

    private Optional<Employee> queryForOptional(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? Optional.of(mapRow(resultSet)) : Optional.empty();
        }
    }

    /** Turns the current ResultSet row into an Employee object. */
    private Employee mapRow(ResultSet resultSet) throws SQLException {
        return new Employee(
                resultSet.getInt("employee_id"),
                resultSet.getString("name"),
                resultSet.getString("email"),
                resultSet.getString("department"),
                resultSet.getBigDecimal("salary"),
                resultSet.getObject("created_at", LocalDateTime.class));
    }
}
