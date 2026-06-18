package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;

public class ReportStatusChecker {

    /**
     * Checks if the user has already submitted a report today
     */
    public static boolean hasSubmittedReportToday(int userId) {
        String sql = "SELECT COUNT(*) FROM expense_reports WHERE user_id = ? AND current_date_stamp = CURRENT_DATE AND is_deleted = FALSE";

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
     * Checks if the user has already submitted a report today using LocalDate
     */
    public static boolean hasSubmittedReportTodayAlternative(int userId) {
        LocalDate today = LocalDate.now();
        String sql = "SELECT COUNT(*) FROM expense_reports WHERE user_id = ? AND current_date_stamp = ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setDate(2, Date.valueOf(today));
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
     * Gets the last submission date for the user
     */
    public static LocalDate getLastReportDate(int userId) {
        String sql = "SELECT MAX(current_date_stamp) as last_date FROM expense_reports WHERE user_id = ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Date lastDate = rs.getDate("last_date");
                    if (lastDate != null) {
                        return lastDate.toLocalDate();
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Gets reports for a specific date
     */
    public static boolean hasReportOnDate(int userId, LocalDate date) {
        String sql = "SELECT COUNT(*) FROM expense_reports WHERE user_id = ? AND current_date_stamp = ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setDate(2, Date.valueOf(date));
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
     * Gets report count for a user
     */
    public static int getTotalReportCount(int userId) {
        String sql = "SELECT COUNT(*) FROM expense_reports WHERE user_id = ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * Checks if the user can submit a report (returns message with reason)
     */
    public static String canSubmitReportMessage(int userId) {
        if (hasSubmittedReportToday(userId)) {
            LocalDate lastDate = getLastReportDate(userId);
            return "You have already submitted a report for today (" + (lastDate != null ? lastDate : "today") + "). Please try again tomorrow.";
        }
        return "You can submit a report for today.";
    }

    /**
     * Inserts a new expense report
     */
    public static boolean insertExpenseReport(int userId, java.util.Map<String, Double> expenseData) {
        String sql = "INSERT INTO expense_reports (" +
                     "user_id, current_date_stamp, allowance, essential, food, transportation, " +
                     "healthcare, cravings, personal_care, shopping, emergency, " +
                     "goals, debt_paydown, others, unallocated_money) " +
                     "VALUES (?, CURRENT_DATE, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            double allowance = expenseData.getOrDefault("allowance", 0.0);
            double essential = expenseData.getOrDefault("essential", 0.0);
            double food = expenseData.getOrDefault("food", 0.0);
            double transportation = expenseData.getOrDefault("transportation", 0.0);
            double healthcare = expenseData.getOrDefault("healthcare", 0.0);
            double cravings = expenseData.getOrDefault("cravings", 0.0);
            double personal_care = expenseData.getOrDefault("personal_care", 0.0);
            double shopping = expenseData.getOrDefault("shopping", 0.0);
            double emergency = expenseData.getOrDefault("emergency", 0.0);
            double goals = expenseData.getOrDefault("goals", 0.0);
            double debt_paydown = expenseData.getOrDefault("debt_paydown", 0.0);
            double others = expenseData.getOrDefault("others", 0.0);

            double unallocated = allowance - (essential + food + transportation + healthcare + cravings + personal_care + shopping + emergency + goals + debt_paydown + others);

            pstmt.setInt(1, userId);
            pstmt.setDouble(2, allowance);
            pstmt.setDouble(3, essential);
            pstmt.setDouble(4, food);
            pstmt.setDouble(5, transportation);
            pstmt.setDouble(6, healthcare);
            pstmt.setDouble(7, cravings);
            pstmt.setDouble(8, personal_care);
            pstmt.setDouble(9, shopping);
            pstmt.setDouble(10, emergency);
            pstmt.setDouble(11, goals);
            pstmt.setDouble(12, debt_paydown);
            pstmt.setDouble(13, others);
            pstmt.setDouble(14, unallocated);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    /**
     * Updates an existing expense report for today
     */
    public static boolean updateTodayExpenseReport(int userId, java.util.Map<String, Double> expenseData) {
        String sql = "UPDATE expense_reports SET " +
                     "allowance = ?, essential = ?, food = ?, transportation = ?, " +
                     "healthcare = ?, cravings = ?, personal_care = ?, shopping = ?, " +
                     "emergency = ?, goals = ?, debt_paydown = ?, others = ?, unallocated_money = ? " +
                     "WHERE user_id = ? AND current_date_stamp = CURRENT_DATE AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            double allowance = expenseData.getOrDefault("allowance", 0.0);
            double essential = expenseData.getOrDefault("essential", 0.0);
            double food = expenseData.getOrDefault("food", 0.0);
            double transportation = expenseData.getOrDefault("transportation", 0.0);
            double healthcare = expenseData.getOrDefault("healthcare", 0.0);
            double cravings = expenseData.getOrDefault("cravings", 0.0);
            double personal_care = expenseData.getOrDefault("personal_care", 0.0);
            double shopping = expenseData.getOrDefault("shopping", 0.0);
            double emergency = expenseData.getOrDefault("emergency", 0.0);
            double goals = expenseData.getOrDefault("goals", 0.0);
            double debt_paydown = expenseData.getOrDefault("debt_paydown", 0.0);
            double others = expenseData.getOrDefault("others", 0.0);
            
            double unallocated = allowance - (essential + food + transportation + healthcare + cravings + personal_care + shopping + emergency + goals + debt_paydown + others);

            pstmt.setDouble(1, allowance);
            pstmt.setDouble(2, essential);
            pstmt.setDouble(3, food);
            pstmt.setDouble(4, transportation);
            pstmt.setDouble(5, healthcare);
            pstmt.setDouble(6, cravings);
            pstmt.setDouble(7, personal_care);
            pstmt.setDouble(8, shopping);
            pstmt.setDouble(9, emergency);
            pstmt.setDouble(10, goals);
            pstmt.setDouble(11, debt_paydown);
            pstmt.setDouble(12, others);
            pstmt.setDouble(13, unallocated);
            pstmt.setInt(14, userId);

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}