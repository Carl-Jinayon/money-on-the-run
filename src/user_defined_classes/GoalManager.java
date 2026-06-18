package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GoalManager {

    // ==================== GOAL CRUD OPERATIONS ====================

    /**
     * Create a new goal for a user (only one active goal allowed)
     */
    public static boolean createGoal(int userId, String goalName, double targetAmount, LocalDate startDate, LocalDate endDate) {
        if (hasActiveGoal(userId)) {
            return false;
        }

        String sql = "INSERT INTO user_goals (user_id, goal_name, target_amount, start_date, end_date, status) VALUES (?, ?, ?, ?, ?, 'active')";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, goalName);
            pstmt.setDouble(3, targetAmount);
            pstmt.setDate(4, Date.valueOf(startDate));
            pstmt.setDate(5, Date.valueOf(endDate));

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Check if user has an active goal
     */
    public static boolean hasActiveGoal(int userId) {
        String sql = "SELECT COUNT(*) FROM user_goals WHERE user_id = ? AND status = 'active' AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Get the current active goal for a user
     */
    public static GoalData getActiveGoal(int userId) {
        String sql = "SELECT * FROM user_goals WHERE user_id = ? AND status = 'active' AND is_deleted = FALSE LIMIT 1";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    GoalData goal = new GoalData();
                    goal.goalId = rs.getInt("goal_id");
                    goal.userId = rs.getInt("user_id");
                    goal.goalName = rs.getString("goal_name");
                    goal.targetAmount = rs.getDouble("target_amount");
                    goal.startDate = rs.getDate("start_date").toLocalDate();
                    goal.endDate = rs.getDate("end_date").toLocalDate();
                    goal.status = rs.getString("status");
                    return goal;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Cancel the active goal
     */
    public static boolean cancelGoal(int userId) {
        String sql = "UPDATE user_goals SET status = 'cancelled' WHERE user_id = ? AND status = 'active'";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Complete the active goal (called when end date is reached)
     */
    public static boolean completeGoal(int userId) {
        String sql = "UPDATE user_goals SET status = 'completed' WHERE user_id = ? AND status = 'active' AND end_date <= CURRENT_DATE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get all completed goals for a user (history)
     */
    public static List<GoalData> getCompletedGoals(int userId) {
        List<GoalData> goals = new ArrayList<>();
        String sql = "SELECT * FROM user_goals WHERE user_id = ? AND status IN ('completed', 'cancelled') AND is_deleted = FALSE ORDER BY end_date DESC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    GoalData goal = new GoalData();
                    goal.goalId = rs.getInt("goal_id");
                    goal.userId = rs.getInt("user_id");
                    goal.goalName = rs.getString("goal_name");
                    goal.targetAmount = rs.getDouble("target_amount");
                    goal.startDate = rs.getDate("start_date").toLocalDate();
                    goal.endDate = rs.getDate("end_date").toLocalDate();
                    goal.status = rs.getString("status");
                    goals.add(goal);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return goals;
    }

    /**
     * Get total savings within a date range
     */
    public static double getTotalSavingsBetweenDates(int userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT SUM(emergency + goals + debt_paydown + unallocated_money) as total_savings FROM expense_reports WHERE user_id = ? AND current_date_stamp BETWEEN ? AND ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setDate(2, Date.valueOf(startDate));
            pstmt.setDate(3, Date.valueOf(endDate));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_savings");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * Get total allowance within a date range
     */
    public static double getTotalAllowanceBetweenDates(int userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT SUM(allowance) as total_allowance FROM expense_reports WHERE user_id = ? AND current_date_stamp BETWEEN ? AND ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setDate(2, Date.valueOf(startDate));
            pstmt.setDate(3, Date.valueOf(endDate));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_allowance");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * Get total expenses within a date range
     */
    public static double getTotalExpensesBetweenDates(int userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT SUM(essential + food + transportation + healthcare + cravings + personal_care + shoppings + others) as total_expenses FROM expense_reports WHERE user_id = ? AND current_date_stamp BETWEEN ? AND ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setDate(2, Date.valueOf(startDate));
            pstmt.setDate(3, Date.valueOf(endDate));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_expenses");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // Data class
    public static class GoalData {
        public int goalId;
        public int userId;
        public String goalName;
        public double targetAmount;
        public LocalDate startDate;
        public LocalDate endDate;
        public String status;

        public boolean isCompleted() {
            return "completed".equals(status);
        }

        public boolean isCancelled() {
            return "cancelled".equals(status);
        }

        public boolean isActive() {
            return "active".equals(status);
        }
    }
}