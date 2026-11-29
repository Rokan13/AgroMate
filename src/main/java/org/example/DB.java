package org.example;

import java.security.MessageDigest;
import java.sql.*;

public class DB {
    // XAMPP default: user root, empty password. If you set a password, change PASS below.
    static final String URL = "jdbc:mysql://localhost:3306/agromate_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    static final String USER = "root", PASS = "";

    static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    // creates the login table if it is missing, plus a default admin (admin / admin123)
    static void init() throws SQLException {
        try (Connection c = get(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS login_user (" +
                    "user_id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) UNIQUE NOT NULL, " +
                    "full_name VARCHAR(100) NOT NULL, password_hash CHAR(64) NOT NULL, " +
                    "role ENUM('admin','user') NOT NULL DEFAULT 'user') DEFAULT CHARSET=utf8mb4");
            ResultSet r = s.executeQuery("SELECT 1 FROM login_user WHERE role='admin' LIMIT 1");
            if (!r.next()) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO login_user (username, full_name, password_hash, role) VALUES ('admin','Administrator',?,'admin')")) {
                    ps.setString(1, hash("admin123"));
                    ps.executeUpdate();
                }
            }
        }
    }

    static String hash(String p) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(p.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}