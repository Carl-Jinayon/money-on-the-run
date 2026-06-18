package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;
import javax.swing.JOptionPane;
import org.mindrot.jbcrypt.BCrypt;

public class SignIn {

    /**
     * Authenticates a user and returns their user ID.
     * Returns -1 if authentication fails.
     */
    public static int authenticate(String username, String password, boolean rememberMe) {
        try (Connection conn = DatabaseConfig.getConnection()) {
            // 1. Get user info
            String sql = "SELECT user_id, password_hash FROM users WHERE username = ? AND is_deleted = FALSE";
            int userId = -1;
            String storedHash = null;

            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setString(1, username);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        userId = rs.getInt("user_id");
                        storedHash = rs.getString("password_hash");
                    } else {
                        JOptionPane.showMessageDialog(null, "User not found");
                        return -1;
                    }
                }
            }

            // 2. Verify password
            if (!BCrypt.checkpw(password, storedHash)) {
                JOptionPane.showMessageDialog(null, "Invalid Password");
                return -1;
            }

            // 3. Session logic
            if (rememberMe) {
                String token = UUID.randomUUID().toString();
                LocalDateTime expiry = LocalDateTime.now().plusDays(7);
                String updateSql = "UPDATE users SET session_token = ?, session_expiry = ? WHERE username = ?";
                try (PreparedStatement updatePst = conn.prepareStatement(updateSql)) {
                    updatePst.setString(1, token);
                    updatePst.setTimestamp(2, Timestamp.valueOf(expiry));
                    updatePst.setString(3, username);
                    updatePst.executeUpdate();
                }
            } else {
                String clearSql = "UPDATE users SET session_token = NULL, session_expiry = NULL WHERE username = ?";
                try (PreparedStatement clearPst = conn.prepareStatement(clearSql)) {
                    clearPst.setString(1, username);
                    clearPst.executeUpdate();
                }
            }

            return userId; // Success
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Database Error: " + e.getMessage());
            return -1;
        }
    }
}