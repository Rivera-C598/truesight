package com.truesight.core;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuthService {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/truesight";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; // Default XAMPP password is empty

    private Argon2 argon2 = Argon2Factory.create();

    public User login(String empId, String password) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT u.*, r.name as role_name, d.code as dept_code " +
                         "FROM users u " +
                         "LEFT JOIN roles r ON u.role_id = r.id " +
                         "LEFT JOIN departments d ON u.department_id = d.id " +
                         "WHERE u.emp_id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, empId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                if (argon2.verify(storedHash, password.toCharArray())) {
                    return new User(
                        rs.getInt("id"),
                        rs.getString("emp_id"),
                        storedHash,
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("role_name"),
                        rs.getString("dept_code")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean register(User user, String password) {
        String hash = argon2.hash(10, 65536, 1, password.toCharArray());
        user.setPasswordHash(hash);

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            // First get role and department IDs
            int roleId = getRoleId(conn, user.getRole());
            int deptId = getDepartmentId(conn, user.getDepartment());

            String sql = "INSERT INTO users (emp_id, password_hash, first_name, last_name, role_id, department_id) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, user.getEmpId());
            stmt.setString(2, hash);
            stmt.setString(3, user.getFirstName());
            stmt.setString(4, user.getLastName());
            stmt.setInt(5, roleId);
            stmt.setInt(6, deptId);

            int rows = stmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private int getRoleId(Connection conn, String roleName) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement("SELECT id FROM roles WHERE name = ?");
        stmt.setString(1, roleName);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) return rs.getInt("id");
        return 1; // Default to some ID or handle error
    }

    private int getDepartmentId(Connection conn, String deptCode) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement("SELECT id FROM departments WHERE code = ?");
        stmt.setString(1, deptCode);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) return rs.getInt("id");
        return 1; // Default
    }
}
