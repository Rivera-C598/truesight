package com.truesight.core;

public class User {
    private int id;
    private String empId;
    private String passwordHash;
    private String firstName;
    private String lastName;
    private String role; // Storing role name directly for simplicity
    private String department; // Storing department code directly for simplicity

    public User(int id, String empId, String passwordHash, String firstName, String lastName, String role, String department) {
        this.id = id;
        this.empId = empId;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
        this.department = department;
    }

    public User(String empId, String passwordHash, String firstName, String lastName, String role, String department) {
        this.empId = empId;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
        this.department = department;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getEmpId() { return empId; }
    public void setEmpId(String empId) { this.empId = empId; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
