package com.example.ems.main;

import com.example.ems.dao.EmployeeDAOImpl;
import com.example.ems.dto.EmployeeRequestDTO;
import com.example.ems.dto.EmployeeResponseDTO;
import com.example.ems.exception.DatabaseException;
import com.example.ems.exception.EmployeeNotFoundException;
import com.example.ems.exception.InvalidEmployeeDataException;
import com.example.ems.service.EmployeeService;
import com.example.ems.service.EmployeeServiceImpl;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Console menu. The only class that talks to the user; all real work is delegated to the service.
 * This is also where exceptions finally get caught and shown as friendly messages.
 */
public class Main {

    private static final String ROW_FORMAT = "%-5s %-22s %-30s %-16s %14s  %s%n";

    public static void main(String[] args) {
        // Wire the layers together by hand: Service -> DAO.
        EmployeeService service = new EmployeeServiceImpl(new EmployeeDAOImpl());

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu();
                String choice = prompt(scanner, "Choose an option: ").trim();
                running = handleChoice(choice, service, scanner);
            }
        } catch (NoSuchElementException e) {
            // Happens when standard input is closed (for example a container started without -it).
            System.out.println("\nNo more input available. Exiting.");
        }
    }

    /** @return false when the user chose Exit */
    private static boolean handleChoice(String choice, EmployeeService service, Scanner scanner) {
        try {
            switch (choice) {
                case "1" -> addEmployee(service, scanner);
                case "2" -> viewAllEmployees(service);
                case "3" -> findEmployee(service, scanner);
                case "4" -> updateEmployee(service, scanner);
                case "5" -> deleteEmployee(service, scanner);
                case "6" -> {
                    System.out.println("Goodbye!");
                    return false;
                }
                default -> System.out.println("Please enter a number from 1 to 6.");
            }
        } catch (InvalidEmployeeDataException | EmployeeNotFoundException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (DatabaseException e) {
            System.out.println("Database error: " + e.getMessage());
            if (e.getCause() != null) {
                System.out.println("Reason: " + e.getCause().getMessage());
            }
        }
        return true;
    }

    private static void addEmployee(EmployeeService service, Scanner scanner) {
        EmployeeRequestDTO request = readEmployeeDetails(scanner);
        EmployeeResponseDTO created = service.addEmployee(request);
        System.out.println("Employee added with id " + created.getEmployeeId());
    }

    private static void viewAllEmployees(EmployeeService service) {
        List<EmployeeResponseDTO> employees = service.getAllEmployees();
        if (employees.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }
        printHeader();
        employees.forEach(Main::printRow);
    }

    private static void findEmployee(EmployeeService service, Scanner scanner) {
        int id = readInt(scanner, "Employee id: ");
        EmployeeResponseDTO employee = service.getEmployeeById(id);
        printHeader();
        printRow(employee);
    }

    private static void updateEmployee(EmployeeService service, Scanner scanner) {
        int id = readInt(scanner, "Id of the employee to update: ");
        EmployeeRequestDTO request = readEmployeeDetails(scanner);
        service.updateEmployee(id, request);
        System.out.println("Employee " + id + " updated.");
    }

    private static void deleteEmployee(EmployeeService service, Scanner scanner) {
        int id = readInt(scanner, "Id of the employee to delete: ");
        service.deleteEmployee(id);
        System.out.println("Employee " + id + " deleted.");
    }

    // ---------- input helpers ----------

    private static EmployeeRequestDTO readEmployeeDetails(Scanner scanner) {
        String name = prompt(scanner, "Name: ");
        String email = prompt(scanner, "Email: ");
        String department = prompt(scanner, "Department: ");
        BigDecimal salary = readSalary(scanner);
        return new EmployeeRequestDTO(name, email, department, salary);
    }

    private static String prompt(Scanner scanner, String label) {
        System.out.print(label);
        return scanner.nextLine();
    }

    private static int readInt(Scanner scanner, String label) {
        while (true) {
            String text = prompt(scanner, label).trim();
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private static BigDecimal readSalary(Scanner scanner) {
        while (true) {
            String text = prompt(scanner, "Salary: ").trim();
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number such as 55000 or 55000.50.");
            }
        }
    }

    // ---------- output helpers ----------

    private static void printMenu() {
        System.out.println();
        System.out.println("=== Employee Management System ===");
        System.out.println("1. Add Employee");
        System.out.println("2. View All Employees");
        System.out.println("3. Find Employee");
        System.out.println("4. Update Employee");
        System.out.println("5. Delete Employee");
        System.out.println("6. Exit");
    }

    private static void printHeader() {
        System.out.printf(ROW_FORMAT, "ID", "Name", "Email", "Department", "Salary", "Created At");
    }

    private static void printRow(EmployeeResponseDTO e) {
        System.out.printf(ROW_FORMAT, e.getEmployeeId(), e.getName(), e.getEmail(),
                e.getDepartment(), e.getSalary().toPlainString(), e.getCreatedAt());
    }
}
