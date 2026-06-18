package user_defined_classes;

import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;

public class ChangeRecoveryCode {
    
    /**
     * Changes the recovery code for a user after verifying password
     * @param userId The ID of the user
     * @param currentPassword The user's current password for verification
     * @param newRecoveryCode The new recovery code to set
     * @param confirmRecoveryCode Confirmation of the new recovery code
     * @return true if recovery code changed successfully, false otherwise
     */
    public static boolean changeRecoveryCode(int userId, String currentPassword, String newRecoveryCode, String confirmRecoveryCode) {
        
        // Check if recovery code and confirm code match
        if (!newRecoveryCode.equals(confirmRecoveryCode)) {
            return false;
        }
        
        // Validate recovery code format
        if (!isValidRecoveryCode(newRecoveryCode)) {
            return false;
        }
        
        try (Connection conn = DatabaseConfig.getConnection()) {
            
            // First, verify the user's password
            String getPasswordSql = "SELECT password_hash FROM users WHERE user_id = ? AND is_deleted = FALSE";
            try (PreparedStatement pstmt = conn.prepareStatement(getPasswordSql)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    
                    // Verify password
                    if (!BCrypt.checkpw(currentPassword, storedHash)) {
                        return false; // Password incorrect
                    }
                } else {
                    return false; // User not found
                }
            }
            
            // Hash the new recovery code
            String hashedRecoveryCode = BCrypt.hashpw(newRecoveryCode, BCrypt.gensalt());
            
            // Update the recovery code only (NO session clearing)
            String updateSql = "UPDATE users SET reset_code_hash = ? WHERE user_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setString(1, hashedRecoveryCode);
                pstmt.setInt(2, userId);
                
                int rowsAffected = pstmt.executeUpdate();
                return rowsAffected > 0;
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Validates recovery code format
     * @param recoveryCode The recovery code to validate
     * @return true if valid, false otherwise
     */
    private static boolean isValidRecoveryCode(String recoveryCode) {
        // Recovery code must be at least 6 characters
        return recoveryCode != null && recoveryCode.length() >= 6;
    }
    
    /**
     * Verifies if a recovery code is correct for a user
     * @param userId The ID of the user
     * @param recoveryCode The recovery code to verify
     * @return true if correct, false otherwise
     */
    public static boolean verifyRecoveryCode(int userId, String recoveryCode) {
        String sql = "SELECT reset_code_hash FROM users WHERE user_id = ? AND is_deleted = FALSE";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                String storedHash = rs.getString("reset_code_hash");
                if (storedHash != null) {
                    return BCrypt.checkpw(recoveryCode, storedHash);
                }
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Gets recovery code requirements message
     * @return String message with recovery code requirements
     */
    public static String getRecoveryCodeRequirements() {
        return "Recovery code must be at least 6 characters long.";
    }
}