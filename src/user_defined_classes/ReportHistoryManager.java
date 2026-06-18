package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportHistoryManager {

    /**
     * Get report for a specific date (returns null if no report)
     */
    public static Map<String, Object> getReportByDate(int userId, LocalDate date) {
        String sql = "SELECT * FROM expense_reports WHERE user_id = ? AND current_date_stamp = ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setDate(2, java.sql.Date.valueOf(date));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> report = new HashMap<>();
                    report.put("report_id", rs.getInt("report_id"));
                    report.put("current_date_stamp", rs.getDate("current_date_stamp"));
                    report.put("allowance", rs.getDouble("allowance"));
                    report.put("essential", rs.getDouble("essential"));
                    report.put("food", rs.getDouble("food"));
                    report.put("transportation", rs.getDouble("transportation"));
                    report.put("healthcare", rs.getDouble("healthcare"));
                    report.put("cravings", rs.getDouble("cravings"));
                    report.put("personal_care", rs.getDouble("personal_care"));
                    report.put("shoppings", rs.getDouble("shoppings"));
                    report.put("emergency", rs.getDouble("emergency"));
                    report.put("goals", rs.getDouble("goals"));
                    report.put("debt_paydown", rs.getDouble("debt_paydown"));
                    report.put("others", rs.getDouble("others"));
                    report.put("unallocated_money", rs.getDouble("unallocated_money"));
                    return report;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Get reports for date range including missing dates (returns all dates in range)
     */
    public static List<ReportDayData> getReportsForDateRangeWithMissing(int userId, LocalDate startDate, LocalDate endDate) {
        List<ReportDayData> result = new ArrayList<>();

        // Query 1: active reports
        String sql = "SELECT * FROM expense_reports WHERE user_id = ? "
                   + "AND current_date_stamp BETWEEN ? AND ? AND is_deleted = FALSE "
                   + "ORDER BY current_date_stamp DESC";
        Map<LocalDate, Map<String, Object>> existingReports = new HashMap<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setDate(2, java.sql.Date.valueOf(startDate));
            pstmt.setDate(3, java.sql.Date.valueOf(endDate));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    LocalDate date = rs.getDate("current_date_stamp").toLocalDate();
                    Map<String, Object> report = new HashMap<>();
                    report.put("report_id",          rs.getInt("report_id"));
                    report.put("current_date_stamp",  rs.getDate("current_date_stamp"));
                    report.put("allowance",           rs.getDouble("allowance"));
                    report.put("essential",           rs.getDouble("essential"));
                    report.put("food",                rs.getDouble("food"));
                    report.put("transportation",      rs.getDouble("transportation"));
                    report.put("healthcare",          rs.getDouble("healthcare"));
                    report.put("cravings",            rs.getDouble("cravings"));
                    report.put("personal_care",       rs.getDouble("personal_care"));
                    report.put("shoppings",           rs.getDouble("shoppings"));
                    report.put("emergency",           rs.getDouble("emergency"));
                    report.put("goals",               rs.getDouble("goals"));
                    report.put("debt_paydown",        rs.getDouble("debt_paydown"));
                    report.put("others",              rs.getDouble("others"));
                    report.put("unallocated_money",   rs.getDouble("unallocated_money"));
                    existingReports.put(date, report);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Query 2: deleted report dates
        String deletedSql = "SELECT current_date_stamp FROM expense_reports WHERE user_id = ? "
                          + "AND current_date_stamp BETWEEN ? AND ? AND is_deleted = TRUE";
        java.util.Set<LocalDate> deletedDates = new java.util.HashSet<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(deletedSql)) {
            pstmt.setInt(1, userId);
            pstmt.setDate(2, java.sql.Date.valueOf(startDate));
            pstmt.setDate(3, java.sql.Date.valueOf(endDate));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    deletedDates.add(rs.getDate("current_date_stamp").toLocalDate());
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Build day-by-day list
        LocalDate current = endDate;
        while (!current.isBefore(startDate)) {
            ReportDayData dayData = new ReportDayData();
            dayData.date = current;

            if (existingReports.containsKey(current)) {
                Map<String, Object> report = existingReports.get(current);
                dayData.hasReport     = true;
                dayData.isDeleted     = false;
                dayData.allowance     = getAllowance(report);
                dayData.needs         = calculateNeeds(report);
                dayData.wants         = calculateWants(report);
                dayData.savings       = calculateSavings(report);
                dayData.others        = getOthers(report);
                dayData.allCategories = report;
            } else if (deletedDates.contains(current)) {
                dayData.hasReport     = false;
                dayData.isDeleted     = true;
                dayData.allCategories = null;
            } else {
                dayData.hasReport     = false;
                dayData.isDeleted     = false;
                dayData.allCategories = null;
            }

            result.add(dayData);
            current = current.minusDays(1);
        }

        return result;
    }

    /**
     * Get last N days of reports (including missing dates)
     */
    public static List<ReportDayData> getLastNDaysReportsWithMissing(int userId, int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);
        return getReportsForDateRangeWithMissing(userId, startDate, endDate);
    }

    /**
     * Get reports ending on a specific date for the last 7 days
     */
    public static List<ReportDayData> getReportsEndingOnDate(int userId, LocalDate endDate) {
        LocalDate startDate = endDate.minusDays(6);
        return getReportsForDateRangeWithMissing(userId, startDate, endDate);
    }

    /**
     * Calculate Needs (essential + food + transportation)
     */
    public static double calculateNeeds(Map<String, Object> report) {
        double essential = getDoubleValue(report, "essential");
        double food = getDoubleValue(report, "food");
        double transportation = getDoubleValue(report, "transportation");
        return essential + food + transportation;
    }

    /**
     * Calculate Wants (cravings + personal_care + shoppings)
     */
    public static double calculateWants(Map<String, Object> report) {
        double cravings = getDoubleValue(report, "cravings");
        double personalCare = getDoubleValue(report, "personal_care");
        double shoppings = getDoubleValue(report, "shoppings");
        return cravings + personalCare + shoppings;
    }

    /**
     * Calculate Savings (emergency + goals + debt_paydown + unallocated_money)
     */
    public static double calculateSavings(Map<String, Object> report) {
        double emergency = getDoubleValue(report, "emergency");
        double goals = getDoubleValue(report, "goals");
        double debtPaydown = getDoubleValue(report, "debt_paydown");
        double unallocated = getDoubleValue(report, "unallocated_money");
        return emergency + goals + debtPaydown + unallocated;
    }

    /**
     * Get Others (Miscellaneous)
     */
    public static double getOthers(Map<String, Object> report) {
        // Exclude unallocated_money from "others" if it's already in savings
        return getDoubleValue(report, "others");
    }

    /**
     * Get Allowance
     */
    public static double getAllowance(Map<String, Object> report) {
        return getDoubleValue(report, "allowance");
    }

    /**
     * Check if a date is within editable range (last 7 days including today)
     */
    public static boolean isDateWithin7Days(LocalDate date) {
        LocalDate today = LocalDate.now();
        LocalDate minDate = today.minusDays(6);
        return !date.isBefore(minDate) && !date.isAfter(today);
    }

    /**
     * Check if user can create a report for a date (within 7 days AND no existing report)
     */
    public static boolean canCreateReport(int userId, LocalDate date) {
        if (hasReportOnDate(userId, date)) return false;

        // Check if user is "new" (created within last 7 days)
        if (isNewUser(userId)) {
            // New users: only today allowed
            return date.equals(LocalDate.now());
        } else {
            // Existing users: 7 days
            return isDateWithin7Days(date);
        }
    }

    private static boolean isNewUser(int userId) {
        String sql = "SELECT created_at FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    java.sql.Timestamp createdAt = rs.getTimestamp("created_at");
                    if (createdAt != null) {
                        return createdAt.toLocalDateTime().toLocalDate().isAfter(LocalDate.now().minusDays(7));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Check if user can view a report (always true if it exists)
     */
    public static boolean canViewReport(int userId, LocalDate date) {
        return hasReportOnDate(userId, date);
    }

    /**
     * Check if report exists for a date
     */
    public static boolean hasReportOnDate(int userId, LocalDate date) {
        String sql = "SELECT COUNT(*) FROM expense_reports WHERE user_id = ? AND current_date_stamp = ? AND is_deleted = FALSE";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setDate(2, java.sql.Date.valueOf(date));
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
     * Insert a new report for a specific date
     */
    public static boolean insertReportForDate(int userId, LocalDate date, Map<String, Double> expenseData) {
        if (!canCreateReport(userId, date)) {
            return false;
        }

        String deleteSql = "DELETE FROM expense_reports WHERE user_id = ? AND current_date_stamp = ? AND is_deleted = TRUE";
        String sql = "INSERT INTO expense_reports (" +
                     "user_id, current_date_stamp, allowance, essential, food, transportation, " +
                     "healthcare, cravings, personal_care, shoppings, emergency, " +
                     "goals, debt_paydown, others, unallocated_money) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection()) {
             try (PreparedStatement dpst = conn.prepareStatement(deleteSql)) {
                 dpst.setInt(1, userId);
                 dpst.setDate(2, java.sql.Date.valueOf(date));
                 dpst.executeUpdate();
             }

             try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                double allowance = expenseData.getOrDefault("allowance", 0.0);
                double essential = expenseData.getOrDefault("essential", 0.0);
                double food = expenseData.getOrDefault("food", 0.0);
                double transportation = expenseData.getOrDefault("transportation", 0.0);
                double healthcare = expenseData.getOrDefault("healthcare", 0.0);
                double cravings = expenseData.getOrDefault("cravings", 0.0);
                double personal_care = expenseData.getOrDefault("personal_care", 0.0);
                double shoppings = expenseData.getOrDefault("shoppings", 0.0);
                double emergency = expenseData.getOrDefault("emergency", 0.0);
                double goals = expenseData.getOrDefault("goals", 0.0);
                double debt_paydown = expenseData.getOrDefault("debt_paydown", 0.0);
                double others = expenseData.getOrDefault("others", 0.0);

                double unallocated = allowance - (essential + food + transportation + healthcare + cravings + personal_care + shoppings + emergency + goals + debt_paydown + others);

                pstmt.setInt(1, userId);
                pstmt.setDate(2, java.sql.Date.valueOf(date));
                pstmt.setDouble(3, allowance);
                pstmt.setDouble(4, essential);
                pstmt.setDouble(5, food);
                pstmt.setDouble(6, transportation);
                pstmt.setDouble(7, healthcare);
                pstmt.setDouble(8, cravings);
                pstmt.setDouble(9, personal_care);
                pstmt.setDouble(10, shoppings);
                pstmt.setDouble(11, emergency);
                pstmt.setDouble(12, goals);
                pstmt.setDouble(13, debt_paydown);
                pstmt.setDouble(14, others);
                pstmt.setDouble(15, unallocated);

                return pstmt.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static double getDoubleValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return 0.0;
    }

    // Data class for each day's report
    public static class ReportDayData {
        public LocalDate date;
        public boolean hasReport;
        public double allowance;
        public double needs;
        public double wants;
        public double savings;
        public double others;
        public Map<String, Object> allCategories;
        public boolean isDeleted = false;
    }

    public static List<ReportDayData> getReportsUpToDate(int userId, LocalDate endDate) {
        LocalDate startDate = endDate.minusDays(365);
        return getReportsForDateRangeWithMissing(userId, startDate, endDate);
    }
    
    public static LocalDate getAccountCreatedDate(int userId) {
        String sql = "SELECT created_at FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    java.sql.Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) return ts.toLocalDateTime().toLocalDate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return LocalDate.of(2000, 1, 1); // fallback
    }

    public static List<ReportDayData> getReportsFromDateToDate(int userId, LocalDate startDate, LocalDate endDate) {
        return getReportsForDateRangeWithMissing(userId, startDate, endDate);
    }
}