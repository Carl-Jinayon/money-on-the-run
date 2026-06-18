package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class UserProfileManager {
    
    // ==================== GETTERS ====================
    
    /**
     * Get username by user ID
     */
    public static String getUsername(int userId) {
        String sql = "SELECT username FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("username");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get password hash by user ID
     */
    public static String getPasswordHash(int userId) {
        String sql = "SELECT password_hash FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("password_hash");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get reset code hash by user ID
     */
    public static String getResetCodeHash(int userId) {
        String sql = "SELECT reset_code_hash FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("reset_code_hash");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get display name by user ID
     */
    public static String getDisplayName(int userId) {
        String sql = "SELECT display_name FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("display_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get first name by user ID
     */
    public static String getFirstName(int userId) {
        String sql = "SELECT first_name FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("first_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get last name by user ID
     */
    public static String getLastName(int userId) {
        String sql = "SELECT last_name FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("last_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get gender by user ID
     */
    public static String getGender(int userId) {
        String sql = "SELECT gender FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("gender");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    /**
     * Get all user data at once
     */
    public static Map<String, Object> getAllUserData(int userId) {
        String sql = "SELECT username, password_hash, reset_code_hash, display_name, first_name, last_name, gender FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> userData = new HashMap<>();
                    userData.put("username", rs.getString("username"));
                    userData.put("password_hash", rs.getString("password_hash"));
                    userData.put("reset_code_hash", rs.getString("reset_code_hash"));
                    userData.put("display_name", rs.getString("display_name"));
                    userData.put("first_name", rs.getString("first_name"));
                    userData.put("last_name", rs.getString("last_name"));
                    userData.put("gender", rs.getString("gender"));
                    return userData;
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    // ==================== SETTERS ====================
    
    public static boolean updateUsername(int userId, String newUsername) {
        String sql = "UPDATE users SET username = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newUsername);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updatePassword(int userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newPasswordHash);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updateResetCode(int userId, String resetCodeHash) {
        String sql = "UPDATE users SET reset_code_hash = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, resetCodeHash);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean clearResetCode(int userId) {
        String sql = "UPDATE users SET reset_code_hash = NULL WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updateDisplayName(int userId, String displayName) {
        String sql = "UPDATE users SET display_name = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, displayName);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updateFirstName(int userId, String firstName) {
        String sql = "UPDATE users SET first_name = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, firstName);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updateLastName(int userId, String lastName) {
        String sql = "UPDATE users SET last_name = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, lastName);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updateGender(int userId, String gender) {
        String sql = "UPDATE users SET gender = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, gender);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
    
    public static boolean updateMultipleFields(int userId, String displayName, String firstName, String lastName, String gender) {
        String sql = "UPDATE users SET display_name = ?, first_name = ?, last_name = ?, gender = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, displayName);
            pstmt.setString(2, firstName);
            pstmt.setString(3, lastName);
            pstmt.setString(4, gender);
            pstmt.setInt(5, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
}
