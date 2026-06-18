package Default;

import com.toedter.calendar.JDateChooser;
import user_defined_classes.UserProfileManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.Timer;
import user_defined_classes.GoalManager;
import user_defined_classes.ReportHistoryManager;
import user_defined_classes.DatabaseConfig;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */

/**
 *
 * @author carl
 */
public class user_frame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(user_frame.class.getName());

    /**
     * Creates new form user_frame
     */
    private ReportTableModel reportTableModel;
    private LocalDate currentEndDate;
    private static String username;
     // Add to your GUI
    private GoalManager.GoalData currentGoal;
    private Timer goalCheckTimer;
    private static int user_id;
    private static java.awt.Color placeHolderColor = java.awt.Color.GRAY;
    private static java.awt.Color textColor = java.awt.Color.BLACK;
    private changeCode changeCodeFrame = null;
    private password_reset changePasswordFrame = null;
    private changeUsername changeUsernameFrame = null;
    private GoalHistoryFrame goal_history = null;
    private SetGoalFrame set_goal = null;
    private user_about about = null;
    private HelpFrame help = null;
    private ReportDetailFrame report = null;
    private CreateReportFrame create_report = null;
    private static int days;

    public user_frame(String username, int user_id) {
        initComponents();
        this.username = username;
        this.user_id  = user_id;

        // Home "Create New Report" button — disabled if already submitted today
        jButton1.setEnabled(
            !user_defined_classes.ReportStatusChecker.hasSubmittedReportToday(user_id)
        );

        jLabel1.setText("Starting date");
        jLabel2.setText("-");
        jLabel3.setText("End date");

        updateCreateReportButtonState();
        loadProfileImage();
        refreshPersonalInfoFields();
        initHistoryTable();
        styleHistoryTable();
        wireSearchButton();
        initGoalPanel();          // registers cmbFilterType listener once inside
        updateAllowancePanel();
        SwingUtilities.invokeLater(() -> {
            loadProfilePicture(user_id);
        });
       // styleDateChooser(jDateChooserSearch);
    }
        
    public user_frame(String username, int user_id, String panelName) {
        this(username, user_id);
        String cardName = getCardNameFromPanelName(panelName);
        if (cardName != null) {
            java.awt.CardLayout cl = (java.awt.CardLayout) main_panel.getLayout();
            cl.show(main_panel, cardName);
        }
    }

    private String getCardNameFromPanelName(String panelName) {
        switch (panelName) {
            case "Home": return "card2";
            case "Personal Info": return "card3";
            case "Settings": return "card4";
            case "Security": return "card5";
            case "History": return "card6";
            case "Allowances": return "card7";
            default: return "card2";
        }
    }
    private void loadProfilePicture(int userId) {

        try {
            String sql = "SELECT profile_image FROM users WHERE user_id = ?";

            try (java.sql.Connection conn = DatabaseConfig.getConnection();
                 java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, userId);
                java.sql.ResultSet rs = ps.executeQuery();

                ImageIcon icon;

                // =========================
                // LOAD IMAGE (DB OR DEFAULT)
                // =========================
                if (rs.next() && rs.getBytes("profile_image") != null) {

                    byte[] imgBytes = rs.getBytes("profile_image");
                    icon = new ImageIcon(imgBytes);

                } else {

                    icon = new ImageIcon(
                            getClass().getResource("/resources/defaultprofilepic.png")
                    );
                }

                // =========================
                // SCALE FOR image_label
                // =========================
                if (image_label != null) {
                    java.awt.Image img1 = icon.getImage().getScaledInstance(
                            image_label.getWidth(),
                            image_label.getHeight(),
                            java.awt.Image.SCALE_SMOOTH
                    );
                    image_label.setIcon(new ImageIcon(img1));
                }

                // =========================
                // SCALE FOR personal_image
                // =========================
                if (personal_image != null) {
                    java.awt.Image img2 = icon.getImage().getScaledInstance(
                            personal_image.getWidth(),
                            personal_image.getHeight(),
                            java.awt.Image.SCALE_SMOOTH
                    );
                    personal_image.setIcon(new ImageIcon(img2));
                }

            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void updateCreateReportButtonState() {
        LocalDate today = LocalDate.now();
        String sql = "SELECT 1 FROM expense_reports WHERE user_id = ? AND current_date_stamp = ?";
        try (java.sql.Connection conn = DatabaseConfig.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, user_id);
            ps.setDate(2, java.sql.Date.valueOf(today));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                boolean reportExists = rs.next();  // true if any row (deleted or not)
                jButton1.setEnabled(!reportExists);
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            jButton1.setEnabled(true); // fallback
        }
    }
        
    private void softDeleteHistory() {
        String sqlReports = "UPDATE expense_reports SET is_deleted = TRUE WHERE user_id = ?";
        String sqlGoals   = "UPDATE user_goals   SET is_deleted = TRUE WHERE user_id = ?";

        try (java.sql.Connection conn = DatabaseConfig.getConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sqlReports)) {
                ps.setInt(1, user_id);
                ps.executeUpdate();
            }
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sqlGoals)) {
                ps.setInt(1, user_id);
                ps.executeUpdate();
            }
            // If called from clear history button (not anonymizeAccount)
            if (this.isVisible()) {
                JOptionPane.showMessageDialog(this, "History cleared successfully.");
                refreshHistoryTable();
                updateAllowancePanel();
                updateGoalDisplay();
                updateCreateReportButtonState();
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            if (this.isVisible()) {
                JOptionPane.showMessageDialog(this, "Error clearing history: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Update the allowance panel based on filter
    // Update the updateAllowancePanel method
    private void updateAllowancePanel() {
        if (cmbFilterType == null) {
            loadOverallTotals();
            return;
        }

        String filterType = (String) cmbFilterType.getSelectedItem();
        if (filterType == null) return;

        if (filterType.equals("Overall")) {
            loadOverallTotals();

        } else if (filterType.equals("Current Goal")) {
            // Always re-fetch fresh from DB
            GoalManager.GoalData activeGoal = GoalManager.getActiveGoal(user_id);

            if (activeGoal != null && activeGoal.isActive()) {
                double allowance = GoalManager.getTotalAllowanceBetweenDates(
                    user_id, activeGoal.startDate, LocalDate.now());
                double expenses  = GoalManager.getTotalExpensesBetweenDates(
                    user_id, activeGoal.startDate, LocalDate.now());
                double savings   = GoalManager.getTotalSavingsBetweenDates(
                    user_id, activeGoal.startDate, LocalDate.now());

                total_allowance.setText(String.format("₱ %.2f", allowance));
                total_expenses.setText(String.format("₱ %.2f", expenses));
                total_savings.setText(String.format("₱ %.2f", savings));
            } else {
                // No active goal — show message instead of zeros
                total_allowance.setText("No active goal");
                total_expenses.setText("—");
                total_savings.setText("—");
            }
        }
    }
    
    private void loadOverallTotals() {
        LocalDate epoch = LocalDate.of(2000, 1, 1);
        double allowance = GoalManager.getTotalAllowanceBetweenDates(user_id, epoch, LocalDate.now());
        double expenses  = GoalManager.getTotalExpensesBetweenDates(user_id, epoch, LocalDate.now());
        double savings   = GoalManager.getTotalSavingsBetweenDates(user_id, epoch, LocalDate.now());
        total_allowance.setText(String.format("₱ %.2f", allowance));
        total_expenses.setText(String.format("₱ %.2f", expenses));
        total_savings.setText(String.format("₱ %.2f", savings));
    }

    // Update the initGoalPanel method with null check
    private void initGoalPanel() {
        updateGoalDisplay();

        if (cmbFilterType != null) {
            // Remove any previously added listeners first to be safe
            for (java.awt.event.ActionListener al : cmbFilterType.getActionListeners()) {
                cmbFilterType.removeActionListener(al);
            }
            cmbFilterType.addActionListener(e -> updateAllowancePanel());
        }

        goalCheckTimer = new Timer(86400000, e -> checkGoalCompletion());
        goalCheckTimer.start();
    }

    // Update goal display area
    // Update goal display area
    private void updateGoalDisplay() {
        currentGoal = GoalManager.getActiveGoal(user_id);

        if (currentGoal != null && currentGoal.isActive()) {
            if (!currentGoal.endDate.isBefore(LocalDate.now())) {
                // Active goal — show info
                goal_name_describe1.setText("Goal: " + currentGoal.goalName);
                Total_Savings1.setText("Target: ₱" + String.format("%.2f", currentGoal.targetAmount));
                jLabel1.setText(currentGoal.startDate.toString());
                jLabel3.setText(currentGoal.endDate.toString());
            } else {
                // End date has passed — complete it
                double actualSavings = GoalManager.getTotalSavingsBetweenDates(
                    user_id, currentGoal.startDate, currentGoal.endDate);
                GoalManager.completeGoal(user_id);
                GoalVarianceFrame varianceFrame = new GoalVarianceFrame(currentGoal, actualSavings);
                varianceFrame.setVisible(true);
                currentGoal = null;
                clearGoalLabels();
            }
        } else {
            clearGoalLabels();
        }

        updateAllowancePanel(); // always refresh financial totals after goal state changes
    }
    
    private void clearGoalLabels() {
        goal_name_describe1.setText("");
        Total_Savings1.setText("");
        jLabel1.setText("Starting Date");
        jLabel3.setText("End Date");
    }
    
    private void anonymizeAccount() {
        // 1. Mark all history as deleted first
        softDeleteHistory();

        // 2. Clear session BEFORE wiping username
        user_defined_classes.SessionManager.logoutUser(username);

        // 3. WIPE USER RECORD
        String sql = "UPDATE users SET " +
            "username = CONCAT('DELETED_', user_id), password_hash = 'DELETED', display_name = 'DELETED', " +
            "first_name = NULL, last_name = NULL, gender = NULL, " +
            "profile_image = NULL, profile_image_type = NULL, birthday = '2000-01-01', reset_code_hash = 'DELETED'," +
            "is_deleted = TRUE " +
            "WHERE user_id = ?";
        try (java.sql.Connection conn = DatabaseConfig.getConnection();
            java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, user_id);
            ps.executeUpdate();
            
            JOptionPane.showMessageDialog(this, "Account deleted. You will now be logged out.");
            new default_frame().setVisible(true);
            this.dispose();
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error deleting account: " + e.getMessage());
        }
    }

    // Check if goal is completed
    private void checkGoalCompletion() {
        if (currentGoal != null && currentGoal.isActive()) {
            if (currentGoal.endDate.isBefore(LocalDate.now()) || currentGoal.endDate.isEqual(LocalDate.now())) {
                // Calculate actual savings during goal period
                double actualSavings = GoalManager.getTotalSavingsBetweenDates(user_id, currentGoal.startDate, currentGoal.endDate);

                // Complete the goal
                GoalManager.completeGoal(user_id);

                // Show variance popup
                GoalVarianceFrame varianceFrame = new GoalVarianceFrame(currentGoal, actualSavings);
                varianceFrame.setVisible(true);

                // Refresh display
                updateGoalDisplay();
            }
        }
    }

    // Button action for setting new goal (add to your jButton11 ActionPerformed)
    private void setNewGoal() {
        if (GoalManager.hasActiveGoal(user_id)) {
            int option = JOptionPane.showConfirmDialog(this,
                "You already have an active goal. Do you want to cancel it and set a new one?",
                "Active Goal Exists", JOptionPane.YES_NO_OPTION);
            if (option == JOptionPane.YES_OPTION) {
                GoalManager.cancelGoal(user_id);
            } else {
                return;
            }
        }

        if (set_goal == null || !set_goal.isVisible()) {
            set_goal = new SetGoalFrame(user_id);
            set_goal.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    set_goal = null;
                    updateGoalDisplay();   // Refresh after window closes
                }
            });
            set_goal.setVisible(true);
        } else {
            set_goal.toFront();
            set_goal.requestFocus();
        }
    }

    // Button action for viewing goal history
    private void viewGoalHistory() {
        if (goal_history == null || !goal_history.isVisible()) {
            goal_history = new GoalHistoryFrame(user_id);
            goal_history.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    goal_history = null;
                }
            });
            goal_history.setVisible(true);
        } else {
            goal_history.toFront();
            goal_history.requestFocus();
        }
    }

    private void cancelCurrentGoal() {
        // Re-fetch directly from DB instead of relying on the cached currentGoal field
        GoalManager.GoalData freshGoal = GoalManager.getActiveGoal(user_id);

        if (freshGoal != null && freshGoal.isActive()) {
            int option = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to cancel your current goal: " + freshGoal.goalName + "?",
                "Cancel Goal", JOptionPane.YES_NO_OPTION);

            if (option == JOptionPane.YES_OPTION) {
                GoalManager.cancelGoal(user_id);
                currentGoal = null;          // clear the cached value
                updateGoalDisplay();         // refresh the panel
                JOptionPane.showMessageDialog(this, "Goal cancelled successfully.");
            }
        } else {
            JOptionPane.showMessageDialog(this, "No active goal to cancel.");
        }
    }
    
    private void wireSearchButton() {
        btnSearchDate.addActionListener(e -> searchByDate());
    }

    private void searchByDate() {
        if (jDateChooserSearch == null) {
            JOptionPane.showMessageDialog(this, "Date picker not found.");
            return;
        }

        java.util.Date selectedDate = jDateChooserSearch.getDate();
        if (selectedDate == null) {
            JOptionPane.showMessageDialog(this, "Please select a date to search.");
            return;
        }

        LocalDate searchDate = selectedDate.toInstant()
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate();

        LocalDate startDate = searchDate.minusDays(days - 1);
        reportTableModel.loadReportsBetweenDates(startDate, searchDate);

        currentEndDate = searchDate;
        
        reportTableModel.fireTableDataChanged();
        jTable1.repaint();
    }

    // Load last 7 days
    private void loadLast7Days() {
        reportTableModel.loadLastNDays(7);
        currentEndDate = LocalDate.now();
        // Clear the date chooser
        if (jDateChooserSearch != null) {
            jDateChooserSearch.setDate(null);
        }
    }
    
    // Initialize history table
    private void initHistoryTable() {
        LocalDate accountCreated = ReportHistoryManager.getAccountCreatedDate(user_id);
        reportTableModel = new ReportTableModel(user_id, accountCreated);
        jTable1.setModel(reportTableModel);

        // Set column widths
        jTable1.getColumnModel().getColumn(0).setPreferredWidth(100);
        jTable1.getColumnModel().getColumn(1).setPreferredWidth(80);
        jTable1.getColumnModel().getColumn(2).setPreferredWidth(80);
        jTable1.getColumnModel().getColumn(3).setPreferredWidth(80);
        jTable1.getColumnModel().getColumn(4).setPreferredWidth(80);
        jTable1.getColumnModel().getColumn(5).setPreferredWidth(150);

        // Set default combo box selection
        if (cmbDateRange != null) {
            cmbDateRange.setSelectedItem("Last 7 Days");
        }

        // Load last 7 days by default
        loadLast7Days();
    }

    // Handle table row click
    private void jTable1MouseClickedEvent(java.awt.event.MouseEvent evt) {
        int row = jTable1.getSelectedRow();
        if (row == -1) return;

        ReportHistoryManager.ReportDayData dayData = reportTableModel.getReportAtRow(row);
        if (dayData == null) return;

        // Guard: before account creation
        if (reportTableModel.getAccountCreatedDate() != null
                && dayData.date.isBefore(reportTableModel.getAccountCreatedDate())) {
            JOptionPane.showMessageDialog(this,
                "This date is before your account was created.\n"
                + "No report can be created for this date.",
                "Not Available", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Guard: history was cleared for this date
        if (dayData.isDeleted) {
            JOptionPane.showMessageDialog(this,
                "The report for " + dayData.date + " was cleared.\n"
                + "Cleared history cannot be recreated.",
                "History Cleared", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Normal flow
        if (dayData.hasReport) {
            if (report == null || !report.isVisible()) {
                report = new ReportDetailFrame(user_id, dayData.date, true, false, dayData.allCategories);
                report.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosed(java.awt.event.WindowEvent e) {
                        report = null;
                    }
                });
                report.setVisible(true);
            } else {
                report.toFront();
                report.requestFocus();
            }
        } else {
            if (ReportHistoryManager.isDateWithin7Days(dayData.date)) {
                int option = JOptionPane.showConfirmDialog(this,
                    "No report found for " + dayData.date + ".\nDo you want to create one?",
                    "Create Report", JOptionPane.YES_NO_OPTION);
                if (option == JOptionPane.YES_OPTION) {
                    if (create_report == null || !create_report.isVisible()) {
                        create_report = new CreateReportFrame(user_id, dayData.date);
                        create_report.addWindowListener(new java.awt.event.WindowAdapter() {
                            @Override
                            public void windowClosed(java.awt.event.WindowEvent e) {
                                create_report = null;
                                refreshHistoryTable();
                                updateAllowancePanel();
                            }
                        });
                        create_report.setVisible(true);
                    } else {
                        create_report.toFront();
                        create_report.requestFocus();
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this,
                    "No report found for " + dayData.date + ".\n"
                    + "This date is beyond the 7-day window and cannot be edited.",
                    "No Report", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    // Refresh current view
    // REPLACE refreshHistoryTable() with this:
    private void refreshHistoryTable() {
        String selected = (String) cmbDateRange.getSelectedItem();

        if (selected != null) {
            switch (selected) {
                case "Last 7 Days":
                    reportTableModel.loadLastNDays(7);
                    currentEndDate = LocalDate.now();
                    break;
                case "Last 30 Days":
                    reportTableModel.loadLastNDays(30);
                    currentEndDate = LocalDate.now();
                    break;
                case "Last 90 Days":
                    reportTableModel.loadLastNDays(90);
                    currentEndDate = LocalDate.now();
                    break;
                case "All Time":
                    reportTableModel.loadReportsUpToDate(LocalDate.now());
                    currentEndDate = LocalDate.now();
                    break;
                default:
                    // fallback: use currentEndDate if set
                    if (currentEndDate != null) {
                        reportTableModel.loadReportsUpToDate(currentEndDate);
                    } else {
                        loadLast7Days();
                    }
                    break;
            }
        } else if (currentEndDate != null) {
            reportTableModel.loadReportsUpToDate(currentEndDate);
        } else {
            loadLast7Days();
        }

        SwingUtilities.invokeLater(() -> {
            reportTableModel.fireTableDataChanged();
            jTable1.revalidate();
            jTable1.repaint();
        });
    }
    
    private boolean updateUserProfile(int userId, String displayName, String firstName, String lastName, String gender) {
        String sql = "UPDATE users SET display_name = ?, first_name = ?, last_name = ?, gender = ? WHERE user_id = ?";

        try (java.sql.Connection conn = DatabaseConfig.getConnection();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, displayName);
            pstmt.setString(2, firstName);
            pstmt.setString(3, lastName);
            pstmt.setString(4, gender);
            pstmt.setInt(5, userId);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;

        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Refresh the personal info fields to show saved values
    private void refreshPersonalInfoFields() {
        // Load saved values from database
        String displayName = UserProfileManager.getDisplayName(user_id);
        String firstName = UserProfileManager.getFirstName(user_id);
        String lastName = UserProfileManager.getLastName(user_id);
        String gender = UserProfileManager.getGender(user_id);

        // Set display name field
        if (displayName != null && !displayName.isEmpty()) {
            personal_display_name.setText(displayName);
            personal_display_name.setForeground(Color.BLACK);
        } else {
            personal_display_name.setText("Enter display name");
            personal_display_name.setForeground(Color.GRAY);  // Make sure this is GRAY
        }

        // Set first name field
        if (firstName != null && !firstName.isEmpty()) {
            personal_first_name.setText(firstName);
            personal_first_name.setForeground(Color.BLACK);
        } else {
            personal_first_name.setText("Enter first name");
            personal_first_name.setForeground(Color.GRAY);  // Make sure this is GRAY
        }

        // Set last name field
        if (lastName != null && !lastName.isEmpty()) {
            personal_last_name.setText(lastName);
            personal_last_name.setForeground(Color.BLACK);
        } else {
            personal_last_name.setText("Enter last name");
            personal_last_name.setForeground(Color.GRAY);  // Make sure this is GRAY
        }

        // Set gender field
        if (gender != null && !gender.isEmpty()) {
            personal_gender.setSelectedItem(gender);
        }
    }
    
    private void styleHistoryTable() {
        // ── Colors ────────────────────────────────────────────────────────────────
        java.awt.Color RED_PRIMARY  = new java.awt.Color(0xCC0000);
        java.awt.Color RED_DARK     = new java.awt.Color(0x990000);
        java.awt.Color WHITE        = java.awt.Color.WHITE;
        java.awt.Color ROW_ALT      = new java.awt.Color(0xFFF5F5);
        java.awt.Color GRID_COLOR   = new java.awt.Color(0xF0CCCC);
        java.awt.Color TEXT_DARK    = new java.awt.Color(0x1A1A1A);
        java.awt.Color SEL_BG       = RED_PRIMARY;
        java.awt.Color SEL_FG       = WHITE;

        // ── Row & grid ────────────────────────────────────────────────────────────
        jTable1.setRowHeight(38);
        jTable1.setShowGrid(true);
        jTable1.setGridColor(GRID_COLOR);
        jTable1.setIntercellSpacing(new java.awt.Dimension(0, 1));
        jTable1.setFillsViewportHeight(true);
        jTable1.setBackground(WHITE);
        jTable1.setSelectionBackground(SEL_BG);
        jTable1.setSelectionForeground(SEL_FG);
        jTable1.setFont(new java.awt.Font("Trebuchet MS", java.awt.Font.PLAIN, 13));
        jTable1.setForeground(TEXT_DARK);
        jTable1.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        jTable1.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);

        // ── Header ────────────────────────────────────────────────────────────────
        javax.swing.table.JTableHeader header = jTable1.getTableHeader();
        header.setFont(new java.awt.Font("Trebuchet MS", java.awt.Font.BOLD, 13));
        header.setForeground(WHITE);
        header.setBackground(RED_PRIMARY);
        header.setPreferredSize(new java.awt.Dimension(header.getWidth(), 42));
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);

        // Custom header renderer — solid red bar, white bold text, centered
        header.setDefaultRenderer(new javax.swing.table.TableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    javax.swing.JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {

                javax.swing.JLabel lbl = new javax.swing.JLabel(
                        value == null ? "" : value.toString());
                lbl.setFont(new java.awt.Font("Trebuchet MS", java.awt.Font.BOLD, 13));
                lbl.setForeground(WHITE);
                lbl.setBackground(RED_PRIMARY);
                lbl.setOpaque(true);
                lbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
                lbl.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                    javax.swing.BorderFactory.createMatteBorder(0, 0, 2, 0, RED_DARK),
                    javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 12)
                ));
                return lbl;
            }
        });

        // ── Cell renderer — alternating rows, centered, currency formatting ───────
        javax.swing.table.DefaultTableCellRenderer cellRenderer =
                new javax.swing.table.DefaultTableCellRenderer() {

            @Override
            public java.awt.Component getTableCellRendererComponent(
                    javax.swing.JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {

                super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);

                setFont(new java.awt.Font("Trebuchet MS", java.awt.Font.PLAIN, 13));
                setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 12));

                if (isSelected) {
                    setBackground(SEL_BG);
                    setForeground(WHITE);
                    setFont(new java.awt.Font("Trebuchet MS", java.awt.Font.BOLD, 13));
                } else {
                    setBackground(row % 2 == 0 ? WHITE : ROW_ALT);
                    setForeground(TEXT_DARK);
                }

                // Column 0 = Date → left-align, bold
                if (column == 0) {
                    setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
                    if (!isSelected) {
                        setFont(new java.awt.Font("Trebuchet MS", java.awt.Font.BOLD, 13));
                        setForeground(new java.awt.Color(0x990000));
                    }
                } else {
                    // Numeric columns → right-align, peso prefix
                    setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
                    if (value != null) {
                        try {
                            double d = Double.parseDouble(value.toString());
                            setText(String.format("PHP %,.2f", d));
                        } catch (NumberFormatException ignored) {
                            // leave as-is (e.g. "—" or status strings)
                        }
                    }
                }

                // Hover row highlight via selection — no extra listener needed
                return this;
            }
        };

        // Apply renderer to all columns
        for (int i = 0; i < jTable1.getColumnCount(); i++) {
            jTable1.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        // ── Scroll pane ───────────────────────────────────────────────────────────
        jScrollPane2.setBorder(javax.swing.BorderFactory.createLineBorder(
                new java.awt.Color(0xCC0000), 1));
        jScrollPane2.setBackground(WHITE);
        jScrollPane2.getViewport().setBackground(WHITE);

        // Style the vertical scrollbar track
        javax.swing.JScrollBar vsb = jScrollPane2.getVerticalScrollBar();
        vsb.setBackground(new java.awt.Color(0xFFEEEE));
        vsb.setForeground(new java.awt.Color(0xCC0000));

        // ── Row hover effect via mouse motion ─────────────────────────────────────
        jTable1.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            private int lastRow = -1;

            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int row = jTable1.rowAtPoint(e.getPoint());
                if (row != lastRow) {
                    lastRow = row;
                    jTable1.repaint();
                }
            }
        });
    }
    
    private void loadProfileImage() {

        String sql = "SELECT profile_image, display_name FROM users WHERE user_id = ?";

        try (java.sql.Connection conn = DatabaseConfig.getConnection();
             java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, user_id);

            try (java.sql.ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {

                    // =========================
                    // DISPLAY NAME
                    // =========================
                    String displayName = rs.getString("display_name");

                    if (displayName != null && !displayName.isEmpty()) {
                        home_display_name.setText(displayName);
                    } else {
                        home_display_name.setText(username);
                    }

                    // =========================
                    // PROFILE IMAGE
                    // =========================
                    byte[] imageData = rs.getBytes("profile_image");

                    ImageIcon icon;

                    if (imageData != null && imageData.length > 0) {

                        icon = new ImageIcon(imageData);

                    } else {

                        icon = new ImageIcon(
                                getClass().getResource("/resources/defaultprofilepic.png")
                        );
                    }

                    // =========================
                    // MAIN IMAGE (image_label)
                    // =========================
                    if (image_label != null) {
                        java.awt.Image img1 = icon.getImage().getScaledInstance(
                                image_label.getWidth(),
                                image_label.getHeight(),
                                java.awt.Image.SCALE_SMOOTH
                        );
                        image_label.setIcon(new ImageIcon(img1));
                    }

                    // =========================
                    // SECOND IMAGE (personal_image)
                    // =========================
                    if (personal_image != null) {
                        java.awt.Image img2 = icon.getImage().getScaledInstance(
                                personal_image.getWidth(),
                                personal_image.getHeight(),
                                java.awt.Image.SCALE_SMOOTH
                        );
                        personal_image.setIcon(new ImageIcon(img2));
                    }
                }

            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
 
    private void uploadAndStoreImage() {
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Image Files", "jpg", "jpeg", "png", "gif"
        ));

        int result = chooser.showOpenDialog(this);

        if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
            try {
                java.io.File file = chooser.getSelectedFile();
                byte[] imageData = java.nio.file.Files.readAllBytes(file.toPath());

                String fileName = file.getName();
                String imageType = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();

                String sql = "UPDATE users SET profile_image = ?, profile_image_type = ? WHERE user_id = ?";

                try (java.sql.Connection conn = DatabaseConfig.getConnection();
                     java.sql.PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setBytes(1, imageData);

                    pstmt.setString(2, imageType);
                    pstmt.setInt(3, user_id);

                    int rowsAffected = pstmt.executeUpdate();

                    if (rowsAffected > 0) {
                        // Reload the profile image
                        loadProfileImage();

                        javax.swing.JOptionPane.showMessageDialog(this, "Image uploaded successfully!");
                    } else {
                        javax.swing.JOptionPane.showMessageDialog(this, "User not found!");
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
                javax.swing.JOptionPane.showMessageDialog(this, "Failed to upload image: " + e.getMessage());
            }
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        main_panel = new javax.swing.JPanel();
        jDefault = new javax.swing.JPanel();
        jPanel1 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jLabel20 = new javax.swing.JLabel();
        jPanel5 = new javax.swing.JPanel();
        jLabel22 = new javax.swing.JLabel();
        jLabel58 = new javax.swing.JLabel();
        jPanel6 = new javax.swing.JPanel();
        jLabel24 = new javax.swing.JLabel();
        jLabel286 = new javax.swing.JLabel();
        jPanel24 = new javax.swing.JPanel();
        jLabel26 = new javax.swing.JLabel();
        jLabel287 = new javax.swing.JLabel();
        jPanel25 = new javax.swing.JPanel();
        jLabel28 = new javax.swing.JLabel();
        jLabel288 = new javax.swing.JLabel();
        jPanel27 = new javax.swing.JPanel();
        jLabel33 = new javax.swing.JLabel();
        jLabel289 = new javax.swing.JLabel();
        jPanel28 = new javax.swing.JPanel();
        jLabel35 = new javax.swing.JLabel();
        jLabel290 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jPanel8 = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        jLabel50 = new javax.swing.JLabel();
        home_log_out = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        jSeparator8 = new javax.swing.JSeparator();
        jSeparator2 = new javax.swing.JSeparator();
        image_label = new javax.swing.JLabel();
        home_display_name = new javax.swing.JLabel();
        jButton4 = new javax.swing.JButton();
        jSeparator4 = new javax.swing.JSeparator();
        jButton9 = new javax.swing.JButton();
        jLabel41 = new javax.swing.JLabel();
        personal_info = new javax.swing.JPanel();
        jPanel9 = new javax.swing.JPanel();
        jButton5 = new javax.swing.JButton();
        jLabel280 = new javax.swing.JLabel();
        personal_last_name = new javax.swing.JTextField();
        jLabel278 = new javax.swing.JLabel();
        personal_first_name = new javax.swing.JTextField();
        jLabel277 = new javax.swing.JLabel();
        personal_display_name = new javax.swing.JTextField();
        jLabel170 = new javax.swing.JLabel();
        personal_image = new javax.swing.JLabel();
        personal_gender = new javax.swing.JComboBox<>();
        jLabel8 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        jSeparator5 = new javax.swing.JSeparator();
        jPanel3 = new javax.swing.JPanel();
        jPanel29 = new javax.swing.JPanel();
        jLabel14 = new javax.swing.JLabel();
        jLabel37 = new javax.swing.JLabel();
        jPanel31 = new javax.swing.JPanel();
        jLabel38 = new javax.swing.JLabel();
        jLabel39 = new javax.swing.JLabel();
        jPanel32 = new javax.swing.JPanel();
        jLabel189 = new javax.swing.JLabel();
        jLabel190 = new javax.swing.JLabel();
        jPanel33 = new javax.swing.JPanel();
        jLabel191 = new javax.swing.JLabel();
        jLabel192 = new javax.swing.JLabel();
        jPanel34 = new javax.swing.JPanel();
        jLabel193 = new javax.swing.JLabel();
        jLabel194 = new javax.swing.JLabel();
        jPanel35 = new javax.swing.JPanel();
        jLabel196 = new javax.swing.JLabel();
        jLabel197 = new javax.swing.JLabel();
        jPanel36 = new javax.swing.JPanel();
        jLabel198 = new javax.swing.JLabel();
        jLabel199 = new javax.swing.JLabel();
        jLabel57 = new javax.swing.JLabel();
        jLabel60 = new javax.swing.JLabel();
        jLabel32 = new javax.swing.JLabel();
        jLabel42 = new javax.swing.JLabel();
        security = new javax.swing.JPanel();
        jPanel10 = new javax.swing.JPanel();
        jPanel21 = new javax.swing.JPanel();
        jLabel31 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jSeparator3 = new javax.swing.JSeparator();
        jPanel4 = new javax.swing.JPanel();
        jLabel21 = new javax.swing.JLabel();
        jLabel23 = new javax.swing.JLabel();
        jButton6 = new javax.swing.JButton();
        jLabel46 = new javax.swing.JLabel();
        jPanel17 = new javax.swing.JPanel();
        jLabel25 = new javax.swing.JLabel();
        jLabel27 = new javax.swing.JLabel();
        jLabel29 = new javax.swing.JLabel();
        jButton12 = new javax.swing.JButton();
        jPanel20 = new javax.swing.JPanel();
        jLabel40 = new javax.swing.JLabel();
        jLabel43 = new javax.swing.JLabel();
        jButton10 = new javax.swing.JButton();
        jLabel49 = new javax.swing.JLabel();
        jPanel22 = new javax.swing.JPanel();
        jLabel16 = new javax.swing.JLabel();
        jLabel81 = new javax.swing.JLabel();
        jPanel37 = new javax.swing.JPanel();
        jLabel173 = new javax.swing.JLabel();
        jLabel67 = new javax.swing.JLabel();
        jPanel38 = new javax.swing.JPanel();
        jLabel175 = new javax.swing.JLabel();
        jLabel301 = new javax.swing.JLabel();
        jPanel39 = new javax.swing.JPanel();
        jLabel177 = new javax.swing.JLabel();
        jLabel302 = new javax.swing.JLabel();
        jPanel40 = new javax.swing.JPanel();
        jLabel179 = new javax.swing.JLabel();
        jLabel303 = new javax.swing.JLabel();
        jPanel41 = new javax.swing.JPanel();
        jLabel182 = new javax.swing.JLabel();
        jLabel304 = new javax.swing.JLabel();
        jPanel42 = new javax.swing.JPanel();
        jLabel184 = new javax.swing.JLabel();
        jLabel305 = new javax.swing.JLabel();
        jLabel64 = new javax.swing.JLabel();
        jLabel65 = new javax.swing.JLabel();
        jLabel44 = new javax.swing.JLabel();
        jSeparator10 = new javax.swing.JSeparator();
        jLabel144 = new javax.swing.JLabel();
        history = new javax.swing.JPanel();
        jPanel13 = new javax.swing.JPanel();
        jLabel102 = new javax.swing.JLabel();
        jLabel157 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jPanel43 = new javax.swing.JPanel();
        jLabel188 = new javax.swing.JLabel();
        jLabel201 = new javax.swing.JLabel();
        jPanel45 = new javax.swing.JPanel();
        jLabel204 = new javax.swing.JLabel();
        jLabel71 = new javax.swing.JLabel();
        jPanel46 = new javax.swing.JPanel();
        jLabel206 = new javax.swing.JLabel();
        jLabel311 = new javax.swing.JLabel();
        jPanel47 = new javax.swing.JPanel();
        jLabel208 = new javax.swing.JLabel();
        jLabel312 = new javax.swing.JLabel();
        jPanel48 = new javax.swing.JPanel();
        jLabel210 = new javax.swing.JLabel();
        jLabel313 = new javax.swing.JLabel();
        jPanel49 = new javax.swing.JPanel();
        jLabel213 = new javax.swing.JLabel();
        jLabel314 = new javax.swing.JLabel();
        jPanel50 = new javax.swing.JPanel();
        jLabel215 = new javax.swing.JLabel();
        jLabel315 = new javax.swing.JLabel();
        jLabel77 = new javax.swing.JLabel();
        jLabel78 = new javax.swing.JLabel();
        jDateChooserSearch = new com.toedter.calendar.JDateChooser();
        btnSearchDate = new javax.swing.JButton();
        cmbDateRange = new javax.swing.JComboBox<>();
        jLabel45 = new javax.swing.JLabel();
        jLabel145 = new javax.swing.JLabel();
        allowances = new javax.swing.JPanel();
        jPanel16 = new javax.swing.JPanel();
        jPanel26 = new javax.swing.JPanel();
        jLabel34 = new javax.swing.JLabel();
        jButton11 = new javax.swing.JButton();
        cmbFilterType = new javax.swing.JComboBox<>();
        btnGoalHistory = new javax.swing.JButton();
        btnCancelGoal = new javax.swing.JButton();
        jPanel11 = new javax.swing.JPanel();
        jSeparator6 = new javax.swing.JSeparator();
        goal_name_describe1 = new javax.swing.JLabel();
        jSeparator7 = new javax.swing.JSeparator();
        Total_Savings1 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel17 = new javax.swing.JLabel();
        jLabel18 = new javax.swing.JLabel();
        jPanel14 = new javax.swing.JPanel();
        jLabel12 = new javax.swing.JLabel();
        jLabel124 = new javax.swing.JLabel();
        total_allowance = new javax.swing.JLabel();
        jPanel18 = new javax.swing.JPanel();
        jLabel126 = new javax.swing.JLabel();
        jLabel15 = new javax.swing.JLabel();
        total_savings = new javax.swing.JLabel();
        jPanel19 = new javax.swing.JPanel();
        jLabel127 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        total_expenses = new javax.swing.JLabel();
        jPanel15 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jPanel51 = new javax.swing.JPanel();
        jLabel219 = new javax.swing.JLabel();
        jLabel221 = new javax.swing.JLabel();
        jPanel53 = new javax.swing.JPanel();
        jLabel224 = new javax.swing.JLabel();
        jLabel75 = new javax.swing.JLabel();
        jPanel54 = new javax.swing.JPanel();
        jLabel226 = new javax.swing.JLabel();
        jLabel321 = new javax.swing.JLabel();
        jPanel55 = new javax.swing.JPanel();
        jLabel228 = new javax.swing.JLabel();
        jLabel322 = new javax.swing.JLabel();
        jPanel56 = new javax.swing.JPanel();
        jLabel230 = new javax.swing.JLabel();
        jLabel323 = new javax.swing.JLabel();
        jPanel57 = new javax.swing.JPanel();
        jLabel233 = new javax.swing.JLabel();
        jLabel324 = new javax.swing.JLabel();
        jPanel58 = new javax.swing.JPanel();
        jLabel235 = new javax.swing.JLabel();
        jLabel325 = new javax.swing.JLabel();
        jLabel90 = new javax.swing.JLabel();
        jLabel91 = new javax.swing.JLabel();
        jLabel47 = new javax.swing.JLabel();
        jLabel146 = new javax.swing.JLabel();
        settings = new javax.swing.JPanel();
        jPanel7 = new javax.swing.JPanel();
        jPanel12 = new javax.swing.JPanel();
        jSeparator9 = new javax.swing.JSeparator();
        jLabel152 = new javax.swing.JLabel();
        jTextField12 = new javax.swing.JTextField();
        jButton8 = new javax.swing.JButton();
        jLabel62 = new javax.swing.JLabel();
        jTextField13 = new javax.swing.JTextField();
        jButton3 = new javax.swing.JButton();
        jLabel30 = new javax.swing.JLabel();
        jButton2 = new javax.swing.JButton();
        jButton7 = new javax.swing.JButton();
        jLabel19 = new javax.swing.JLabel();
        jPanel59 = new javax.swing.JPanel();
        jLabel239 = new javax.swing.JLabel();
        jLabel241 = new javax.swing.JLabel();
        jPanel61 = new javax.swing.JPanel();
        jLabel244 = new javax.swing.JLabel();
        jLabel79 = new javax.swing.JLabel();
        jPanel62 = new javax.swing.JPanel();
        jLabel246 = new javax.swing.JLabel();
        jLabel331 = new javax.swing.JLabel();
        jPanel63 = new javax.swing.JPanel();
        jLabel248 = new javax.swing.JLabel();
        jLabel332 = new javax.swing.JLabel();
        jPanel64 = new javax.swing.JPanel();
        jLabel250 = new javax.swing.JLabel();
        jLabel333 = new javax.swing.JLabel();
        jPanel65 = new javax.swing.JPanel();
        jLabel253 = new javax.swing.JLabel();
        jLabel334 = new javax.swing.JLabel();
        jPanel66 = new javax.swing.JPanel();
        jLabel255 = new javax.swing.JLabel();
        jLabel335 = new javax.swing.JLabel();
        jLabel92 = new javax.swing.JLabel();
        jLabel93 = new javax.swing.JLabel();
        jLabel48 = new javax.swing.JLabel();
        jLabel143 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Money on the run");
        setLocationByPlatform(true);
        setPreferredSize(new java.awt.Dimension(1280, 720));
        setResizable(false);
        setSize(new java.awt.Dimension(1280, 720));

        main_panel.setMinimumSize(new java.awt.Dimension(1280, 720));
        main_panel.setLayout(new java.awt.CardLayout());

        jDefault.setMinimumSize(new java.awt.Dimension(1280, 720));
        jDefault.setPreferredSize(new java.awt.Dimension(1280, 720));
        jDefault.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel1.setBackground(new java.awt.Color(240, 244, 248));
        jPanel1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel1.setPreferredSize(new java.awt.Dimension(200, 680));
        jPanel1.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel2.setBackground(new java.awt.Color(255, 255, 255));
        jPanel2.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel2.setForeground(new java.awt.Color(0, 51, 51));
        jPanel2.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel7.setBackground(new java.awt.Color(0, 153, 153));
        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(204, 51, 0));
        jLabel7.setText("Money");
        jPanel2.add(jLabel7, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, 140, 50));

        jLabel13.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/running_money_logo.png"))); // NOI18N
        jLabel13.setText("jLabel2");
        jPanel2.add(jLabel13, new org.netbeans.lib.awtextra.AbsoluteConstraints(200, 50, 60, -1));

        jLabel20.setBackground(new java.awt.Color(0, 153, 153));
        jLabel20.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel20.setForeground(new java.awt.Color(0, 204, 204));
        jLabel20.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel20MouseClicked(evt);
            }
        });
        jPanel2.add(jLabel20, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 180, -1, 30));

        jPanel5.setForeground(new java.awt.Color(255, 255, 255));
        jPanel5.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jPanel5MouseClicked(evt);
            }
        });
        jPanel5.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel22.setBackground(new java.awt.Color(0, 153, 153));
        jLabel22.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel22.setForeground(new java.awt.Color(255, 51, 0));
        jLabel22.setText("Home");
        jLabel22.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel22MouseClicked(evt);
            }
        });
        jPanel5.add(jLabel22, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel58.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/home.png"))); // NOI18N
        jLabel58.setText("icon");
        jPanel5.add(jLabel58, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 10, 130, 40));

        jPanel2.add(jPanel5, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, 250, 40));

        jPanel6.setBackground(new java.awt.Color(255, 255, 255));
        jPanel6.setForeground(new java.awt.Color(0, 51, 51));
        jPanel6.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel24.setBackground(new java.awt.Color(0, 153, 153));
        jLabel24.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel24.setText("Personal Info");
        jLabel24.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel24MouseClicked(evt);
            }
        });
        jPanel6.add(jLabel24, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 160, 40));

        jLabel286.setForeground(new java.awt.Color(255, 51, 0));
        jLabel286.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/personal.png"))); // NOI18N
        jLabel286.setText("icon");
        jPanel6.add(jLabel286, new org.netbeans.lib.awtextra.AbsoluteConstraints(-50, 10, 90, 50));

        jPanel2.add(jPanel6, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 180, 250, 40));

        jPanel24.setBackground(new java.awt.Color(255, 255, 255));
        jPanel24.setForeground(new java.awt.Color(0, 51, 51));
        jPanel24.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel26.setBackground(new java.awt.Color(0, 153, 153));
        jLabel26.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel26.setText("Security & Sign-in");
        jLabel26.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel26MouseClicked(evt);
            }
        });
        jPanel24.add(jLabel26, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel287.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/sec.png"))); // NOI18N
        jLabel287.setText("icon");
        jPanel24.add(jLabel287, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 120, 50));

        jPanel2.add(jPanel24, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 220, 250, 40));

        jPanel25.setBackground(new java.awt.Color(255, 255, 255));
        jPanel25.setForeground(new java.awt.Color(0, 51, 51));
        jPanel25.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel28.setBackground(new java.awt.Color(0, 153, 153));
        jLabel28.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel28.setText("Savings History");
        jLabel28.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel28MouseClicked(evt);
            }
        });
        jPanel25.add(jLabel28, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel288.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/savings.png"))); // NOI18N
        jLabel288.setText("icon");
        jPanel25.add(jLabel288, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -30, 110, 60));

        jPanel2.add(jPanel25, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, 250, 40));

        jPanel27.setBackground(new java.awt.Color(255, 255, 255));
        jPanel27.setForeground(new java.awt.Color(0, 51, 51));
        jPanel27.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel33.setBackground(new java.awt.Color(0, 153, 153));
        jLabel33.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel33.setText("Allowance & Expenses");
        jLabel33.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel33MouseClicked(evt);
            }
        });
        jPanel27.add(jLabel33, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, -1, 40));

        jLabel289.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/allowance.png"))); // NOI18N
        jLabel289.setText("icon");
        jPanel27.add(jLabel289, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -60, 110, 90));

        jPanel2.add(jPanel27, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 300, 250, 40));

        jPanel28.setBackground(new java.awt.Color(255, 255, 255));
        jPanel28.setForeground(new java.awt.Color(0, 51, 51));
        jPanel28.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel35.setBackground(new java.awt.Color(0, 153, 153));
        jLabel35.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel35.setText("Settings");
        jLabel35.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel35MouseClicked(evt);
            }
        });
        jPanel28.add(jLabel35, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel290.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/set.png"))); // NOI18N
        jLabel290.setText("icon");
        jPanel28.add(jLabel290, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 0, 110, 60));

        jPanel2.add(jPanel28, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 340, 250, 40));

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(204, 51, 0));
        jLabel6.setText("on the");
        jPanel2.add(jLabel6, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 60, -1, -1));

        jPanel1.add(jPanel2, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 300, 660));

        jPanel8.setBackground(new java.awt.Color(255, 255, 255));
        jPanel8.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel8.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel5.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(153, 153, 153));
        jLabel5.setText("Profile settings to edit your display name and indicate your profile picture.");
        jPanel8.add(jLabel5, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 60, -1, 20));

        jButton1.setBackground(new java.awt.Color(204, 51, 0));
        jButton1.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jButton1.setForeground(new java.awt.Color(255, 255, 255));
        jButton1.setText("Create New Report");
        jButton1.setBorder(javax.swing.BorderFactory.createTitledBorder(""));
        jButton1.addActionListener(this::jButton1ActionPerformed);
        jPanel8.add(jButton1, new org.netbeans.lib.awtextra.AbsoluteConstraints(210, 390, 150, 30));

        jLabel50.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        jLabel50.setForeground(new java.awt.Color(204, 51, 0));
        jLabel50.setText("Submit New Report?");
        jPanel8.add(jLabel50, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 390, -1, 30));

        home_log_out.setBackground(new java.awt.Color(0, 102, 102));
        home_log_out.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        home_log_out.setForeground(new java.awt.Color(255, 255, 255));
        home_log_out.setText("Logout");
        home_log_out.addActionListener(this::home_log_outActionPerformed);
        jPanel8.add(home_log_out, new org.netbeans.lib.awtextra.AbsoluteConstraints(470, 390, 90, 30));

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        jLabel4.setText("Profile & Picture");
        jPanel8.add(jLabel4, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 20, -1, -1));
        jPanel8.add(jSeparator8, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 80, -1, -1));
        jPanel8.add(jSeparator2, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 370, 510, 10));

        image_label.setForeground(new java.awt.Color(102, 102, 102));
        image_label.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        image_label.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));
        image_label.setPreferredSize(new java.awt.Dimension(209, 156));
        jPanel8.add(image_label, new org.netbeans.lib.awtextra.AbsoluteConstraints(220, 100, 280, 240));

        home_display_name.setFont(new java.awt.Font("URW Gothic", 1, 20)); // NOI18N
        home_display_name.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        home_display_name.setText("Display Name");
        jPanel8.add(home_display_name, new org.netbeans.lib.awtextra.AbsoluteConstraints(180, 340, 360, -1));

        jButton4.setBackground(new java.awt.Color(204, 51, 0));
        jButton4.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton4.setForeground(new java.awt.Color(255, 255, 255));
        jButton4.setText("Upload Photo");
        jButton4.addActionListener(this::jButton4ActionPerformed);
        jPanel8.add(jButton4, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 100, 120, 30));
        jPanel8.add(jSeparator4, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 90, 510, 10));

        jButton9.setForeground(new java.awt.Color(204, 51, 0));
        jButton9.setText("Delete Photo");
        jButton9.setBorder(null);
        jButton9.addActionListener(this::jButton9ActionPerformed);
        jPanel8.add(jButton9, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 140, 120, 30));

        jPanel1.add(jPanel8, new org.netbeans.lib.awtextra.AbsoluteConstraints(500, 120, 610, 450));

        jLabel41.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel41.setText("jLabel41");
        jPanel1.add(jLabel41, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 7160, 4020));

        jDefault.add(jPanel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1280, 720));

        main_panel.add(jDefault, "card2");

        personal_info.setMinimumSize(new java.awt.Dimension(1280, 720));
        personal_info.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel9.setBackground(new java.awt.Color(255, 255, 255));
        jPanel9.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton5.setBackground(new java.awt.Color(228, 77, 38));
        jButton5.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        jButton5.setForeground(new java.awt.Color(255, 255, 255));
        jButton5.setText("Save Changes");
        jButton5.addActionListener(this::jButton5ActionPerformed);

        jLabel280.setFont(new java.awt.Font("URW Gothic", 1, 20)); // NOI18N
        jLabel280.setForeground(new java.awt.Color(255, 51, 51));
        jLabel280.setText("Gender *");

        personal_last_name.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        personal_last_name.setForeground(new java.awt.Color(204, 204, 204));
        personal_last_name.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        personal_last_name.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                personal_last_nameFocusGained(evt);
            }
            public void focusLost(java.awt.event.FocusEvent evt) {
                personal_last_nameFocusLost(evt);
            }
        });
        personal_last_name.addActionListener(this::personal_last_nameActionPerformed);

        jLabel278.setFont(new java.awt.Font("URW Gothic", 1, 20)); // NOI18N
        jLabel278.setForeground(new java.awt.Color(255, 51, 51));
        jLabel278.setText("Last Name*");

        personal_first_name.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        personal_first_name.setForeground(new java.awt.Color(204, 204, 204));
        personal_first_name.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        personal_first_name.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                personal_first_nameFocusGained(evt);
            }
            public void focusLost(java.awt.event.FocusEvent evt) {
                personal_first_nameFocusLost(evt);
            }
        });

        jLabel277.setFont(new java.awt.Font("URW Gothic", 1, 19)); // NOI18N
        jLabel277.setForeground(new java.awt.Color(255, 51, 51));
        jLabel277.setText("First Name *");

        personal_display_name.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        personal_display_name.setForeground(new java.awt.Color(204, 204, 204));
        personal_display_name.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                personal_display_nameFocusGained(evt);
            }
            public void focusLost(java.awt.event.FocusEvent evt) {
                personal_display_nameFocusLost(evt);
            }
        });
        personal_display_name.addActionListener(this::personal_display_nameActionPerformed);

        jLabel170.setFont(new java.awt.Font("URW Gothic", 1, 19)); // NOI18N
        jLabel170.setForeground(new java.awt.Color(255, 51, 51));
        jLabel170.setText("Display Name *");

        personal_image.setForeground(new java.awt.Color(102, 102, 102));
        personal_image.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        personal_image.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        personal_gender.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Male", "Female", "Others", "Prefer not to say" }));
        personal_gender.addActionListener(this::personal_genderActionPerformed);

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        jLabel8.setText("Personal Information");

        jLabel9.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(153, 153, 153));
        jLabel9.setText("Personal settings to fill up all necessary information details.");

        javax.swing.GroupLayout jPanel9Layout = new javax.swing.GroupLayout(jPanel9);
        jPanel9.setLayout(jPanel9Layout);
        jPanel9Layout.setHorizontalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jSeparator5, javax.swing.GroupLayout.PREFERRED_SIZE, 432, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel9Layout.createSequentialGroup()
                            .addGap(55, 55, 55)
                            .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jLabel170)
                                .addGroup(jPanel9Layout.createSequentialGroup()
                                    .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(personal_first_name, javax.swing.GroupLayout.PREFERRED_SIZE, 178, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel277)
                                        .addComponent(jLabel280))
                                    .addGap(18, 18, 18)
                                    .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel278)
                                        .addComponent(personal_last_name, javax.swing.GroupLayout.PREFERRED_SIZE, 207, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                .addComponent(personal_gender, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(personal_display_name)))
                        .addGroup(jPanel9Layout.createSequentialGroup()
                            .addGap(168, 168, 168)
                            .addComponent(personal_image, javax.swing.GroupLayout.PREFERRED_SIZE, 158, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addGap(0, 36, Short.MAX_VALUE))
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(26, 26, 26)
                        .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel9)
                            .addComponent(jLabel8)))
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(175, 175, 175)
                        .addComponent(jButton5, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel9Layout.setVerticalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addComponent(jLabel8)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel9)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator5, javax.swing.GroupLayout.PREFERRED_SIZE, 3, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(28, 28, 28)
                .addComponent(personal_image, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel170)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(personal_display_name, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel277)
                    .addComponent(jLabel278))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(personal_first_name, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(personal_last_name, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(jLabel280)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(personal_gender, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jButton5, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(50, 50, 50))
        );

        personal_info.add(jPanel9, new org.netbeans.lib.awtextra.AbsoluteConstraints(600, 54, 500, 590));

        jPanel3.setBackground(new java.awt.Color(255, 255, 255));
        jPanel3.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel3.setPreferredSize(new java.awt.Dimension(1280, 680));
        jPanel3.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel29.setBackground(new java.awt.Color(255, 255, 255));
        jPanel29.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel29.setForeground(new java.awt.Color(0, 51, 51));
        jPanel29.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel14.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/running_money_logo.png"))); // NOI18N
        jLabel14.setText("jLabel2");
        jPanel29.add(jLabel14, new org.netbeans.lib.awtextra.AbsoluteConstraints(200, 50, 60, -1));

        jLabel37.setBackground(new java.awt.Color(0, 153, 153));
        jLabel37.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel37.setForeground(new java.awt.Color(0, 204, 204));
        jLabel37.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel37MouseClicked(evt);
            }
        });
        jPanel29.add(jLabel37, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 180, -1, 30));

        jPanel31.setBackground(new java.awt.Color(255, 255, 255));
        jPanel31.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel38.setBackground(new java.awt.Color(0, 153, 153));
        jLabel38.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel38.setText("Home");
        jLabel38.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel38MouseClicked(evt);
            }
        });
        jPanel31.add(jLabel38, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 160, 40));

        jLabel39.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/home.png"))); // NOI18N
        jLabel39.setText("icon");
        jPanel31.add(jLabel39, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 10, 130, 40));

        jPanel29.add(jPanel31, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, 250, 40));

        jPanel32.setForeground(new java.awt.Color(0, 51, 51));
        jPanel32.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel189.setBackground(new java.awt.Color(0, 153, 153));
        jLabel189.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel189.setForeground(new java.awt.Color(255, 51, 0));
        jLabel189.setText("Personal Info");
        jLabel189.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel189MouseClicked(evt);
            }
        });
        jPanel32.add(jLabel189, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel190.setForeground(new java.awt.Color(255, 51, 0));
        jLabel190.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/personal.png"))); // NOI18N
        jLabel190.setText("icon");
        jPanel32.add(jLabel190, new org.netbeans.lib.awtextra.AbsoluteConstraints(-50, 10, 90, 50));

        jPanel29.add(jPanel32, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 180, 250, 40));

        jPanel33.setBackground(new java.awt.Color(255, 255, 255));
        jPanel33.setForeground(new java.awt.Color(0, 51, 51));
        jPanel33.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel191.setBackground(new java.awt.Color(0, 153, 153));
        jLabel191.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel191.setText("Security & Sign-in");
        jLabel191.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel191MouseClicked(evt);
            }
        });
        jPanel33.add(jLabel191, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel192.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/sec.png"))); // NOI18N
        jLabel192.setText("icon");
        jPanel33.add(jLabel192, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 120, 50));

        jPanel29.add(jPanel33, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 220, 250, 40));

        jPanel34.setBackground(new java.awt.Color(255, 255, 255));
        jPanel34.setForeground(new java.awt.Color(0, 51, 51));
        jPanel34.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel193.setBackground(new java.awt.Color(0, 153, 153));
        jLabel193.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel193.setText("Savings History");
        jLabel193.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel193MouseClicked(evt);
            }
        });
        jPanel34.add(jLabel193, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel194.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/savings.png"))); // NOI18N
        jLabel194.setText("icon");
        jPanel34.add(jLabel194, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -30, 110, 60));

        jPanel29.add(jPanel34, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, 250, 40));

        jPanel35.setBackground(new java.awt.Color(255, 255, 255));
        jPanel35.setForeground(new java.awt.Color(0, 51, 51));
        jPanel35.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel196.setBackground(new java.awt.Color(0, 153, 153));
        jLabel196.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel196.setText("Allowance & Expenses");
        jLabel196.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel196MouseClicked(evt);
            }
        });
        jPanel35.add(jLabel196, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, -1, 40));

        jLabel197.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/allowance.png"))); // NOI18N
        jLabel197.setText("icon");
        jPanel35.add(jLabel197, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -60, 110, 90));

        jPanel29.add(jPanel35, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 300, 250, 40));

        jPanel36.setBackground(new java.awt.Color(255, 255, 255));
        jPanel36.setForeground(new java.awt.Color(0, 51, 51));
        jPanel36.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel198.setBackground(new java.awt.Color(0, 153, 153));
        jLabel198.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel198.setText("Settings");
        jLabel198.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel198MouseClicked(evt);
            }
        });
        jPanel36.add(jLabel198, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel199.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/set.png"))); // NOI18N
        jLabel199.setText("icon");
        jPanel36.add(jLabel199, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 0, 110, 60));

        jPanel29.add(jPanel36, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 340, 250, 40));

        jLabel57.setBackground(new java.awt.Color(0, 153, 153));
        jLabel57.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel57.setForeground(new java.awt.Color(204, 51, 0));
        jLabel57.setText("Money");
        jPanel29.add(jLabel57, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, 140, 50));

        jLabel60.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel60.setForeground(new java.awt.Color(204, 51, 0));
        jLabel60.setText("on the");
        jPanel29.add(jLabel60, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 60, -1, -1));

        jPanel3.add(jPanel29, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 300, 660));

        jLabel32.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel32.setText("jLabel32");
        jPanel3.add(jLabel32, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 10, -1, -1));

        personal_info.add(jPanel3, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, 720));
        personal_info.add(jLabel42, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 1630, 780));

        main_panel.add(personal_info, "card3");

        security.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel10.setBackground(new java.awt.Color(0, 102, 102));
        jPanel10.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel10.setPreferredSize(new java.awt.Dimension(1280, 680));
        jPanel10.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel21.setBackground(new java.awt.Color(255, 255, 255));
        jPanel21.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jLabel31.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        jLabel31.setText("Security Settings");

        jLabel10.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(153, 153, 153));
        jLabel10.setText("Manage your account security settings.");

        jPanel4.setBackground(new java.awt.Color(255, 255, 255));
        jPanel4.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel21.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel21.setText("Change Username");

        jLabel23.setForeground(new java.awt.Color(153, 153, 153));
        jLabel23.setText("Update your username for your account.");

        jButton6.setBackground(new java.awt.Color(204, 51, 0));
        jButton6.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton6.setForeground(new java.awt.Color(255, 255, 255));
        jButton6.setText("Update");
        jButton6.setBorder(javax.swing.BorderFactory.createCompoundBorder());
        jButton6.addActionListener(this::jButton6ActionPerformed);

        jLabel46.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/change un.png"))); // NOI18N
        jLabel46.setText("jLabel46");

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addComponent(jLabel46, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(30, 30, 30)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel21)
                    .addComponent(jLabel23))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jButton6, javax.swing.GroupLayout.PREFERRED_SIZE, 97, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jButton6, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(jLabel21)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel23)))
                .addGap(21, 21, 21))
            .addComponent(jLabel46, javax.swing.GroupLayout.Alignment.TRAILING)
        );

        jPanel17.setBackground(new java.awt.Color(255, 255, 255));
        jPanel17.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel25.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/change pass.png"))); // NOI18N
        jLabel25.setText("jLabel19");

        jLabel27.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel27.setText("Change Password");

        jLabel29.setForeground(new java.awt.Color(153, 153, 153));
        jLabel29.setText("Update your password to keep your account secure.");

        jButton12.setBackground(new java.awt.Color(255, 153, 51));
        jButton12.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton12.setForeground(new java.awt.Color(255, 255, 255));
        jButton12.setText("Update");
        jButton12.setBorder(javax.swing.BorderFactory.createCompoundBorder());
        jButton12.addActionListener(this::jButton12ActionPerformed);

        javax.swing.GroupLayout jPanel17Layout = new javax.swing.GroupLayout(jPanel17);
        jPanel17.setLayout(jPanel17Layout);
        jPanel17Layout.setHorizontalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addComponent(jLabel25, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(29, 29, 29)
                .addGroup(jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel27)
                    .addComponent(jLabel29))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 65, Short.MAX_VALUE)
                .addComponent(jButton12, javax.swing.GroupLayout.PREFERRED_SIZE, 97, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18))
        );
        jPanel17Layout.setVerticalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel25)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jButton12, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel17Layout.createSequentialGroup()
                        .addComponent(jLabel27)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel29))))
        );

        jPanel20.setBackground(new java.awt.Color(255, 255, 255));
        jPanel20.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel40.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel40.setText("Change Recovery Code");

        jLabel43.setForeground(new java.awt.Color(153, 153, 153));
        jLabel43.setText("Update your recovery code for account access.");

        jButton10.setBackground(new java.awt.Color(0, 153, 153));
        jButton10.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton10.setForeground(new java.awt.Color(255, 255, 255));
        jButton10.setText("Update");
        jButton10.setBorder(javax.swing.BorderFactory.createCompoundBorder());
        jButton10.addActionListener(this::jButton10ActionPerformed);

        jLabel49.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/change code.png"))); // NOI18N
        jLabel49.setText("jLabel49");

        javax.swing.GroupLayout jPanel20Layout = new javax.swing.GroupLayout(jPanel20);
        jPanel20.setLayout(jPanel20Layout);
        jPanel20Layout.setHorizontalGroup(
            jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel20Layout.createSequentialGroup()
                .addComponent(jLabel49, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(29, 29, 29)
                .addGroup(jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel40)
                    .addComponent(jLabel43))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jButton10, javax.swing.GroupLayout.PREFERRED_SIZE, 97, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(17, 17, 17))
        );
        jPanel20Layout.setVerticalGroup(
            jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel20Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(jPanel20Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jButton10, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel20Layout.createSequentialGroup()
                        .addComponent(jLabel40)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel43)))
                .addGap(21, 21, 21))
            .addComponent(jLabel49, javax.swing.GroupLayout.Alignment.TRAILING)
        );

        javax.swing.GroupLayout jPanel21Layout = new javax.swing.GroupLayout(jPanel21);
        jPanel21.setLayout(jPanel21Layout);
        jPanel21Layout.setHorizontalGroup(
            jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel21Layout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jSeparator3)
                    .addComponent(jPanel17, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel20, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel10)
                    .addComponent(jLabel31))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel21Layout.setVerticalGroup(
            jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel21Layout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addComponent(jLabel31)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel10)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jSeparator3, javax.swing.GroupLayout.PREFERRED_SIZE, 11, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jPanel17, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(32, 32, 32)
                .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(30, 30, 30)
                .addComponent(jPanel20, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(55, Short.MAX_VALUE))
        );

        jPanel10.add(jPanel21, new org.netbeans.lib.awtextra.AbsoluteConstraints(490, 110, 610, 490));

        jPanel22.setBackground(new java.awt.Color(255, 255, 255));
        jPanel22.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel22.setForeground(new java.awt.Color(0, 51, 51));
        jPanel22.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel16.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/running_money_logo.png"))); // NOI18N
        jLabel16.setText("jLabel2");
        jPanel22.add(jLabel16, new org.netbeans.lib.awtextra.AbsoluteConstraints(200, 50, 60, -1));

        jLabel81.setBackground(new java.awt.Color(0, 153, 153));
        jLabel81.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel81.setForeground(new java.awt.Color(0, 204, 204));
        jLabel81.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel81MouseClicked(evt);
            }
        });
        jPanel22.add(jLabel81, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 180, -1, 30));

        jPanel37.setBackground(new java.awt.Color(255, 255, 255));
        jPanel37.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel173.setBackground(new java.awt.Color(0, 153, 153));
        jLabel173.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel173.setText("Home");
        jLabel173.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel173MouseClicked(evt);
            }
        });
        jPanel37.add(jLabel173, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel67.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/home.png"))); // NOI18N
        jLabel67.setText("icon");
        jPanel37.add(jLabel67, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 10, 130, 40));

        jPanel22.add(jPanel37, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, 250, 40));

        jPanel38.setBackground(new java.awt.Color(255, 255, 255));
        jPanel38.setForeground(new java.awt.Color(0, 51, 51));
        jPanel38.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel175.setBackground(new java.awt.Color(0, 153, 153));
        jLabel175.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel175.setText("Personal Info");
        jLabel175.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel175MouseClicked(evt);
            }
        });
        jPanel38.add(jLabel175, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel301.setForeground(new java.awt.Color(255, 51, 0));
        jLabel301.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/personal.png"))); // NOI18N
        jLabel301.setText("icon");
        jPanel38.add(jLabel301, new org.netbeans.lib.awtextra.AbsoluteConstraints(-50, 10, 90, 50));

        jPanel22.add(jPanel38, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 180, 250, 40));

        jPanel39.setForeground(new java.awt.Color(204, 204, 204));
        jPanel39.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel177.setBackground(new java.awt.Color(0, 153, 153));
        jLabel177.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel177.setForeground(new java.awt.Color(255, 51, 0));
        jLabel177.setText("Security & Sign-in");
        jLabel177.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel177MouseClicked(evt);
            }
        });
        jPanel39.add(jLabel177, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel302.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/sec.png"))); // NOI18N
        jLabel302.setText("icon");
        jPanel39.add(jLabel302, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 120, 50));

        jPanel22.add(jPanel39, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 220, 250, 40));

        jPanel40.setBackground(new java.awt.Color(255, 255, 255));
        jPanel40.setForeground(new java.awt.Color(0, 51, 51));
        jPanel40.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel179.setBackground(new java.awt.Color(0, 153, 153));
        jLabel179.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel179.setText("Savings History");
        jLabel179.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel179MouseClicked(evt);
            }
        });
        jPanel40.add(jLabel179, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel303.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/savings.png"))); // NOI18N
        jLabel303.setText("icon");
        jPanel40.add(jLabel303, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -30, 110, 60));

        jPanel22.add(jPanel40, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, 250, 40));

        jPanel41.setBackground(new java.awt.Color(255, 255, 255));
        jPanel41.setForeground(new java.awt.Color(0, 51, 51));
        jPanel41.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel182.setBackground(new java.awt.Color(0, 153, 153));
        jLabel182.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel182.setText("Allowance & Expenses");
        jLabel182.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel182MouseClicked(evt);
            }
        });
        jPanel41.add(jLabel182, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, -1, 40));

        jLabel304.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/allowance.png"))); // NOI18N
        jLabel304.setText("icon");
        jPanel41.add(jLabel304, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -60, 110, 90));

        jPanel22.add(jPanel41, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 300, 250, 40));

        jPanel42.setBackground(new java.awt.Color(255, 255, 255));
        jPanel42.setForeground(new java.awt.Color(0, 51, 51));
        jPanel42.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel184.setBackground(new java.awt.Color(0, 153, 153));
        jLabel184.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel184.setText("Settings");
        jLabel184.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel184MouseClicked(evt);
            }
        });
        jPanel42.add(jLabel184, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel305.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/set.png"))); // NOI18N
        jLabel305.setText("icon");
        jPanel42.add(jLabel305, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 0, 110, 60));

        jPanel22.add(jPanel42, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 340, 250, 40));

        jLabel64.setBackground(new java.awt.Color(0, 153, 153));
        jLabel64.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel64.setForeground(new java.awt.Color(204, 51, 0));
        jLabel64.setText("Money");
        jPanel22.add(jLabel64, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, 140, 50));

        jLabel65.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel65.setForeground(new java.awt.Color(204, 51, 0));
        jLabel65.setText("on the");
        jPanel22.add(jLabel65, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 60, -1, -1));

        jPanel10.add(jPanel22, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 300, 660));

        jLabel44.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel44.setText("jLabel44");
        jPanel10.add(jLabel44, new org.netbeans.lib.awtextra.AbsoluteConstraints(-40, 0, -1, -1));
        jPanel10.add(jSeparator10, new org.netbeans.lib.awtextra.AbsoluteConstraints(1250, 300, -1, -1));

        security.add(jPanel10, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1280, 720));

        jLabel144.setText("jLabel144");
        security.add(jLabel144, new org.netbeans.lib.awtextra.AbsoluteConstraints(-10, -20, -1, -1));

        main_panel.add(security, "card5");

        history.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel13.setBackground(new java.awt.Color(0, 102, 102));
        jPanel13.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel13.setPreferredSize(new java.awt.Dimension(1280, 680));
        jPanel13.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel102.setFont(new java.awt.Font("URW Gothic", 1, 29)); // NOI18N
        jLabel102.setForeground(new java.awt.Color(255, 51, 51));
        jLabel102.setText("History");
        jPanel13.add(jLabel102, new org.netbeans.lib.awtextra.AbsoluteConstraints(740, 50, -1, -1));

        jLabel157.setFont(jLabel157.getFont().deriveFont(jLabel157.getFont().getStyle() | java.awt.Font.BOLD, 16));
        jLabel157.setForeground(new java.awt.Color(255, 51, 51));
        jLabel157.setText("Search Date:");
        jPanel13.add(jLabel157, new org.netbeans.lib.awtextra.AbsoluteConstraints(410, 140, -1, -1));

        jScrollPane2.setBackground(new java.awt.Color(0, 51, 51));
        jScrollPane2.setForeground(new java.awt.Color(0, 204, 204));
        jScrollPane2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jScrollPane2MouseClicked(evt);
            }
        });

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Date", "Needs", "Wants", "Savings", "Others"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jTable1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTable1MouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(jTable1);

        jPanel13.add(jScrollPane2, new org.netbeans.lib.awtextra.AbsoluteConstraints(410, 230, 760, 390));

        jPanel43.setBackground(new java.awt.Color(255, 255, 255));
        jPanel43.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel43.setForeground(new java.awt.Color(0, 51, 51));
        jPanel43.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel188.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/running_money_logo.png"))); // NOI18N
        jLabel188.setText("jLabel2");
        jPanel43.add(jLabel188, new org.netbeans.lib.awtextra.AbsoluteConstraints(200, 50, 60, -1));

        jLabel201.setBackground(new java.awt.Color(0, 153, 153));
        jLabel201.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel201.setForeground(new java.awt.Color(0, 204, 204));
        jLabel201.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel201MouseClicked(evt);
            }
        });
        jPanel43.add(jLabel201, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 180, -1, 30));

        jPanel45.setBackground(new java.awt.Color(255, 255, 255));
        jPanel45.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel204.setBackground(new java.awt.Color(0, 153, 153));
        jLabel204.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel204.setText("Home");
        jLabel204.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel204MouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                jLabel204MouseEntered(evt);
            }
        });
        jPanel45.add(jLabel204, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel71.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/home.png"))); // NOI18N
        jLabel71.setText("icon");
        jPanel45.add(jLabel71, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 10, 130, 40));

        jPanel43.add(jPanel45, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, 250, 40));

        jPanel46.setBackground(new java.awt.Color(255, 255, 255));
        jPanel46.setForeground(new java.awt.Color(0, 51, 51));
        jPanel46.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel206.setBackground(new java.awt.Color(0, 153, 153));
        jLabel206.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel206.setText("Personal Info");
        jLabel206.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel206MouseClicked(evt);
            }
        });
        jPanel46.add(jLabel206, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel311.setForeground(new java.awt.Color(255, 51, 0));
        jLabel311.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/personal.png"))); // NOI18N
        jLabel311.setText("icon");
        jPanel46.add(jLabel311, new org.netbeans.lib.awtextra.AbsoluteConstraints(-50, 10, 90, 50));

        jPanel43.add(jPanel46, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 180, 250, 40));

        jPanel47.setBackground(new java.awt.Color(255, 255, 255));
        jPanel47.setForeground(new java.awt.Color(0, 51, 51));
        jPanel47.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel208.setBackground(new java.awt.Color(0, 153, 153));
        jLabel208.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel208.setText("Security & Sign-in");
        jLabel208.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel208MouseClicked(evt);
            }
        });
        jPanel47.add(jLabel208, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 160, 40));

        jLabel312.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/sec.png"))); // NOI18N
        jLabel312.setText("icon");
        jPanel47.add(jLabel312, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 120, 50));

        jPanel43.add(jPanel47, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 220, 250, 40));

        jPanel48.setForeground(new java.awt.Color(0, 51, 51));
        jPanel48.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel210.setBackground(new java.awt.Color(0, 153, 153));
        jLabel210.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel210.setForeground(new java.awt.Color(255, 51, 0));
        jLabel210.setText("Savings History");
        jLabel210.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel210MouseClicked(evt);
            }
        });
        jPanel48.add(jLabel210, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel313.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/savings.png"))); // NOI18N
        jLabel313.setText("icon");
        jPanel48.add(jLabel313, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -30, 110, 60));

        jPanel43.add(jPanel48, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, 250, 40));

        jPanel49.setBackground(new java.awt.Color(255, 255, 255));
        jPanel49.setForeground(new java.awt.Color(0, 51, 51));
        jPanel49.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel213.setBackground(new java.awt.Color(0, 153, 153));
        jLabel213.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel213.setText("Allowance & Expenses");
        jLabel213.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel213MouseClicked(evt);
            }
        });
        jPanel49.add(jLabel213, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, -1, 40));

        jLabel314.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/allowance.png"))); // NOI18N
        jLabel314.setText("icon");
        jPanel49.add(jLabel314, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -60, 110, 90));

        jPanel43.add(jPanel49, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 300, 250, 40));

        jPanel50.setBackground(new java.awt.Color(255, 255, 255));
        jPanel50.setForeground(new java.awt.Color(0, 51, 51));
        jPanel50.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel215.setBackground(new java.awt.Color(0, 153, 153));
        jLabel215.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel215.setText("Settings");
        jLabel215.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel215MouseClicked(evt);
            }
        });
        jPanel50.add(jLabel215, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel315.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/set.png"))); // NOI18N
        jLabel315.setText("icon");
        jPanel50.add(jLabel315, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 0, 110, 60));

        jPanel43.add(jPanel50, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 340, 250, 40));

        jLabel77.setBackground(new java.awt.Color(0, 153, 153));
        jLabel77.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel77.setForeground(new java.awt.Color(204, 51, 0));
        jLabel77.setText("Money");
        jPanel43.add(jLabel77, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, 140, 50));

        jLabel78.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel78.setForeground(new java.awt.Color(204, 51, 0));
        jLabel78.setText("on the");
        jPanel43.add(jLabel78, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 60, -1, -1));

        jPanel13.add(jPanel43, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 300, 660));

        jDateChooserSearch.setMinimumSize(new java.awt.Dimension(90, 24));
        jPanel13.add(jDateChooserSearch, new org.netbeans.lib.awtextra.AbsoluteConstraints(520, 140, 180, -1));

        btnSearchDate.setBackground(new java.awt.Color(228, 77, 38));
        btnSearchDate.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnSearchDate.setForeground(new java.awt.Color(255, 255, 255));
        btnSearchDate.setText("Go");
        btnSearchDate.addActionListener(this::btnSearchDateActionPerformed);
        jPanel13.add(btnSearchDate, new org.netbeans.lib.awtextra.AbsoluteConstraints(710, 140, -1, -1));

        cmbDateRange.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Last 7 Days", "Last 30 Days", "Last 90 Days", "All Time" }));
        cmbDateRange.addActionListener(this::cmbDateRangeActionPerformed);
        jPanel13.add(cmbDateRange, new org.netbeans.lib.awtextra.AbsoluteConstraints(410, 190, 130, 30));

        jLabel45.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel45.setText("jLabel45");
        jPanel13.add(jLabel45, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, -1));

        history.add(jPanel13, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1280, 720));

        jLabel145.setText("jLabel145");
        history.add(jLabel145, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, -10, -1, -1));

        main_panel.add(history, "card6");

        allowances.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel16.setBackground(new java.awt.Color(0, 102, 102));
        jPanel16.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel16.setPreferredSize(new java.awt.Dimension(1280, 680));
        jPanel16.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel26.setBackground(new java.awt.Color(255, 255, 255));
        jPanel26.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel26.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel34.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        jLabel34.setText("Financial Activity Summary");
        jPanel26.add(jLabel34, new org.netbeans.lib.awtextra.AbsoluteConstraints(210, 10, -1, -1));

        jButton11.setBackground(new java.awt.Color(255, 153, 0));
        jButton11.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton11.setForeground(new java.awt.Color(255, 255, 255));
        jButton11.setText("Set New Goal");
        jButton11.setBorder(javax.swing.BorderFactory.createCompoundBorder());
        jButton11.addActionListener(this::jButton11ActionPerformed);
        jPanel26.add(jButton11, new org.netbeans.lib.awtextra.AbsoluteConstraints(390, 530, 150, 40));

        cmbFilterType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Overall", "Current Goal" }));
        cmbFilterType.addActionListener(this::cmbFilterTypeActionPerformed);
        jPanel26.add(cmbFilterType, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 270, 110, 30));

        btnGoalHistory.setBackground(new java.awt.Color(255, 51, 0));
        btnGoalHistory.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnGoalHistory.setForeground(new java.awt.Color(255, 255, 255));
        btnGoalHistory.setText("View Goal History");
        btnGoalHistory.setBorder(javax.swing.BorderFactory.createCompoundBorder());
        btnGoalHistory.addActionListener(this::btnGoalHistoryActionPerformed);
        jPanel26.add(btnGoalHistory, new org.netbeans.lib.awtextra.AbsoluteConstraints(190, 530, 160, 40));

        btnCancelGoal.setBackground(new java.awt.Color(255, 51, 0));
        btnCancelGoal.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnCancelGoal.setForeground(new java.awt.Color(255, 255, 255));
        btnCancelGoal.setText("Cancel Current Goal");
        btnCancelGoal.setBorder(javax.swing.BorderFactory.createCompoundBorder());
        btnCancelGoal.addActionListener(this::btnCancelGoalActionPerformed);
        jPanel26.add(btnCancelGoal, new org.netbeans.lib.awtextra.AbsoluteConstraints(580, 530, 160, 40));

        jPanel11.setBackground(new java.awt.Color(255, 255, 255));
        jPanel11.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jSeparator6.setForeground(new java.awt.Color(204, 204, 204));

        goal_name_describe1.setFont(new java.awt.Font("URW Gothic", 1, 19)); // NOI18N
        goal_name_describe1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        goal_name_describe1.setText("Goal Name: ");

        jSeparator7.setForeground(new java.awt.Color(204, 204, 204));

        Total_Savings1.setFont(new java.awt.Font("URW Gothic", 1, 18)); // NOI18N
        Total_Savings1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        Total_Savings1.setText("Target Savings:");

        jSeparator1.setOrientation(javax.swing.SwingConstants.VERTICAL);

        jLabel17.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/goal name.png"))); // NOI18N
        jLabel17.setText("jLabel17");

        jLabel18.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/target sav.png"))); // NOI18N
        jLabel18.setText("jLabel18");

        javax.swing.GroupLayout jPanel11Layout = new javax.swing.GroupLayout(jPanel11);
        jPanel11.setLayout(jPanel11Layout);
        jPanel11Layout.setHorizontalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addGap(31, 31, 31)
                .addComponent(jLabel17, javax.swing.GroupLayout.PREFERRED_SIZE, 39, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jSeparator6, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
                    .addComponent(goal_name_describe1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 57, Short.MAX_VALUE)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(34, 34, 34)
                .addComponent(jLabel18, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jSeparator7, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
                    .addComponent(Total_Savings1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(58, 58, 58))
        );
        jPanel11Layout.setVerticalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel11Layout.createSequentialGroup()
                .addContainerGap(16, Short.MAX_VALUE)
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel11Layout.createSequentialGroup()
                            .addGap(8, 8, 8)
                            .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel18)
                                    .addComponent(Total_Savings1))
                                .addComponent(jSeparator7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addGroup(jPanel11Layout.createSequentialGroup()
                        .addGap(41, 41, 41)
                        .addComponent(jSeparator6, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel17, javax.swing.GroupLayout.PREFERRED_SIZE, 53, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(goal_name_describe1)))
                .addGap(19, 19, 19))
        );

        jPanel26.add(jPanel11, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 140, 700, 90));

        jPanel14.setBackground(new java.awt.Color(255, 255, 255));
        jPanel14.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel12.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/total allow.png"))); // NOI18N
        jLabel12.setText("jLabel12");

        jLabel124.setFont(new java.awt.Font("URW Gothic", 1, 18)); // NOI18N
        jLabel124.setForeground(new java.awt.Color(255, 51, 51));
        jLabel124.setText("Total Allowance");

        total_allowance.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        total_allowance.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout jPanel14Layout = new javax.swing.GroupLayout(jPanel14);
        jPanel14.setLayout(jPanel14Layout);
        jPanel14Layout.setHorizontalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel14Layout.createSequentialGroup()
                .addGap(23, 23, 23)
                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(total_allowance, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 108, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel124))
                .addContainerGap(15, Short.MAX_VALUE))
        );
        jPanel14Layout.setVerticalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel14Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel124)
                .addGap(29, 29, 29)
                .addComponent(total_allowance, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(32, Short.MAX_VALUE))
        );

        jPanel26.add(jPanel14, new org.netbeans.lib.awtextra.AbsoluteConstraints(170, 270, 190, 210));

        jPanel18.setBackground(new java.awt.Color(255, 255, 255));
        jPanel18.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel126.setFont(new java.awt.Font("URW Gothic", 1, 18)); // NOI18N
        jLabel126.setForeground(new java.awt.Color(255, 51, 51));
        jLabel126.setText("Total Savings");

        jLabel15.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/total sav.png"))); // NOI18N
        jLabel15.setText("jLabel15");

        total_savings.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        total_savings.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout jPanel18Layout = new javax.swing.GroupLayout(jPanel18);
        jPanel18.setLayout(jPanel18Layout);
        jPanel18Layout.setHorizontalGroup(
            jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel18Layout.createSequentialGroup()
                .addContainerGap(13, Short.MAX_VALUE)
                .addGroup(jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(total_savings, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(jLabel126)
                        .addComponent(jLabel15, javax.swing.GroupLayout.PREFERRED_SIZE, 134, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(15, 15, 15))
        );
        jPanel18Layout.setVerticalGroup(
            jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel18Layout.createSequentialGroup()
                .addContainerGap(10, Short.MAX_VALUE)
                .addComponent(jLabel15, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel126)
                .addGap(26, 26, 26)
                .addComponent(total_savings, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(31, 31, 31))
        );

        jPanel26.add(jPanel18, new org.netbeans.lib.awtextra.AbsoluteConstraints(570, 270, 180, 210));

        jPanel19.setBackground(new java.awt.Color(255, 255, 255));
        jPanel19.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel127.setFont(new java.awt.Font("URW Gothic", 1, 18)); // NOI18N
        jLabel127.setForeground(new java.awt.Color(255, 51, 51));
        jLabel127.setText("Total Expenses");

        jLabel11.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/total exp.png"))); // NOI18N
        jLabel11.setText("jLabel11");

        total_expenses.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        total_expenses.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout jPanel19Layout = new javax.swing.GroupLayout(jPanel19);
        jPanel19.setLayout(jPanel19Layout);
        jPanel19Layout.setHorizontalGroup(
            jPanel19Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel19Layout.createSequentialGroup()
                .addGroup(jPanel19Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel19Layout.createSequentialGroup()
                        .addGap(31, 31, 31)
                        .addComponent(jLabel127))
                    .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 137, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel19Layout.createSequentialGroup()
                        .addGap(19, 19, 19)
                        .addComponent(total_expenses, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(19, Short.MAX_VALUE))
        );
        jPanel19Layout.setVerticalGroup(
            jPanel19Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel19Layout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel127)
                .addGap(28, 28, 28)
                .addComponent(total_expenses, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(32, Short.MAX_VALUE))
        );

        jPanel26.add(jPanel19, new org.netbeans.lib.awtextra.AbsoluteConstraints(370, 270, 190, 210));

        jPanel15.setBackground(new java.awt.Color(255, 255, 255));
        jPanel15.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("Starting Date");
        jLabel1.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);

        jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel2.setText("-");
        jLabel2.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);

        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("End-Date");
        jLabel3.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout jPanel15Layout = new javax.swing.GroupLayout(jPanel15);
        jPanel15.setLayout(jPanel15Layout);
        jPanel15Layout.setHorizontalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel15Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addComponent(jLabel1)
                .addGap(18, 18, 18)
                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel15Layout.setVerticalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel15Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(jLabel2)
                    .addComponent(jLabel3))
                .addContainerGap())
        );

        jPanel26.add(jPanel15, new org.netbeans.lib.awtextra.AbsoluteConstraints(280, 70, 230, 30));

        jPanel16.add(jPanel26, new org.netbeans.lib.awtextra.AbsoluteConstraints(420, 60, 800, 600));

        jPanel51.setBackground(new java.awt.Color(255, 255, 255));
        jPanel51.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel51.setForeground(new java.awt.Color(0, 51, 51));
        jPanel51.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel219.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/running_money_logo.png"))); // NOI18N
        jLabel219.setText("jLabel2");
        jPanel51.add(jLabel219, new org.netbeans.lib.awtextra.AbsoluteConstraints(200, 50, 60, -1));

        jLabel221.setBackground(new java.awt.Color(0, 153, 153));
        jLabel221.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel221.setForeground(new java.awt.Color(0, 204, 204));
        jLabel221.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel221MouseClicked(evt);
            }
        });
        jPanel51.add(jLabel221, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 180, -1, 30));

        jPanel53.setBackground(new java.awt.Color(255, 255, 255));
        jPanel53.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel224.setBackground(new java.awt.Color(0, 153, 153));
        jLabel224.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel224.setText("Home");
        jLabel224.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel224MouseClicked(evt);
            }
        });
        jPanel53.add(jLabel224, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 150, 40));

        jLabel75.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/home.png"))); // NOI18N
        jLabel75.setText("icon");
        jPanel53.add(jLabel75, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 10, 130, 40));

        jPanel51.add(jPanel53, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, 250, 40));

        jPanel54.setBackground(new java.awt.Color(255, 255, 255));
        jPanel54.setForeground(new java.awt.Color(0, 51, 51));
        jPanel54.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel226.setBackground(new java.awt.Color(0, 153, 153));
        jLabel226.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel226.setText("Personal Info");
        jLabel226.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel226MouseClicked(evt);
            }
        });
        jPanel54.add(jLabel226, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel321.setForeground(new java.awt.Color(255, 51, 0));
        jLabel321.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/personal.png"))); // NOI18N
        jLabel321.setText("icon");
        jPanel54.add(jLabel321, new org.netbeans.lib.awtextra.AbsoluteConstraints(-50, 10, 90, 50));

        jPanel51.add(jPanel54, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 180, 250, 40));

        jPanel55.setBackground(new java.awt.Color(255, 255, 255));
        jPanel55.setForeground(new java.awt.Color(0, 51, 51));
        jPanel55.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel228.setBackground(new java.awt.Color(0, 153, 153));
        jLabel228.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel228.setText("Security & Sign-in");
        jLabel228.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel228MouseClicked(evt);
            }
        });
        jPanel55.add(jLabel228, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel322.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/sec.png"))); // NOI18N
        jLabel322.setText("icon");
        jPanel55.add(jLabel322, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 120, 50));

        jPanel51.add(jPanel55, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 220, 250, 40));

        jPanel56.setBackground(new java.awt.Color(255, 255, 255));
        jPanel56.setForeground(new java.awt.Color(0, 51, 51));
        jPanel56.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel230.setBackground(new java.awt.Color(0, 153, 153));
        jLabel230.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel230.setText("Savings History");
        jLabel230.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel230MouseClicked(evt);
            }
        });
        jPanel56.add(jLabel230, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel323.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/savings.png"))); // NOI18N
        jLabel323.setText("icon");
        jPanel56.add(jLabel323, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -30, 110, 60));

        jPanel51.add(jPanel56, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, 250, 40));

        jPanel57.setForeground(new java.awt.Color(0, 51, 51));
        jPanel57.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel233.setBackground(new java.awt.Color(0, 153, 153));
        jLabel233.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel233.setForeground(new java.awt.Color(255, 51, 0));
        jLabel233.setText("Allowance & Expenses");
        jLabel233.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel233MouseClicked(evt);
            }
        });
        jPanel57.add(jLabel233, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, -1, 40));

        jLabel324.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/allowance.png"))); // NOI18N
        jLabel324.setText("icon");
        jPanel57.add(jLabel324, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -60, 110, 90));

        jPanel51.add(jPanel57, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 300, 250, 40));

        jPanel58.setBackground(new java.awt.Color(255, 255, 255));
        jPanel58.setForeground(new java.awt.Color(0, 51, 51));
        jPanel58.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel235.setBackground(new java.awt.Color(0, 153, 153));
        jLabel235.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel235.setText("Settings");
        jLabel235.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel235MouseClicked(evt);
            }
        });
        jPanel58.add(jLabel235, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 160, 40));

        jLabel325.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/set.png"))); // NOI18N
        jLabel325.setText("icon");
        jPanel58.add(jLabel325, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 0, 110, 60));

        jPanel51.add(jPanel58, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 340, 250, 40));

        jLabel90.setBackground(new java.awt.Color(0, 153, 153));
        jLabel90.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel90.setForeground(new java.awt.Color(204, 51, 0));
        jLabel90.setText("Money");
        jPanel51.add(jLabel90, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, 140, 50));

        jLabel91.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel91.setForeground(new java.awt.Color(204, 51, 0));
        jLabel91.setText("on the");
        jPanel51.add(jLabel91, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 60, -1, -1));

        jPanel16.add(jPanel51, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 300, 660));

        jLabel47.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel47.setText("jLabel47");
        jPanel16.add(jLabel47, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, -1));

        allowances.add(jPanel16, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1280, 720));

        jLabel146.setText("jLabel146");
        allowances.add(jLabel146, new org.netbeans.lib.awtextra.AbsoluteConstraints(-10, -10, -1, -1));

        main_panel.add(allowances, "card7");

        settings.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel7.setBackground(new java.awt.Color(0, 102, 102));
        jPanel7.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel7.setPreferredSize(new java.awt.Dimension(1280, 680));
        jPanel7.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel12.setBackground(new java.awt.Color(255, 255, 255));
        jPanel12.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jLabel152.setFont(new java.awt.Font("URW Gothic", 1, 18)); // NOI18N
        jLabel152.setForeground(new java.awt.Color(255, 51, 51));
        jLabel152.setText("Delete Account");

        jTextField12.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jTextField12.addActionListener(this::jTextField12ActionPerformed);

        jButton8.setBackground(new java.awt.Color(228, 77, 38));
        jButton8.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton8.setForeground(new java.awt.Color(255, 255, 255));
        jButton8.setText("Delete Account");
        jButton8.addActionListener(this::jButton8ActionPerformed);

        jLabel62.setFont(new java.awt.Font("URW Gothic", 1, 18)); // NOI18N
        jLabel62.setForeground(new java.awt.Color(255, 51, 51));
        jLabel62.setText("Clear History");

        jTextField13.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N

        jButton3.setBackground(new java.awt.Color(228, 77, 38));
        jButton3.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton3.setForeground(new java.awt.Color(255, 255, 255));
        jButton3.setText("Clear History");
        jButton3.setToolTipText("");
        jButton3.addActionListener(this::jButton3ActionPerformed);

        jLabel30.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        jLabel30.setText("Account Settings");

        jButton2.setBackground(new java.awt.Color(0, 153, 153));
        jButton2.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton2.setForeground(new java.awt.Color(255, 255, 255));
        jButton2.setText("Help");
        jButton2.addActionListener(this::jButton2ActionPerformed);

        jButton7.setBackground(new java.awt.Color(0, 153, 153));
        jButton7.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton7.setForeground(new java.awt.Color(255, 255, 255));
        jButton7.setText("About");
        jButton7.addActionListener(this::jButton7ActionPerformed);

        jLabel19.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        jLabel19.setForeground(new java.awt.Color(153, 153, 153));
        jLabel19.setText("Manage your account and history.");

        javax.swing.GroupLayout jPanel12Layout = new javax.swing.GroupLayout(jPanel12);
        jPanel12.setLayout(jPanel12Layout);
        jPanel12Layout.setHorizontalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGap(31, 31, 31)
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addGroup(jPanel12Layout.createSequentialGroup()
                                    .addComponent(jButton7, javax.swing.GroupLayout.PREFERRED_SIZE, 85, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(18, 18, 18)
                                    .addComponent(jButton2, javax.swing.GroupLayout.PREFERRED_SIZE, 86, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addComponent(jButton8)
                                .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 111, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jTextField13, javax.swing.GroupLayout.PREFERRED_SIZE, 370, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jTextField12, javax.swing.GroupLayout.PREFERRED_SIZE, 370, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(jLabel152)
                            .addComponent(jLabel62)))
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGap(27, 27, 27)
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jSeparator9, javax.swing.GroupLayout.DEFAULT_SIZE, 386, Short.MAX_VALUE)
                            .addGroup(jPanel12Layout.createSequentialGroup()
                                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel19)
                                    .addComponent(jLabel30))
                                .addGap(0, 0, Short.MAX_VALUE)))))
                .addGap(21, 21, 21))
        );
        jPanel12Layout.setVerticalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(jLabel30)
                .addGap(4, 4, 4)
                .addComponent(jLabel19)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator9, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel152)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTextField12, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton8, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 26, Short.MAX_VALUE)
                .addComponent(jLabel62)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTextField13, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(39, 39, 39)
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButton7)
                    .addComponent(jButton2))
                .addGap(14, 14, 14))
        );

        jPanel7.add(jPanel12, new org.netbeans.lib.awtextra.AbsoluteConstraints(590, 120, 440, 430));

        jPanel59.setBackground(new java.awt.Color(255, 255, 255));
        jPanel59.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel59.setForeground(new java.awt.Color(0, 51, 51));
        jPanel59.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel239.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/running_money_logo.png"))); // NOI18N
        jLabel239.setText("jLabel2");
        jPanel59.add(jLabel239, new org.netbeans.lib.awtextra.AbsoluteConstraints(200, 50, 60, -1));

        jLabel241.setBackground(new java.awt.Color(0, 153, 153));
        jLabel241.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel241.setForeground(new java.awt.Color(0, 204, 204));
        jLabel241.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel241MouseClicked(evt);
            }
        });
        jPanel59.add(jLabel241, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 180, -1, 30));

        jPanel61.setBackground(new java.awt.Color(255, 255, 255));
        jPanel61.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel244.setBackground(new java.awt.Color(0, 153, 153));
        jLabel244.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel244.setForeground(new java.awt.Color(0, 51, 51));
        jLabel244.setText("Home");
        jLabel244.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel244MouseClicked(evt);
            }
        });
        jPanel61.add(jLabel244, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 160, 40));

        jLabel79.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/home.png"))); // NOI18N
        jLabel79.setText("icon");
        jPanel61.add(jLabel79, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 10, 130, 40));

        jPanel59.add(jPanel61, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, 250, 40));

        jPanel62.setBackground(new java.awt.Color(255, 255, 255));
        jPanel62.setForeground(new java.awt.Color(0, 51, 51));
        jPanel62.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel246.setBackground(new java.awt.Color(0, 153, 153));
        jLabel246.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel246.setText("Personal Info");
        jLabel246.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel246MouseClicked(evt);
            }
        });
        jPanel62.add(jLabel246, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel331.setForeground(new java.awt.Color(255, 51, 0));
        jLabel331.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/personal.png"))); // NOI18N
        jLabel331.setText("icon");
        jPanel62.add(jLabel331, new org.netbeans.lib.awtextra.AbsoluteConstraints(-50, 10, 90, 50));

        jPanel59.add(jPanel62, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 180, 250, 40));

        jPanel63.setBackground(new java.awt.Color(255, 255, 255));
        jPanel63.setForeground(new java.awt.Color(0, 51, 51));
        jPanel63.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel248.setBackground(new java.awt.Color(0, 153, 153));
        jLabel248.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel248.setText("Security & Sign-in");
        jLabel248.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel248MouseClicked(evt);
            }
        });
        jPanel63.add(jLabel248, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel332.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/sec.png"))); // NOI18N
        jLabel332.setText("icon");
        jPanel63.add(jLabel332, new org.netbeans.lib.awtextra.AbsoluteConstraints(-80, -20, 120, 50));

        jPanel59.add(jPanel63, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 220, 250, 40));

        jPanel64.setBackground(new java.awt.Color(255, 255, 255));
        jPanel64.setForeground(new java.awt.Color(0, 51, 51));
        jPanel64.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel250.setBackground(new java.awt.Color(0, 153, 153));
        jLabel250.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel250.setText("Savings History");
        jLabel250.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel250MouseClicked(evt);
            }
        });
        jPanel64.add(jLabel250, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel333.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/savings.png"))); // NOI18N
        jLabel333.setText("icon");
        jPanel64.add(jLabel333, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -30, 110, 60));

        jPanel59.add(jPanel64, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, 250, 40));

        jPanel65.setBackground(new java.awt.Color(255, 255, 255));
        jPanel65.setForeground(new java.awt.Color(0, 51, 51));
        jPanel65.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel253.setBackground(new java.awt.Color(0, 153, 153));
        jLabel253.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel253.setText("Allowance & Expenses");
        jLabel253.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel253MouseClicked(evt);
            }
        });
        jPanel65.add(jLabel253, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, -1, 40));

        jLabel334.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/allowance.png"))); // NOI18N
        jLabel334.setText("icon");
        jPanel65.add(jLabel334, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -60, 110, 90));

        jPanel59.add(jPanel65, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 300, 250, 40));

        jPanel66.setForeground(new java.awt.Color(0, 51, 51));
        jPanel66.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel255.setBackground(new java.awt.Color(0, 153, 153));
        jLabel255.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        jLabel255.setForeground(new java.awt.Color(255, 51, 51));
        jLabel255.setText("Settings");
        jLabel255.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel255MouseClicked(evt);
            }
        });
        jPanel66.add(jLabel255, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 0, 170, 40));

        jLabel335.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/set.png"))); // NOI18N
        jLabel335.setText("icon");
        jPanel66.add(jLabel335, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, 0, 110, 60));

        jPanel59.add(jPanel66, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 340, 250, 40));

        jLabel92.setBackground(new java.awt.Color(0, 153, 153));
        jLabel92.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel92.setForeground(new java.awt.Color(204, 51, 0));
        jLabel92.setText("Money");
        jPanel59.add(jLabel92, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, 140, 50));

        jLabel93.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel93.setForeground(new java.awt.Color(204, 51, 0));
        jLabel93.setText("on the");
        jPanel59.add(jLabel93, new org.netbeans.lib.awtextra.AbsoluteConstraints(90, 60, -1, -1));

        jPanel7.add(jPanel59, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 300, 660));

        jLabel48.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel48.setText("jLabel48");
        jPanel7.add(jLabel48, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, -1));

        settings.add(jPanel7, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1280, 720));

        jLabel143.setText("jLabel143");
        settings.add(jLabel143, new org.netbeans.lib.awtextra.AbsoluteConstraints(-60, -10, 1340, 730));

        main_panel.add(settings, "card4");

        getContentPane().add(main_panel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void jLabel20MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel20MouseClicked
        // TODO add your handling code here:
        personal_info.setVisible(true);
        jDefault.setVisible(false);
    }//GEN-LAST:event_jLabel20MouseClicked

    private void jTextField12ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField12ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField12ActionPerformed

    private void jButton8ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton8ActionPerformed
        // TODO add your handling code here:
        String input = jTextField12.getText().trim();
        // Expect "delete <username>"
        if (!input.equalsIgnoreCase("delete " + username)) {
            JOptionPane.showMessageDialog(this,
                "Please type 'delete " + username + "' to confirm.",
                "Confirmation Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ConfirmPasswordFrame cpf = new ConfirmPasswordFrame(user_id, "DELETE_ACCOUNT", () -> {
            anonymizeAccount();
        });
        cpf.setVisible(true);
    }//GEN-LAST:event_jButton8ActionPerformed

    private void jLabel22MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel22MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel22MouseClicked

    private void jLabel24MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel24MouseClicked
        // TODO add your handling code here:
        personal_info.setVisible(true);
        jDefault.setVisible(false);
    }//GEN-LAST:event_jLabel24MouseClicked

    private void jLabel26MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel26MouseClicked
        // TODO add your handling code here:
        security.setVisible(true);
        jDefault.setVisible(false);
    }//GEN-LAST:event_jLabel26MouseClicked

    private void jLabel28MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel28MouseClicked
        // TODO add your handling code here:
        history.setVisible(true);
        jDefault.setVisible(false);
    }//GEN-LAST:event_jLabel28MouseClicked

    private void jLabel33MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel33MouseClicked
        // TODO add your handling code here:
        allowances.setVisible(true);
        jDefault.setVisible(false);
    }//GEN-LAST:event_jLabel33MouseClicked

    private void jLabel35MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel35MouseClicked
        // TODO add your handling code here:
        settings.setVisible(true);
        jDefault.setVisible(false);
    }//GEN-LAST:event_jLabel35MouseClicked

    private void jLabel37MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel37MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel37MouseClicked

    private void jLabel38MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel38MouseClicked
        // TODO add your handling code here:
        jDefault.setVisible(true);
        personal_info.setVisible(false);
    }//GEN-LAST:event_jLabel38MouseClicked

    private void jLabel189MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel189MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel189MouseClicked

    private void jLabel191MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel191MouseClicked
        // TODO add your handling code here:
        security.setVisible(true);
        personal_info.setVisible(false);
    }//GEN-LAST:event_jLabel191MouseClicked

    private void jLabel193MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel193MouseClicked
        // TODO add your handling code here:
        history.setVisible(true);
        personal_info.setVisible(false);
    }//GEN-LAST:event_jLabel193MouseClicked

    private void jLabel196MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel196MouseClicked
        // TODO add your handling code here:
        allowances.setVisible(true);
        personal_info.setVisible(false);
    }//GEN-LAST:event_jLabel196MouseClicked

    private void jLabel198MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel198MouseClicked
        // TODO add your handling code here:
        settings.setVisible(true);
        personal_info.setVisible(false);
    }//GEN-LAST:event_jLabel198MouseClicked

    private void jLabel81MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel81MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel81MouseClicked

    private void jLabel173MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel173MouseClicked
        // TODO add your handling code here:
        jDefault.setVisible(true);
        security.setVisible(false);
    }//GEN-LAST:event_jLabel173MouseClicked

    private void jLabel175MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel175MouseClicked
        // TODO add your handling code here:
        personal_info.setVisible(true);
        security.setVisible(false);
    }//GEN-LAST:event_jLabel175MouseClicked

    private void jLabel177MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel177MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel177MouseClicked

    private void jLabel179MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel179MouseClicked
        // TODO add your handling code here:
        history.setVisible(true);
        security.setVisible(false);
    }//GEN-LAST:event_jLabel179MouseClicked

    private void jLabel182MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel182MouseClicked
        // TODO add your handling code here:
        allowances.setVisible(true);
        security.setVisible(false);
    }//GEN-LAST:event_jLabel182MouseClicked

    private void jLabel184MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel184MouseClicked
        // TODO add your handling code here:
        settings.setVisible(true);
        security.setVisible(false);
    }//GEN-LAST:event_jLabel184MouseClicked

    private void jLabel201MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel201MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel201MouseClicked

    private void jLabel204MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel204MouseClicked
        // TODO add your handling code here:
        jDefault.setVisible(true);
        history.setVisible(false);
    }//GEN-LAST:event_jLabel204MouseClicked

    private void jLabel206MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel206MouseClicked
        // TODO add your handling code here:
        personal_info.setVisible(true);
        history.setVisible(false);
    }//GEN-LAST:event_jLabel206MouseClicked

    private void jLabel208MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel208MouseClicked
        // TODO add your handling code here:
        security.setVisible(true);
        history.setVisible(false);
    }//GEN-LAST:event_jLabel208MouseClicked

    private void jLabel210MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel210MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel210MouseClicked

    private void jLabel213MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel213MouseClicked
        // TODO add your handling code here:
        allowances.setVisible(true);
        history.setVisible(false);
    }//GEN-LAST:event_jLabel213MouseClicked

    private void jLabel215MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel215MouseClicked
        // TODO add your handling code here:
        settings.setVisible(true);
        history.setVisible(false);
    }//GEN-LAST:event_jLabel215MouseClicked

    private void jLabel221MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel221MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel221MouseClicked

    private void jLabel224MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel224MouseClicked
        // TODO add your handling code here:
        jDefault.setVisible(true);
        allowances.setVisible(false);
    }//GEN-LAST:event_jLabel224MouseClicked

    private void jLabel226MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel226MouseClicked
        // TODO add your handling code here:
        personal_info.setVisible(true);
        allowances.setVisible(false);
    }//GEN-LAST:event_jLabel226MouseClicked

    private void jLabel228MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel228MouseClicked
        // TODO add your handling code here:
        security.setVisible(true);
        allowances.setVisible(false);
    }//GEN-LAST:event_jLabel228MouseClicked

    private void jLabel230MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel230MouseClicked
        // TODO add your handling code here:
        history.setVisible(true);
        allowances.setVisible(false);
    }//GEN-LAST:event_jLabel230MouseClicked

    private void jLabel233MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel233MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel233MouseClicked

    private void jLabel235MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel235MouseClicked
        // TODO add your handling code here:
        settings.setVisible(true);
        allowances.setVisible(false);
    }//GEN-LAST:event_jLabel235MouseClicked

    private void jLabel241MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel241MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel241MouseClicked

    private void jLabel244MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel244MouseClicked
        // TODO add your handling code here:
        jDefault.setVisible(true);
        settings.setVisible(false);
    }//GEN-LAST:event_jLabel244MouseClicked

    private void jLabel246MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel246MouseClicked
        // TODO add your handling code here:
        personal_info.setVisible(true);
        settings.setVisible(false);
    }//GEN-LAST:event_jLabel246MouseClicked

    private void jLabel248MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel248MouseClicked
        // TODO add your handling code here:
        security.setVisible(true);
        settings.setVisible(false);
    }//GEN-LAST:event_jLabel248MouseClicked

    private void jLabel250MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel250MouseClicked
        // TODO add your handling code here:
        history.setVisible(true);
        settings.setVisible(false);
    }//GEN-LAST:event_jLabel250MouseClicked

    private void jLabel253MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel253MouseClicked
        // TODO add your handling code here:
        allowances.setVisible(true);
        settings.setVisible(false);
    }//GEN-LAST:event_jLabel253MouseClicked

    private void jLabel255MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel255MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel255MouseClicked

    private void jLabel204MouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel204MouseEntered
        // TODO add your handling code here:
    }//GEN-LAST:event_jLabel204MouseEntered

    private void jPanel5MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jPanel5MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jPanel5MouseClicked

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        // TODO add your handling code here:
        if (!user_defined_classes.ReportStatusChecker.hasSubmittedReportToday(user_id)) {
            if (create_report == null || !create_report.isVisible()) {
                create_report = new CreateReportFrame(user_id, LocalDate.now());
                create_report.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosed(java.awt.event.WindowEvent e) {
                        create_report = null;
                        refreshHistoryTable();
                        updateAllowancePanel();
                        updateCreateReportButtonState();
                    }
                });
                create_report.setVisible(true);
            } else {
                create_report.toFront();
                create_report.requestFocus();
            }
        } else {
            JOptionPane.showMessageDialog(this, "You can only submit one report per day!");
        }
    }//GEN-LAST:event_jButton1ActionPerformed

    private void jButton4ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton4ActionPerformed
        // TODO add your handling code here:
        uploadAndStoreImage();
    }//GEN-LAST:event_jButton4ActionPerformed

    private void personal_display_nameFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_personal_display_nameFocusGained
        // TODO add your handling code here:
        if (personal_display_name.getForeground().equals(placeHolderColor)) {
            personal_display_name.setText("");
            personal_display_name.setForeground(textColor);
        }
        // Move caret to the end of the text
        SwingUtilities.invokeLater(() -> 
            personal_display_name.setCaretPosition(personal_display_name.getText().length())
        );
    }//GEN-LAST:event_personal_display_nameFocusGained

    private void personal_display_nameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_personal_display_nameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_personal_display_nameActionPerformed

    private void personal_display_nameFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_personal_display_nameFocusLost
        // TODO add your handling code here:
        if (personal_display_name.getText().isEmpty()) {
            // Get the actual display name from database
            String actualDisplayName = UserProfileManager.getDisplayName(user_id);
            if (actualDisplayName != null && !actualDisplayName.isEmpty()) {
                personal_display_name.setText(actualDisplayName);
                personal_display_name.setForeground(textColor);
            } else {
                personal_display_name.setText("Enter display name");
                personal_display_name.setForeground(placeHolderColor);
            }
        } else {
            // User entered something, make sure it's black
            personal_display_name.setForeground(textColor);
        }
    }//GEN-LAST:event_personal_display_nameFocusLost

    private void personal_first_nameFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_personal_first_nameFocusGained
        // TODO add your handling code here:
        if (personal_first_name.getForeground().equals(placeHolderColor)) {
            personal_first_name.setText("");
            personal_first_name.setForeground(textColor);
        }
        // Move caret to the end of the text
        SwingUtilities.invokeLater(() -> 
            personal_first_name.setCaretPosition(personal_first_name.getText().length())
        );
    }//GEN-LAST:event_personal_first_nameFocusGained

    private void personal_first_nameFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_personal_first_nameFocusLost
        // TODO add your handling code here:
        if (personal_first_name.getText().isEmpty()) {
            String actualFirstName = UserProfileManager.getFirstName(user_id);
            if (actualFirstName != null && !actualFirstName.isEmpty()) {
                personal_first_name.setText(actualFirstName);
                personal_first_name.setForeground(textColor);
            } else {
                personal_first_name.setText("Enter first name");
                personal_first_name.setForeground(placeHolderColor);
            }
        } else {
            personal_first_name.setForeground(textColor);
        }
    }//GEN-LAST:event_personal_first_nameFocusLost

    private void jButton5ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton5ActionPerformed
        // Get values from form fields
        String display_name = personal_display_name.getText();
        String first_name = personal_first_name.getText();
        String last_name = personal_last_name.getText();
        String gender = (String) personal_gender.getSelectedItem();

        // Check if there's a placeholder text (don't save placeholder)
        String displayNamePlaceholder = "Enter display name";
        String firstNamePlaceholder = "Enter first name";
        String lastNamePlaceholder = "Enter last name";

        if (display_name.equals(displayNamePlaceholder)) {
            display_name = "";
        }
        if (first_name.equals(firstNamePlaceholder)) {
            first_name = "";
        }
        if (last_name.equals(lastNamePlaceholder)) {
            last_name = "";
        }

        // Update the database
        boolean updated = updateUserProfile(user_id, display_name, first_name, last_name, gender);

        if (updated) {
            JOptionPane.showMessageDialog(this, "Profile updated successfully!");

            // Refresh the display name label in your form
            String newDisplayName = display_name.isEmpty() ? username : display_name;
            home_display_name.setText(newDisplayName);

            // Refresh the text fields to show saved values (this will set proper colors)
            refreshPersonalInfoFields();

            // DO NOT clear the text fields here - refreshPersonalInfoFields() already sets them
            // personal_display_name.setText("");
            // personal_first_name.setText("");
            // personal_last_name.setText("");
        } else {
            JOptionPane.showMessageDialog(this, "Failed to update profile. Please try again.", 
                                          "Error", JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_jButton5ActionPerformed

    private void personal_genderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_personal_genderActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_personal_genderActionPerformed

    private void personal_last_nameFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_personal_last_nameFocusGained
        // TODO add your handling code here:
        if (personal_last_name.getForeground().equals(placeHolderColor)) {
            personal_last_name.setText("");
            personal_last_name.setForeground(textColor);
        }
        // Move caret to the end of the text
        SwingUtilities.invokeLater(() -> 
            personal_last_name.setCaretPosition(personal_last_name.getText().length())
        );
    }//GEN-LAST:event_personal_last_nameFocusGained

    private void personal_last_nameFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_personal_last_nameFocusLost
        // TODO add your handling code here:
        if (personal_last_name.getText().isEmpty()) {
            String actualLastName = UserProfileManager.getLastName(user_id);
            if (actualLastName != null && !actualLastName.isEmpty()) {
                personal_last_name.setText(actualLastName);
                personal_last_name.setForeground(textColor);
            } else {
                personal_last_name.setText("Enter last name");
                personal_last_name.setForeground(placeHolderColor);
            }
        } else {
            personal_last_name.setForeground(textColor);
        }
    }//GEN-LAST:event_personal_last_nameFocusLost

    private void personal_last_nameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_personal_last_nameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_personal_last_nameActionPerformed

    private void jButton10ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton10ActionPerformed
        // TODO add your handling code here:
        if (changeCodeFrame == null || !changeCodeFrame.isVisible()) {
            changeCodeFrame = new changeCode(user_id);
            // Listen for the window being closed so we can reset the reference
            changeCodeFrame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    changeCodeFrame = null;
                }
            });
            changeCodeFrame.setVisible(true);
        } else {
            // If it already exists, bring it to the front and focus it
            changeCodeFrame.toFront();
            changeCodeFrame.requestFocus();
        }
    }//GEN-LAST:event_jButton10ActionPerformed

    private void home_log_outActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_home_log_outActionPerformed
        // TODO add your handling code here:
        user_defined_classes.SessionManager.logoutUser(username);
        default_frame def = new default_frame();
        def.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_home_log_outActionPerformed

    private void jButton6ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton6ActionPerformed
        // TODO add your handling code here:
        if (changeUsernameFrame == null || !changeUsernameFrame.isVisible()) {
            changeUsernameFrame = new changeUsername(user_id);
            // Listen for the window being closed so we can reset the reference
            changeUsernameFrame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    changeUsernameFrame = null;
                }
            });
            changeUsernameFrame.setVisible(true);
        } else {
            // If it already exists, bring it to the front and focus it
            changeUsernameFrame.toFront();
            changeUsernameFrame.requestFocus();
        }
    }//GEN-LAST:event_jButton6ActionPerformed

    private void jTable1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTable1MouseClicked
        // TODO add your handling code here:
        jTable1MouseClickedEvent(evt);
    }//GEN-LAST:event_jTable1MouseClicked

    private void jScrollPane2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jScrollPane2MouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_jScrollPane2MouseClicked

    private void cmbDateRangeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbDateRangeActionPerformed
        // TODO add your handling code here:
        String selected = (String) cmbDateRange.getSelectedItem();

        if (selected == null) return;

        switch (selected) {
            case "Last 7 Days":
                days = 7;
                reportTableModel.loadLastNDays(7);
                currentEndDate = LocalDate.now();
                break;
            case "Last 30 Days":
                days = 30;
                reportTableModel.loadLastNDays(30);
                currentEndDate = LocalDate.now();
                break;
            case "Last 90 Days":
                days = 90;
                reportTableModel.loadLastNDays(90);
                currentEndDate = LocalDate.now();
                break;
            case "All Time":
                days = 365;
                reportTableModel.loadReportsUpToDate(LocalDate.now());
                currentEndDate = LocalDate.now();
                break;
        }

        // Clear date chooser when using combo box
        if (jDateChooserSearch != null) {
            jDateChooserSearch.setDate(null);
        }
    }//GEN-LAST:event_cmbDateRangeActionPerformed

    private void jButton11ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton11ActionPerformed
        // TODO add your handling code here:
        setNewGoal();
    }//GEN-LAST:event_jButton11ActionPerformed

    private void btnGoalHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGoalHistoryActionPerformed
        // TODO add your handling code here:
        viewGoalHistory();
    }//GEN-LAST:event_btnGoalHistoryActionPerformed

    private void cmbFilterTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbFilterTypeActionPerformed
        // TODO add your handling code here:
        updateAllowancePanel();
    }//GEN-LAST:event_cmbFilterTypeActionPerformed

    private void btnCancelGoalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelGoalActionPerformed
        // TODO add your handling code here:
        cancelCurrentGoal();
    }//GEN-LAST:event_btnCancelGoalActionPerformed

    private void jButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton3ActionPerformed
        // TODO add your handling code here:
        String input = jTextField13.getText().trim();
        if (!input.equalsIgnoreCase("clear " + username)) {
            JOptionPane.showMessageDialog(this,
                "Please type  'clear " + username + "'  to confirm.",
                "Confirmation Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ConfirmPasswordFrame cpf = new ConfirmPasswordFrame(user_id, "CLEAR_HISTORY", () -> {
            softDeleteHistory();
        });
        cpf.setVisible(true);
    }//GEN-LAST:event_jButton3ActionPerformed

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        // TODO add your handling code here:
        if (help == null || !help.isVisible()) {
            help = new HelpFrame();
            help.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    help = null;
                }
            });
            help.setVisible(true);
        } else {
            help.toFront();
            help.requestFocus();
        }
    }//GEN-LAST:event_jButton2ActionPerformed

    private void jButton7ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton7ActionPerformed
        // TODO add your handling code here:
        if (about == null || !about.isVisible()) {
            about = new user_about();  // assuming user_about is a JFrame
            about.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    about = null;
                }
            });
            System.out.println(getClass().getResource("/resources/main_white.jpg"));
            about.setVisible(true);
        } else {
            about.toFront();
            about.requestFocus();
        }
    }//GEN-LAST:event_jButton7ActionPerformed

    private void jButton12ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton12ActionPerformed
        // TODO add your handling code here:
        if (changePasswordFrame == null || !changePasswordFrame.isVisible()) {
            changePasswordFrame = new password_reset();
            // Listen for the window being closed so we can reset the reference
            changePasswordFrame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    changePasswordFrame = null;
                }
            });
            changePasswordFrame.setVisible(true);
        } else {
            // If it already exists, bring it to the front and focus it
            changePasswordFrame.toFront();
            changePasswordFrame.requestFocus();
        }
    }//GEN-LAST:event_jButton12ActionPerformed

    private void jButton9ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton9ActionPerformed
        // TODO add your handling code here:
        String sql = "UPDATE users SET profile_image = NULL, profile_image_type = NULL WHERE user_id = ?";

        try (java.sql.Connection conn = DatabaseConfig.getConnection();
             java.sql.PreparedStatement pst = conn.prepareStatement(sql)) {

            // replace currentUserId with your actual logged-in user id variable
            pst.setInt(1, user_id);

            int rowsUpdated = pst.executeUpdate();

            if (rowsUpdated > 0) {

                // Reload default image
                loadProfilePicture(user_id);

                JOptionPane.showMessageDialog(this,
                        "Profile image deleted successfully.");
            }

        } catch (java.sql.SQLException e) {

            JOptionPane.showMessageDialog(this,
                    "Error deleting profile image: " + e.getMessage());

            e.printStackTrace();
        }
    }//GEN-LAST:event_jButton9ActionPerformed

    private void btnSearchDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchDateActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnSearchDateActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new user_frame(username, user_id).setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel Total_Savings1;
    private javax.swing.JPanel allowances;
    private javax.swing.JButton btnCancelGoal;
    private javax.swing.JButton btnGoalHistory;
    private javax.swing.JButton btnSearchDate;
    private javax.swing.JComboBox<String> cmbDateRange;
    private javax.swing.JComboBox<String> cmbFilterType;
    private javax.swing.JLabel goal_name_describe1;
    private javax.swing.JPanel history;
    private javax.swing.JLabel home_display_name;
    private javax.swing.JButton home_log_out;
    private javax.swing.JLabel image_label;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton10;
    private javax.swing.JButton jButton11;
    private javax.swing.JButton jButton12;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JButton jButton5;
    private javax.swing.JButton jButton6;
    private javax.swing.JButton jButton7;
    private javax.swing.JButton jButton8;
    private javax.swing.JButton jButton9;
    private com.toedter.calendar.JDateChooser jDateChooserSearch;
    private javax.swing.JPanel jDefault;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel102;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel124;
    private javax.swing.JLabel jLabel126;
    private javax.swing.JLabel jLabel127;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel143;
    private javax.swing.JLabel jLabel144;
    private javax.swing.JLabel jLabel145;
    private javax.swing.JLabel jLabel146;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel152;
    private javax.swing.JLabel jLabel157;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel170;
    private javax.swing.JLabel jLabel173;
    private javax.swing.JLabel jLabel175;
    private javax.swing.JLabel jLabel177;
    private javax.swing.JLabel jLabel179;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel182;
    private javax.swing.JLabel jLabel184;
    private javax.swing.JLabel jLabel188;
    private javax.swing.JLabel jLabel189;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel190;
    private javax.swing.JLabel jLabel191;
    private javax.swing.JLabel jLabel192;
    private javax.swing.JLabel jLabel193;
    private javax.swing.JLabel jLabel194;
    private javax.swing.JLabel jLabel196;
    private javax.swing.JLabel jLabel197;
    private javax.swing.JLabel jLabel198;
    private javax.swing.JLabel jLabel199;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel201;
    private javax.swing.JLabel jLabel204;
    private javax.swing.JLabel jLabel206;
    private javax.swing.JLabel jLabel208;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel210;
    private javax.swing.JLabel jLabel213;
    private javax.swing.JLabel jLabel215;
    private javax.swing.JLabel jLabel219;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel221;
    private javax.swing.JLabel jLabel224;
    private javax.swing.JLabel jLabel226;
    private javax.swing.JLabel jLabel228;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel230;
    private javax.swing.JLabel jLabel233;
    private javax.swing.JLabel jLabel235;
    private javax.swing.JLabel jLabel239;
    private javax.swing.JLabel jLabel24;
    private javax.swing.JLabel jLabel241;
    private javax.swing.JLabel jLabel244;
    private javax.swing.JLabel jLabel246;
    private javax.swing.JLabel jLabel248;
    private javax.swing.JLabel jLabel25;
    private javax.swing.JLabel jLabel250;
    private javax.swing.JLabel jLabel253;
    private javax.swing.JLabel jLabel255;
    private javax.swing.JLabel jLabel26;
    private javax.swing.JLabel jLabel27;
    private javax.swing.JLabel jLabel277;
    private javax.swing.JLabel jLabel278;
    private javax.swing.JLabel jLabel28;
    private javax.swing.JLabel jLabel280;
    private javax.swing.JLabel jLabel286;
    private javax.swing.JLabel jLabel287;
    private javax.swing.JLabel jLabel288;
    private javax.swing.JLabel jLabel289;
    private javax.swing.JLabel jLabel29;
    private javax.swing.JLabel jLabel290;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel30;
    private javax.swing.JLabel jLabel301;
    private javax.swing.JLabel jLabel302;
    private javax.swing.JLabel jLabel303;
    private javax.swing.JLabel jLabel304;
    private javax.swing.JLabel jLabel305;
    private javax.swing.JLabel jLabel31;
    private javax.swing.JLabel jLabel311;
    private javax.swing.JLabel jLabel312;
    private javax.swing.JLabel jLabel313;
    private javax.swing.JLabel jLabel314;
    private javax.swing.JLabel jLabel315;
    private javax.swing.JLabel jLabel32;
    private javax.swing.JLabel jLabel321;
    private javax.swing.JLabel jLabel322;
    private javax.swing.JLabel jLabel323;
    private javax.swing.JLabel jLabel324;
    private javax.swing.JLabel jLabel325;
    private javax.swing.JLabel jLabel33;
    private javax.swing.JLabel jLabel331;
    private javax.swing.JLabel jLabel332;
    private javax.swing.JLabel jLabel333;
    private javax.swing.JLabel jLabel334;
    private javax.swing.JLabel jLabel335;
    private javax.swing.JLabel jLabel34;
    private javax.swing.JLabel jLabel35;
    private javax.swing.JLabel jLabel37;
    private javax.swing.JLabel jLabel38;
    private javax.swing.JLabel jLabel39;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel40;
    private javax.swing.JLabel jLabel41;
    private javax.swing.JLabel jLabel42;
    private javax.swing.JLabel jLabel43;
    private javax.swing.JLabel jLabel44;
    private javax.swing.JLabel jLabel45;
    private javax.swing.JLabel jLabel46;
    private javax.swing.JLabel jLabel47;
    private javax.swing.JLabel jLabel48;
    private javax.swing.JLabel jLabel49;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel50;
    private javax.swing.JLabel jLabel57;
    private javax.swing.JLabel jLabel58;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel60;
    private javax.swing.JLabel jLabel62;
    private javax.swing.JLabel jLabel64;
    private javax.swing.JLabel jLabel65;
    private javax.swing.JLabel jLabel67;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel71;
    private javax.swing.JLabel jLabel75;
    private javax.swing.JLabel jLabel77;
    private javax.swing.JLabel jLabel78;
    private javax.swing.JLabel jLabel79;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel81;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JLabel jLabel90;
    private javax.swing.JLabel jLabel91;
    private javax.swing.JLabel jLabel92;
    private javax.swing.JLabel jLabel93;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel10;
    private javax.swing.JPanel jPanel11;
    private javax.swing.JPanel jPanel12;
    private javax.swing.JPanel jPanel13;
    private javax.swing.JPanel jPanel14;
    private javax.swing.JPanel jPanel15;
    private javax.swing.JPanel jPanel16;
    private javax.swing.JPanel jPanel17;
    private javax.swing.JPanel jPanel18;
    private javax.swing.JPanel jPanel19;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel20;
    private javax.swing.JPanel jPanel21;
    private javax.swing.JPanel jPanel22;
    private javax.swing.JPanel jPanel24;
    private javax.swing.JPanel jPanel25;
    private javax.swing.JPanel jPanel26;
    private javax.swing.JPanel jPanel27;
    private javax.swing.JPanel jPanel28;
    private javax.swing.JPanel jPanel29;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel31;
    private javax.swing.JPanel jPanel32;
    private javax.swing.JPanel jPanel33;
    private javax.swing.JPanel jPanel34;
    private javax.swing.JPanel jPanel35;
    private javax.swing.JPanel jPanel36;
    private javax.swing.JPanel jPanel37;
    private javax.swing.JPanel jPanel38;
    private javax.swing.JPanel jPanel39;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel40;
    private javax.swing.JPanel jPanel41;
    private javax.swing.JPanel jPanel42;
    private javax.swing.JPanel jPanel43;
    private javax.swing.JPanel jPanel45;
    private javax.swing.JPanel jPanel46;
    private javax.swing.JPanel jPanel47;
    private javax.swing.JPanel jPanel48;
    private javax.swing.JPanel jPanel49;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel50;
    private javax.swing.JPanel jPanel51;
    private javax.swing.JPanel jPanel53;
    private javax.swing.JPanel jPanel54;
    private javax.swing.JPanel jPanel55;
    private javax.swing.JPanel jPanel56;
    private javax.swing.JPanel jPanel57;
    private javax.swing.JPanel jPanel58;
    private javax.swing.JPanel jPanel59;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel61;
    private javax.swing.JPanel jPanel62;
    private javax.swing.JPanel jPanel63;
    private javax.swing.JPanel jPanel64;
    private javax.swing.JPanel jPanel65;
    private javax.swing.JPanel jPanel66;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator10;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSeparator jSeparator3;
    private javax.swing.JSeparator jSeparator4;
    private javax.swing.JSeparator jSeparator5;
    private javax.swing.JSeparator jSeparator6;
    private javax.swing.JSeparator jSeparator7;
    private javax.swing.JSeparator jSeparator8;
    private javax.swing.JSeparator jSeparator9;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTextField12;
    private javax.swing.JTextField jTextField13;
    private javax.swing.JPanel main_panel;
    private javax.swing.JTextField personal_display_name;
    private javax.swing.JTextField personal_first_name;
    private javax.swing.JComboBox<String> personal_gender;
    private javax.swing.JLabel personal_image;
    private javax.swing.JPanel personal_info;
    private javax.swing.JTextField personal_last_name;
    private javax.swing.JPanel security;
    private javax.swing.JPanel settings;
    private javax.swing.JLabel total_allowance;
    private javax.swing.JLabel total_expenses;
    private javax.swing.JLabel total_savings;
    // End of variables declaration//GEN-END:variables
}
