package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SessionManager {

    /**
     * Returns username if a valid (non-expired) session exists.
     */
    public static String getValidSessionUser() {
        String sql = "SELECT username FROM users WHERE session_token IS NOT NULL AND session_expiry > NOW() AND is_deleted = 0 LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Simple helper for main()
     */
    public static boolean hasValidSession() {
        return getValidSessionUser() != null;
    }

    /**
     * Optional: clear all sessions (logout all users)
     */
    public static void clearAllSessions() {
        String sql = "UPDATE users SET session_token = NULL, session_expiry = NULL";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void logoutUser(String username) {
        String sql = "UPDATE users SET session_token = NULL, session_expiry = NULL WHERE username = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, username);
            pst.executeUpdate();
            System.out.println("Logout successful for: " + username);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static int[] getValidSessionUserWithId() {
        String sql = "SELECT user_id FROM users WHERE session_token IS NOT NULL AND session_expiry > NOW() AND is_deleted = FALSE LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return new int[]{rs.getInt("user_id")};
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static SessionInfo getValidSession() {
        String sql = "SELECT user_id, username FROM users WHERE session_token IS NOT NULL AND session_expiry > NOW() AND is_deleted = FALSE LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return new SessionInfo(rs.getString("username"), rs.getInt("user_id"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}