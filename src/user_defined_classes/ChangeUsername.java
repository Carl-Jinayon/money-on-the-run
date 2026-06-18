package user_defined_classes;

import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;

public class ChangeUsername {
    
    /**
     * Changes the username for a user after verifying password
     * @param userId The ID of the user
     * @param currentPassword The user's current password for verification
     * @param newUsername The new username to set
     * @return true if username changed successfully, false otherwise
     */
    public static boolean changeUsername(int userId, String currentPassword, String newUsername) {
        
        // Validate new username format
        if (!isValidUsername(newUsername)) {
            return false;
        }
        
        // Check if username is already taken
        if (isUsernameTaken(newUsername)) {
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
            
            // Update the username AND clear session (logout user)
            String updateSql = "UPDATE users SET username = ?, session_token = NULL, session_expiry = NULL WHERE user_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setString(1, newUsername.toLowerCase());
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
     * Validates username format
     * @param username The username to validate
     * @return true if valid, false otherwise
     */
    private static boolean isValidUsername(String username) {
        // Username must be 3-20 characters, alphanumeric and underscore only
        return username != null && username.matches("^[a-zA-Z0-9_]{3,20}$");
    }
    
    /**
     * Checks if username is already taken
     * @param username The username to check
     * @return true if taken, false otherwise
     */
    public static boolean isUsernameTaken(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ? AND is_deleted = FALSE";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username.toLowerCase());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Gets username format requirements message
     * @return String message with username requirements
     */
    public static String getUsernameRequirements() {
        return "Username must be 3-20 characters and can only contain letters, numbers, and underscores.";
    }
}