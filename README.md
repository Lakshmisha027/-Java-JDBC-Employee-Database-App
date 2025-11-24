Employee JDBC Database App

A simple Java console application that connects to a MySQL database using JDBC and performs basic CRUD operations (Add, View, Update, Delete) on an Employee table.

🚀 Features

Connect to MySQL using JDBC

Add new employees

View all employees

Update existing records

Delete employees

Search employee by ID

Uses PreparedStatement, ResultSet, and proper resource closing

📦 Requirements

Java 8+

MySQL Server

MySQL JDBC Driver (mysql-connector-java)

VS Code / IntelliJ / Terminal

🛠 Setup

Create database & table:

CREATE DATABASE company_db;
USE company_db;
CREATE TABLE employees (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100),
  department VARCHAR(100),
  salary DOUBLE,
  email VARCHAR(150)
);


Update DB credentials in the Java file:

DB_URL = "jdbc:mysql://localhost:3306/company_db";
DB_USER = "root";
DB_PASSWORD = "your-password";


Compile & Run:

javac EmployeeJDBCApp.java
java -cp .:mysql-connector-java.jar EmployeeJDBCApp

📁 Project Structure
EmployeeJDBCApp.java
README.md