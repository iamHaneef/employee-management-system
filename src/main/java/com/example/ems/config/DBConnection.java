package com.example.ems.config;

import com.example.ems.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens JDBC connections to PostgreSQL.
 * Settings come from environment variables, so no credentials live in the source code:
 * <ul>
 *   <li>DB_URL      (optional) default jdbc:postgresql://localhost:5432/employee_management_db</li>
 *   <li>DB_USER     (required)</li>
 *   <li>DB_PASSWORD (required)</li>
 * </ul>
 */
public final class DBConnection {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/employee_management_db";

    private DBConnection() {
        // utility class: not meant to be instantiated
    }

    /** Returns a NEW connection. The caller must close it (use try-with-resources). */
    public static Connection getConnection() {
        String url = readEnv("DB_URL", DEFAULT_URL);
        String user = requireEnv("DB_USER");
        String password = requireEnv("DB_PASSWORD");

        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DatabaseException("Could not connect to the database at " + url, e);
        }
    }

    private static String readEnv(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new DatabaseException("Environment variable " + name + " is not set");
        }
        return value;
    }
}
