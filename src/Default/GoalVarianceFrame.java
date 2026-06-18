package Default;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import user_defined_classes.GoalManager;

public class GoalVarianceFrame extends JFrame {
    private GoalManager.GoalData goal;
    private double actualSavings;
    
    public GoalVarianceFrame(GoalManager.GoalData goal, double actualSavings) {
        this.goal = goal;
        this.actualSavings = actualSavings;
        initComponents();
    }
    
    private void initComponents() {
        setTitle("Goal Variance Report - " + goal.goalName);
        setSize(500, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        getContentPane().setBackground(new Color(240, 248, 255));
        
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.CENTER;
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        
        // Title
        JLabel lblTitle = new JLabel("GOAL COMPLETION REPORT");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(new Color(204, 51, 0));
        gbc.gridx = 0;
        gbc.gridy = 0;
        mainPanel.add(lblTitle, gbc);
        
        // Goal Name
        addInfoRow(mainPanel, gbc, "Goal Name:", goal.goalName, 1);
        
        // Date Range
        addInfoRow(mainPanel, gbc, "Date Range:", goal.startDate.format(formatter) + " to " + goal.endDate.format(formatter), 2);
        
        // Separator
        JSeparator separator = new JSeparator();
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(separator, gbc);
        
        // Target vs Actual
        addInfoRow(mainPanel, gbc, "Target Savings:", String.format("₱ %.2f", goal.targetAmount), 4);
        addInfoRow(mainPanel, gbc, "Actual Savings:", String.format("₱ %.2f", actualSavings), 5);
        
        // Difference
        double difference = actualSavings - goal.targetAmount;
        String differenceText = String.format("₱ %.2f", Math.abs(difference));
        String differenceLabel = difference >= 0 ? "Excess Savings:" : "Shortfall:";
        Color differenceColor = difference >= 0 ? new Color(0, 150, 0) : Color.RED;
        
        JLabel lblDiffLabel = new JLabel(differenceLabel);
        lblDiffLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel lblDiffValue = new JLabel(differenceText);
        lblDiffValue.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblDiffValue.setForeground(differenceColor);
        
        gbc.gridy = 6;
        gbc.gridx = 0;
        mainPanel.add(lblDiffLabel, gbc);
        gbc.gridx = 1;
        mainPanel.add(lblDiffValue, gbc);
        
        // Percentage Achieved
        double percentage = (actualSavings / goal.targetAmount) * 100;
        String percentageText = String.format("%.1f%%", percentage);
        JLabel lblPercentageLabel = new JLabel("Percentage Achieved:");
        lblPercentageLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel lblPercentageValue = new JLabel(percentageText);
        lblPercentageValue.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblPercentageValue.setForeground(percentage >= 100 ? new Color(0, 150, 0) : Color.RED);
        
        gbc.gridy = 7;
        gbc.gridx = 0;
        mainPanel.add(lblPercentageLabel, gbc);
        gbc.gridx = 1;
        mainPanel.add(lblPercentageValue, gbc);
        
        // Status
        String statusText;
        Color statusColor;
        if (percentage >= 100) {
            statusText = "✓ GOAL ACHIEVED!";
            statusColor = new Color(0, 150, 0);
        } else {
            statusText = "✗ GOAL NOT ACHIEVED";
            statusColor = Color.RED;
        }
        
        JLabel lblStatus = new JLabel(statusText);
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblStatus.setForeground(statusColor);
        gbc.gridy = 8;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        mainPanel.add(lblStatus, gbc);
        
        // Close button
        JButton btnClose = new JButton("Close");
        styleButton(btnClose, new Color(228, 77, 38));
        btnClose.addActionListener(e -> dispose());
        
        gbc.gridy = 9;
        gbc.gridwidth = 2;
        mainPanel.add(btnClose, gbc);
        
        add(mainPanel);
    }
    
    private void addInfoRow(JPanel panel, GridBagConstraints gbc, String label, String value, int row) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        JLabel lblLabel = new JLabel(label);
        lblLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        panel.add(lblLabel, gbc);
        
        gbc.gridx = 1;
        JLabel lblValue = new JLabel(value);
        lblValue.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        panel.add(lblValue, gbc);
    }
    
    private void styleButton(JButton button, Color bgColor) {
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
    }
}