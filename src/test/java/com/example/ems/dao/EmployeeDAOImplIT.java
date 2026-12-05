package com.example.ems.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.ems.entity.Employee;
import com.example.ems.exception.DatabaseException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Integration tests: run against a REAL PostgreSQL database.
 * Needs DB_USER, DB_PASSWORD (and optionally DB_URL) environment variables and the
 * "employees" table from schema.sql. Run with:  mvn verify -Pintegration-test
 *
 * Each test uses a unique random email and deletes only the rows it created,
 * so existing data in the database is left alone.
 */
class EmployeeDAOImplIT {

    private EmployeeDAO dao;
    private final List<Integer> createdIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        dao = new EmployeeDAOImpl();
    }

    @AfterEach
    void cleanUp() {
        createdIds.forEach(dao::deleteById);
        createdIds.clear();
    }

    private Employee newEmployee() {
        String uniqueEmail = "it-" + UUID.randomUUID() + "@example.com";
        return new Employee(null, "IT User", uniqueEmail, "QA", new BigDecimal("50000.00"), null);
    }

    private Employee saveAndTrack(Employee employee) {
        Employee saved = dao.save(employee);
        createdIds.add(saved.getEmployeeId());
        return saved;
    }

    @Test
    void save_generatesIdAndCreatedAt() {
        Employee saved = saveAndTrack(newEmployee());

        assertNotNull(saved.getEmployeeId());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void findById_existing_returnsSavedValues() {
        Employee saved = saveAndTrack(newEmployee());

        Optional<Employee> found = dao.findById(saved.getEmployeeId());

        assertTrue(found.isPresent());
        assertEquals(saved.getEmail(), found.get().getEmail());
        assertEquals(0, new BigDecimal("50000.00").compareTo(found.get().getSalary()));
    }

    @Test
    void findById_missing_returnsEmpty() {
        assertTrue(dao.findById(-1).isEmpty());
    }

    @Test
    void findByEmail_existing_returnsEmployee() {
        Employee saved = saveAndTrack(newEmployee());

        assertEquals(saved.getEmployeeId(), dao.findByEmail(saved.getEmail()).orElseThrow().getEmployeeId());
    }

    @Test
    void findAll_containsSavedEmployee() {
        Employee saved = saveAndTrack(newEmployee());

        boolean present = dao.findAll().stream().anyMatch(e -> e.getEmployeeId().equals(saved.getEmployeeId()));

        assertTrue(present);
    }

    @Test
    void update_existing_changesRow() {
        Employee saved = saveAndTrack(newEmployee());
        saved.setName("Changed Name");
        saved.setDepartment("Support");

        assertTrue(dao.update(saved));

        Employee reloaded = dao.findById(saved.getEmployeeId()).orElseThrow();
        assertEquals("Changed Name", reloaded.getName());
        assertEquals("Support", reloaded.getDepartment());
    }

    @Test
    void update_missing_returnsFalse() {
        Employee ghost = newEmployee();
        ghost.setEmployeeId(-1);

        assertFalse(dao.update(ghost));
    }

    @Test
    void deleteById_existing_removesRow() {
        Employee saved = saveAndTrack(newEmployee());

        assertTrue(dao.deleteById(saved.getEmployeeId()));
        assertTrue(dao.findById(saved.getEmployeeId()).isEmpty());
    }

    @Test
    void deleteById_missing_returnsFalse() {
        assertFalse(dao.deleteById(-1));
    }

    @Test
    void save_duplicateEmail_throwsDatabaseException() {
        Employee first = saveAndTrack(newEmployee());
        Employee duplicate = newEmployee();
        duplicate.setEmail(first.getEmail());

        // The UNIQUE constraint on email is enforced by PostgreSQL itself.
        assertThrows(DatabaseException.class, () -> dao.save(duplicate));
    }
}
