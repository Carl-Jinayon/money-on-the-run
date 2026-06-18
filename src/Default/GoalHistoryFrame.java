package Default;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import user_defined_classes.GoalManager;

public class GoalHistoryFrame extends JFrame {
    private int userId;
    private JTable table;
    private DefaultTableModel tableModel;

    public GoalHistoryFrame(int userId) {
        this.userId = userId;
        initComponents();
        loadHistory();
    }

    private void initComponents() {
        setTitle("Goal History");
        setSize(950, 550);                    // a bit wider
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        getContentPane().setBackground(new Color(240, 248, 255));
        setLayout(new BorderLayout());

        // Title
        JLabel lblTitle = new JLabel("Past Goals", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(new Color(204, 51, 0));
        lblTitle.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(lblTitle, BorderLayout.NORTH);

        // Table model – columns
        String[] columns = {"Goal Name", "Target Amount", "Start Date", "End Date",
                            "Actual Saved", "Variance", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(32);
        table.setShowGrid(true);
        table.setGridColor(new Color(0xE0E0E0));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);   // prevent column squeezing

        // ─── Custom header renderer ─────────────────────────────────────
        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                lbl.setBackground(new Color(204, 51, 0));
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(160, 40, 0)),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
                ));
                return lbl;
            }
        });
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);      // fix column widths
        header.setBackground(new Color(204, 51, 0));
        header.setForeground(Color.WHITE);

        // ─── Custom cell renderer ───────────────────────────────────────
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF9F9F9));
                    c.setForeground(new Color(30, 30, 30));
                } else {
                    c.setBackground(new Color(228, 77, 38));
                    c.setForeground(Color.WHITE);
                }

                // Alignment and formatting per column
                if (column == 1 || column == 4 || column == 5) { // Target, Actual, Variance
                    setHorizontalAlignment(SwingConstants.RIGHT);
                    double num = 0.0;
                    if (value != null) {
                        try {
                            num = Double.parseDouble(value.toString());
                        } catch (NumberFormatException e) {
                            // leave as is
                        }
                    }
                    if (column == 5) { // Variance – add sign and colour
                        setText(String.format("%+,.2f", num));
                        if (num > 0) setForeground(new Color(0x059669)); // green
                        else if (num < 0) setForeground(new Color(0xDC2626)); // red
                        else setForeground(new Color(30, 30, 30));
                    } else {
                        setText(String.format("₱ %,.2f", num));
                    }
                } else {
                    setHorizontalAlignment(SwingConstants.LEFT);
                    if (column == 6) setHorizontalAlignment(SwingConstants.CENTER); // Status center
                }

                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return c;
            }
        });

        // ─── Set explicit column widths (enough for all content) ──────────
        table.getColumnModel().getColumn(0).setPreferredWidth(200);
        table.getColumnModel().getColumn(0).setMinWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(1).setMinWidth(110);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(2).setMinWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setMinWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setMinWidth(110);
        table.getColumnModel().getColumn(5).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setMinWidth(110);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
        table.getColumnModel().getColumn(6).setMinWidth(80);

        // Apply column widths
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setWidth(table.getColumnModel().getColumn(i).getPreferredWidth());
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBorder(null);
        add(scrollPane, BorderLayout.CENTER);

        // Close button
        JButton btnClose = new JButton("Close");
        btnClose.setBackground(new Color(228, 77, 38));
        btnClose.setForeground(Color.WHITE);
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnClose.setFocusPainted(false);
        btnClose.addActionListener(e -> dispose());

        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(new Color(240, 248, 255));
        buttonPanel.add(btnClose);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void loadHistory() {
        List<GoalManager.GoalData> goals = GoalManager.getCompletedGoals(userId);

        // Sort: newest goals first (by end date descending)
        goals.sort((a, b) -> b.endDate.compareTo(a.endDate));

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (GoalManager.GoalData goal : goals) {
            double actualSaved = GoalManager.getTotalSavingsBetweenDates(userId, goal.startDate, goal.endDate);
            double variance = actualSaved - goal.targetAmount;
            String status = goal.isCompleted() ? "Completed" : "Cancelled";
            Object[] row = {
                goal.goalName,
                goal.targetAmount,
                goal.startDate.format(formatter),
                goal.endDate.format(formatter),
                actualSaved,
                variance,
                status
            };
            tableModel.addRow(row);
        }
    }
}