package com.example.ems.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.ems.dao.EmployeeDAO;
import com.example.ems.dto.EmployeeRequestDTO;
import com.example.ems.dto.EmployeeResponseDTO;
import com.example.ems.entity.Employee;
import com.example.ems.exception.EmployeeNotFoundException;
import com.example.ems.exception.InvalidEmployeeDataException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests: no database needed. The service talks to an in-memory FakeEmployeeDAO. */
class EmployeeServiceTest {

    private FakeEmployeeDAO fakeDao;
    private EmployeeService service;

    @BeforeEach
    void setUp() {
        // A brand-new fake DAO and service before EVERY test, so tests cannot affect each other.
        fakeDao = new FakeEmployeeDAO();
        service = new EmployeeServiceImpl(fakeDao);
    }

    private EmployeeRequestDTO validRequest() {
        return new EmployeeRequestDTO("Asha Raman", "asha@example.com", "Engineering", new BigDecimal("85000.00"));
    }

    // ---------- create ----------

    @Test
    @DisplayName("addEmployee saves a valid employee and returns the generated id")
    void addEmployee_validRequest_returnsResponseWithId() {
        EmployeeResponseDTO response = service.addEmployee(validRequest());

        assertNotNull(response.getEmployeeId());
        assertNotNull(response.getCreatedAt());
        assertEquals("Asha Raman", response.getName());
        assertEquals("asha@example.com", response.getEmail());
        assertEquals(1, fakeDao.findAll().size());
    }

    @Test
    @DisplayName("addEmployee trims text and lower-cases the email")
    void addEmployee_normalizesInput() {
        EmployeeRequestDTO request = new EmployeeRequestDTO("  Asha  ", " Asha@Example.COM ", " HR ", BigDecimal.TEN);

        EmployeeResponseDTO response = service.addEmployee(request);

        assertEquals("Asha", response.getName());
        assertEquals("asha@example.com", response.getEmail());
        assertEquals("HR", response.getDepartment());
    }

    @Test
    void addEmployee_nullRequest_throwsInvalidData() {
        assertThrows(InvalidEmployeeDataException.class, () -> service.addEmployee(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void addEmployee_blankName_throwsInvalidData(String blankName) {
        EmployeeRequestDTO request = validRequest();
        request.setName(blankName);

        assertThrows(InvalidEmployeeDataException.class, () -> service.addEmployee(request));
        assertTrue(fakeDao.findAll().isEmpty(), "nothing must be saved when validation fails");
    }

    @ParameterizedTest
    @ValueSource(strings = {"plainaddress", "missing-at.example.com", "a@b", "@example.com", "a b@example.com"})
    void addEmployee_badEmailFormat_throwsInvalidData(String badEmail) {
        EmployeeRequestDTO request = validRequest();
        request.setEmail(badEmail);

        assertThrows(InvalidEmployeeDataException.class, () -> service.addEmployee(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-100", "99999999999.00"})
    void addEmployee_badSalary_throwsInvalidData(String salary) {
        EmployeeRequestDTO request = validRequest();
        request.setSalary(new BigDecimal(salary));

        assertThrows(InvalidEmployeeDataException.class, () -> service.addEmployee(request));
    }

    @Test
    void addEmployee_nullSalary_throwsInvalidData() {
        EmployeeRequestDTO request = validRequest();
        request.setSalary(null);

        assertThrows(InvalidEmployeeDataException.class, () -> service.addEmployee(request));
    }

    @Test
    void addEmployee_duplicateEmail_throwsInvalidData() {
        service.addEmployee(validRequest());

        InvalidEmployeeDataException ex =
                assertThrows(InvalidEmployeeDataException.class, () -> service.addEmployee(validRequest()));

        assertTrue(ex.getMessage().contains("already in use"));
        assertEquals(1, fakeDao.findAll().size());
    }

    // ---------- read ----------

    @Test
    void getEmployeeById_existing_returnsEmployee() {
        int id = service.addEmployee(validRequest()).getEmployeeId();

        assertEquals("Asha Raman", service.getEmployeeById(id).getName());
    }

    @Test
    void getEmployeeById_missing_throwsNotFound() {
        EmployeeNotFoundException ex =
                assertThrows(EmployeeNotFoundException.class, () -> service.getEmployeeById(999));

        assertEquals("Employee not found with id 999", ex.getMessage());
    }

    @Test
    void getAllEmployees_returnsEverySavedEmployee() {
        service.addEmployee(validRequest());
        service.addEmployee(new EmployeeRequestDTO("Ravi", "ravi@example.com", "Finance", BigDecimal.valueOf(60000)));

        assertEquals(2, service.getAllEmployees().size());
    }

    // ---------- update ----------

    @Test
    void updateEmployee_existing_changesFieldsAndKeepsCreatedAt() {
        EmployeeResponseDTO original = service.addEmployee(validRequest());
        EmployeeRequestDTO changes =
                new EmployeeRequestDTO("Asha R", "asha@example.com", "Platform", new BigDecimal("90000"));

        EmployeeResponseDTO updated = service.updateEmployee(original.getEmployeeId(), changes);

        assertEquals("Asha R", updated.getName());
        assertEquals("Platform", updated.getDepartment());
        assertEquals(original.getCreatedAt(), updated.getCreatedAt());
        assertEquals("Platform", service.getEmployeeById(original.getEmployeeId()).getDepartment());
    }

    @Test
    void updateEmployee_missing_throwsNotFound() {
        assertThrows(EmployeeNotFoundException.class, () -> service.updateEmployee(999, validRequest()));
    }

    @Test
    void updateEmployee_emailBelongsToAnotherEmployee_throwsInvalidData() {
        service.addEmployee(validRequest());
        int otherId = service.addEmployee(
                new EmployeeRequestDTO("Ravi", "ravi@example.com", "Finance", BigDecimal.valueOf(60000))).getEmployeeId();

        // Try to give Ravi Asha's email address.
        assertThrows(InvalidEmployeeDataException.class, () -> service.updateEmployee(otherId, validRequest()));
    }

    // ---------- delete ----------

    @Test
    void deleteEmployee_existing_removesEmployee() {
        int id = service.addEmployee(validRequest()).getEmployeeId();

        service.deleteEmployee(id);

        assertThrows(EmployeeNotFoundException.class, () -> service.getEmployeeById(id));
    }

    @Test
    void deleteEmployee_missing_throwsNotFound() {
        assertThrows(EmployeeNotFoundException.class, () -> service.deleteEmployee(999));
    }

    // ---------- fake DAO ----------

    /** A tiny in-memory stand-in for the real database, used only by these tests. */
    private static class FakeEmployeeDAO implements EmployeeDAO {

        private final Map<Integer, Employee> rows = new LinkedHashMap<>();
        private int nextId = 1;

        @Override
        public Employee save(Employee employee) {
            employee.setEmployeeId(nextId++);
            employee.setCreatedAt(LocalDateTime.now());
            rows.put(employee.getEmployeeId(), employee);
            return employee;
        }

        @Override
        public Optional<Employee> findById(int employeeId) {
            return Optional.ofNullable(rows.get(employeeId));
        }

        @Override
        public Optional<Employee> findByEmail(String email) {
            return rows.values().stream().filter(e -> e.getEmail().equals(email)).findFirst();
        }

        @Override
        public List<Employee> findAll() {
            return new ArrayList<>(rows.values());
        }

        @Override
        public boolean update(Employee employee) {
            if (!rows.containsKey(employee.getEmployeeId())) {
                return false;
            }
            rows.put(employee.getEmployeeId(), employee);
            return true;
        }

        @Override
        public boolean deleteById(int employeeId) {
            return rows.remove(employeeId) != null;
        }
    }
}
