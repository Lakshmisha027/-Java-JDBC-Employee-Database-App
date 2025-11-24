/*
EmployeeJDBCApp.java
Single-file Java JDBC Employee Database App

Setup (MySQL example):
1. Create database and table in MySQL:

   CREATE DATABASE company_db;
   USE company_db;
   CREATE TABLE employees (
     id INT AUTO_INCREMENT PRIMARY KEY,
     name VARCHAR(100) NOT NULL,
     department VARCHAR(100),
     salary DOUBLE,
     email VARCHAR(150)
   );

2. Add MySQL JDBC driver to your project.
   - If using Maven, add dependency:

<dependency>
  <groupId>mysql</groupId>
  <artifactId>mysql-connector-java</artifactId>
  <version>8.1.0</version>
</dependency>

   - If compiling manually, include the connector JAR on the classpath.

Usage:
- Edit DB_URL, DB_USER, DB_PASSWORD below to match your environment.
- Compile:
    javac EmployeeJDBCApp.java
- Run:
    java -cp ".:path/to/mysql-connector-java.jar" EmployeeJDBCApp

This app demonstrates:
- JDBC Connection using DriverManager
- PreparedStatement for CRUD
- ResultSet reading
- Proper resource closing using try-with-resources
- Basic console menu for Add, View, Update, Delete, Search

*/

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class EmployeeJDBCApp {

    // ----- Configure these -----
    private static final String DB_URL = "jdbc:mysql://localhost:3306/company_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "password";
    // ---------------------------

    public static void main(String[] args) {
        System.out.println("=== Employee JDBC App ===");

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu();
                System.out.print("Choose an option: ");
                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1": addEmployee(scanner); break;
                    case "2": viewAllEmployees(); break;
                    case "3": updateEmployee(scanner); break;
                    case "4": deleteEmployee(scanner); break;
                    case "5": findEmployeeById(scanner); break;
                    case "6": running = false; System.out.println("Exiting. Goodbye!"); break;
                    default: System.out.println("Invalid option. Try again.");
                }
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n1) Add Employee");
        System.out.println("2) View All Employees");
        System.out.println("3) Update Employee");
        System.out.println("4) Delete Employee");
        System.out.println("5) Find Employee by ID");
        System.out.println("6) Exit\n");
    }

    // Add Employee
    private static void addEmployee(Scanner scanner) {
        System.out.println("-- Add Employee --");
        System.out.print("Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Department: ");
        String department = scanner.nextLine().trim();
        System.out.print("Salary: ");
        double salary = parseDoubleInput(scanner);
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();

        String sql = "INSERT INTO employees (name, department, salary, email) VALUES (?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement pst = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pst.setString(1, name);
            pst.setString(2, department);
            pst.setDouble(3, salary);
            pst.setString(4, email);

            int affected = pst.executeUpdate();
            if (affected == 0) {
                System.out.println("Insert failed, no rows affected.");
                return;
            }
            try (ResultSet keys = pst.getGeneratedKeys()) {
                if (keys.next()) {
                    int newId = keys.getInt(1);
                    System.out.println("Employee added with ID: " + newId);
                }
            }

        } catch (SQLException e) {
            System.err.println("SQL Error while adding employee: " + e.getMessage());
        }
    }

    // View all employees
    private static void viewAllEmployees() {
        System.out.println("-- All Employees --");
        String sql = "SELECT id, name, department, salary, email FROM employees ORDER BY id";

        try (Connection conn = getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            List<Employee> list = new ArrayList<>();
            while (rs.next()) {
                Employee e = new Employee(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("department"),
                        rs.getDouble("salary"),
                        rs.getString("email")
                );
                list.add(e);
            }

            if (list.isEmpty()) {
                System.out.println("No employees found.");
            } else {
                for (Employee e : list) System.out.println(e);
            }

        } catch (SQLException ex) {
            System.err.println("SQL Error while fetching employees: " + ex.getMessage());
        }
    }

    // Update employee
    private static void updateEmployee(Scanner scanner) {
        System.out.println("-- Update Employee --");
        System.out.print("Enter Employee ID to update: ");
        int id = parseIntInput(scanner);

        // Check exists
        Employee existing = findById(id);
        if (existing == null) {
            System.out.println("Employee with ID " + id + " not found.");
            return;
        }
        System.out.println("Current: " + existing);

        System.out.print("New name (leave blank to keep): ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) name = existing.getName();

        System.out.print("New department (leave blank to keep): ");
        String dept = scanner.nextLine().trim();
        if (dept.isEmpty()) dept = existing.getDepartment();

        System.out.print("New salary (leave blank to keep): ");
        String salaryLine = scanner.nextLine().trim();
        double salary = existing.getSalary();
        if (!salaryLine.isEmpty()) {
            try { salary = Double.parseDouble(salaryLine); } catch (NumberFormatException nfe) { System.out.println("Invalid salary input, keeping previous value."); }
        }

        System.out.print("New email (leave blank to keep): ");
        String email = scanner.nextLine().trim();
        if (email.isEmpty()) email = existing.getEmail();

        String sql = "UPDATE employees SET name = ?, department = ?, salary = ?, email = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, name);
            pst.setString(2, dept);
            pst.setDouble(3, salary);
            pst.setString(4, email);
            pst.setInt(5, id);

            int updated = pst.executeUpdate();
            if (updated > 0) System.out.println("Employee updated.");
            else System.out.println("No rows updated.");

        } catch (SQLException ex) {
            System.err.println("SQL Error while updating employee: " + ex.getMessage());
        }
    }

    // Delete employee
    private static void deleteEmployee(Scanner scanner) {
        System.out.println("-- Delete Employee --");
        System.out.print("Enter Employee ID to delete: ");
        int id = parseIntInput(scanner);

        String sql = "DELETE FROM employees WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, id);
            int deleted = pst.executeUpdate();
            if (deleted > 0) System.out.println("Employee deleted.");
            else System.out.println("Employee not found or already deleted.");

        } catch (SQLException ex) {
            System.err.println("SQL Error while deleting employee: " + ex.getMessage());
        }
    }

    // Find by ID (interactive)
    private static void findEmployeeById(Scanner scanner) {
        System.out.println("-- Find Employee --");
        System.out.print("Enter Employee ID: ");
        int id = parseIntInput(scanner);
        Employee e = findById(id);
        if (e == null) System.out.println("Not found.");
        else System.out.println(e);
    }

    // Helper: find by ID (non-interactive)
    private static Employee findById(int id) {
        String sql = "SELECT id, name, department, salary, email FROM employees WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, id);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return new Employee(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("department"),
                            rs.getDouble("salary"),
                            rs.getString("email")
                    );
                }
            }
        } catch (SQLException ex) {
            System.err.println("SQL Error while searching employee: " + ex.getMessage());
        }
        return null;
    }

    // Connection helper
    private static Connection getConnection() throws SQLException {
        // Load driver class explicitly (optional for newer JDBC, but shown for clarity)
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            // If driver not found, the DriverManager will also try to load via service provider.
            System.err.println("MySQL JDBC driver not found on classpath. Make sure the connector jar is added.");
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    // Parsing helpers
    private static int parseIntInput(Scanner scanner) {
        while (true) {
            String line = scanner.nextLine().trim();
            try { return Integer.parseInt(line); }
            catch (NumberFormatException e) { System.out.print("Invalid integer. Try again: "); }
        }
    }

    private static double parseDoubleInput(Scanner scanner) {
        while (true) {
            String line = scanner.nextLine().trim();
            try { return Double.parseDouble(line); }
            catch (NumberFormatException e) { System.out.print("Invalid number. Try again: "); }
        }
    }

    // Simple Employee POJO
    static class Employee {
        private int id;
        private String name;
        private String department;
        private double salary;
        private String email;

        public Employee(int id, String name, String department, double salary, String email) {
            this.id = id; this.name = name; this.department = department; this.salary = salary; this.email = email;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getDepartment() { return department; }
        public double getSalary() { return salary; }
        public String getEmail() { return email; }

        @Override
        public String toString() {
            return String.format("[ID=%d] %s | Dept: %s | Salary: %.2f | Email: %s", id, name, department, salary, email);
        }
    }
}
