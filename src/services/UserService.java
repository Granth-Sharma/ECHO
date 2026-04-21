package services;

import models.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class UserService {

    public static void registerUser(String fullName, String mobile, String email, String rawPassword) throws Exception {
        try (Connection conn = DatabaseService.getConnection()) {
            // Check if email is already registered
            String checkSql = "SELECT id FROM users WHERE email = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, email);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        throw new IllegalArgumentException("An account with this email already exists.");
                    }
                }
            }

            // Server-side validation
            if (rawPassword == null || rawPassword.length() < 6) {
                throw new IllegalArgumentException("Password must be at least 6 characters.");
            }
            if (!rawPassword.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
                throw new IllegalArgumentException("Password must include at least one special character.");
            }

            // Hash password
            String hashedPassword = BCrypt.hashpw(rawPassword, BCrypt.gensalt());

            // Insert new user
            String insertSql = "INSERT INTO users (full_name, mobile, email, password) VALUES (?, ?, ?, ?)";
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, fullName);
                insertStmt.setString(2, mobile);
                insertStmt.setString(3, email);
                insertStmt.setString(4, hashedPassword);
                insertStmt.executeUpdate();
            }
        }
    }

    public static User loginUser(String email, String rawPassword) throws Exception {
        try (Connection conn = DatabaseService.getConnection()) {
            String sql = "SELECT id, full_name, mobile, email, password, created_at FROM users WHERE email = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, email);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Invalid email or password.");
                    }

                    String storedHash = rs.getString("password");
                    if (!BCrypt.checkpw(rawPassword, storedHash)) {
                        throw new IllegalArgumentException("Invalid email or password.");
                    }

                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setFullName(rs.getString("full_name"));
                    user.setMobile(rs.getString("mobile"));
                    user.setEmail(rs.getString("email"));
                    user.setCreatedAt(rs.getTimestamp("created_at"));
                    return user;
                }
            }
        }
    }
}
