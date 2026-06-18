package Default;

import java.time.LocalDate;
import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import user_defined_classes.ReportHistoryManager;

public class ReportTableModel extends AbstractTableModel {

    private final String[] columnNames = {"Date", "Needs", "Wants", "Savings", "Others", "Status"};
    private List<ReportHistoryManager.ReportDayData> data = new ArrayList<>();
    private final int userId;
    private final LocalDate accountCreatedDate;

    public ReportTableModel(int userId, LocalDate accountCreatedDate) {
        this.userId             = userId;
        this.accountCreatedDate = accountCreatedDate;
    }

    public void loadLastNDays(int days) {
        data = ReportHistoryManager.getLastNDaysReportsWithMissing(userId, days);
        fireTableDataChanged();
    }

    public void loadReportsUpToDate(LocalDate endDate) {
        data = ReportHistoryManager.getReportsUpToDate(userId, endDate);
        fireTableDataChanged();
    }

    public void loadReportsEndingOnDate(LocalDate endDate) {
        data = ReportHistoryManager.getReportsEndingOnDate(userId, endDate);
        fireTableDataChanged();
    }

    public ReportHistoryManager.ReportDayData getReportAtRow(int row) {
        if (row >= 0 && row < data.size()) {
            return data.get(row);
        }
        return null;
    }

    public boolean canCreateAtRow(int row) {
        ReportHistoryManager.ReportDayData day = getReportAtRow(row);
        if (day != null && !day.hasReport && !day.isDeleted) {
            return ReportHistoryManager.canCreateReport(userId, day.date);
        }
        return false;
    }

    public boolean canViewAtRow(int row) {
        ReportHistoryManager.ReportDayData day = getReportAtRow(row);
        return day != null && day.hasReport;
    }

    @Override
    public int getRowCount() { return data.size(); }

    @Override
    public int getColumnCount() { return columnNames.length; }

    @Override
    public String getColumnName(int column) { return columnNames[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ReportHistoryManager.ReportDayData day = data.get(rowIndex);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        boolean beforeAccount = accountCreatedDate != null
                                && day.date.isBefore(accountCreatedDate);

        switch (columnIndex) {
            case 0:
                return day.date.format(fmt);
            case 1:
                if (beforeAccount || day.isDeleted) return "—";
                return day.hasReport ? String.format("%.2f", day.needs) : "—";
            case 2:
                if (beforeAccount || day.isDeleted) return "—";
                return day.hasReport ? String.format("%.2f", day.wants) : "—";
            case 3:
                if (beforeAccount || day.isDeleted) return "—";
                return day.hasReport ? String.format("%.2f", day.savings) : "—";
            case 4:
                if (beforeAccount || day.isDeleted) return "—";
                return day.hasReport ? String.format("%.2f", day.others) : "—";
            case 5:
                if (beforeAccount)  return "Account not yet created";
                if (day.isDeleted)  return "History cleared";
                if (day.hasReport)  return "Submitted";
                if (ReportHistoryManager.isDateWithin7Days(day.date)) return "No report — can create";
                return "No report — expired";
            default:
                return "";
        }
    }
    
    public void loadReportsBetweenDates(LocalDate startDate, LocalDate endDate) {
        // Ensure start is not after end – you may swap or throw an exception
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("startDate must be on or before endDate");
        }
        data = ReportHistoryManager.getReportsFromDateToDate(userId, startDate, endDate);
        fireTableDataChanged();
    }
    
    public LocalDate getAccountCreatedDate() {
        return accountCreatedDate;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) { return false; }
}