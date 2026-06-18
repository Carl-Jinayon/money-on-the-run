package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.mindrot.jbcrypt.BCrypt;

public class ResetPassword {

    public static boolean resetPassword(String username, String resetCode, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword) || !isStrongPassword(newPassword)) {
            return false;
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            // 1. Verify reset code
            String getCodeSql = "SELECT user_id, reset_code_hash FROM users WHERE username = ? AND is_deleted = FALSE";
            int userId = -1;
            try (PreparedStatement pstmt = conn.prepareStatement(getCodeSql)) {
                pstmt.setString(1, username);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        String storedResetCodeHash = rs.getString("reset_code_hash");
                        userId = rs.getInt("user_id");
                        if (storedResetCodeHash == null || !BCrypt.checkpw(resetCode, storedResetCodeHash)) {
                            return false;
                        }
                    } else {
                        return false;
                    }
                }
            }

            // 2. Update password
            String hashedPassword = BCrypt.hashpw(newPassword, BCrypt.gensalt());
            String updateSql = "UPDATE users SET password_hash = ?, reset_code_hash = ?, session_token = NULL, session_expiry = NULL WHERE user_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                String hashedResetCode = BCrypt.hashpw(resetCode, BCrypt.gensalt());
                pstmt.setString(1, hashedPassword);
                pstmt.setString(2, hashedResetCode);
                pstmt.setInt(3, userId);
                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static boolean isStrongPassword(String password) {
        return password != null && password.length() >= 8 &&
               password.matches(".*[A-Z].*") &&
               password.matches(".*[a-z].*") &&
               password.matches(".*[0-9].*") &&
               password.matches(".*[!@#$%^&*(),.?\":{}|<>].*");
    }
}