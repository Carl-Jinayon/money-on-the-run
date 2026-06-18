package Default;

import com.toedter.calendar.JDateChooser;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import user_defined_classes.GoalManager;

public class SetGoalFrame extends JFrame {

    // ── Palette (same as other frames) ───────────────────────────────────────
    private static final Color C_BG       = new Color(0xF8F9FC);
    private static final Color C_CARD     = Color.WHITE;
    private static final Color C_RED      = new Color(0xDC2626);
    private static final Color C_RED_DARK = new Color(0xB91C1C);
    private static final Color C_RED_LITE = new Color(0xFEE2E2);
    private static final Color C_TEXT     = new Color(0x1E293B);
    private static final Color C_SUB      = new Color(0x64748B);
    private static final Color C_LINE     = new Color(0xE2E8F0);

    private final int userId;
    private JTextField txtGoalName;
    private JTextField txtTargetAmount;
    private JDateChooser dateStart;
    private JDateChooser dateEnd;
    private JButton btnSave;
    private JButton btnCancel;
    private JLabel lblError;

    public SetGoalFrame(int userId) {
        this.userId = userId;
        initComponents();
    }

    private void initComponents() {
        setTitle("Set New Savings Goal");
        setSize(520, 480);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        getContentPane().setBackground(C_BG);
        setLayout(new BorderLayout());

        // ── Main card ──────────────────────────────────────────────────────────
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(C_CARD);
        card.setBorder(new CompoundBorder(
            createShadowBorder(),
            new EmptyBorder(24, 28, 28, 28)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 8, 10, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title
        JLabel lblTitle = new JLabel("Set Your Savings Goal");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(C_RED);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        card.add(lblTitle, gbc);

        int row = 1;

        // Goal Name
        addField(card, gbc, "Goal Name:", txtGoalName = createTextField(), row++);
        addField(card, gbc, "Target Amount (₱):", txtTargetAmount = createTextField(), row++);

        // Start Date
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        card.add(new JLabel("Start Date:"), gbc);
        dateStart = createDateChooser();
        dateStart.setDate(Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()));
        gbc.gridx = 1;
        card.add(dateStart, gbc);
        row++;

        // End Date
        gbc.gridx = 0;
        gbc.gridy = row;
        card.add(new JLabel("End Date:"), gbc);
        dateEnd = createDateChooser();
        gbc.gridx = 1;
        card.add(dateEnd, gbc);
        row++;

        // Error label (fixed height to avoid layout shift)
        lblError = new JLabel(" ");
        lblError.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblError.setForeground(new Color(0xDC2626));
        lblError.setPreferredSize(new Dimension(300, 22));
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        card.add(lblError, gbc);
        row++;

        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 8));
        buttonPanel.setBackground(C_CARD);
        btnSave = createButton("Set Goal", C_RED);
        btnCancel = createButton("Cancel", C_SUB);
        btnSave.addActionListener(e -> saveGoal());
        btnCancel.addActionListener(e -> dispose());
        buttonPanel.add(btnSave);
        buttonPanel.add(btnCancel);

        gbc.gridy = row;
        card.add(buttonPanel, gbc);

        // Wrap card with a margin
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(C_BG);
        wrapper.add(card);
        add(wrapper, BorderLayout.CENTER);
    }

    // ── Helper to add a labelled field ────────────────────────────────────────
    private void addField(JPanel panel, GridBagConstraints gbc, String label, JTextField field, int row) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(C_TEXT);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    // ── Create a styled text field ────────────────────────────────────────────
    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(C_TEXT);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(C_LINE, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));
        field.setPreferredSize(new Dimension(240, 34));
        return field;
    }

    // ── Create a styled date chooser (matches your styleDateChooser) ──────────
    private JDateChooser createDateChooser() {
        JDateChooser chooser = new JDateChooser();
        chooser.setPreferredSize(new Dimension(240, 34));

        // Style the text field inside
        JTextField dateField = (JTextField) chooser.getDateEditor().getUiComponent();
        dateField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        dateField.setForeground(C_TEXT);
        dateField.setBackground(Color.WHITE);
        dateField.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(C_LINE, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));

        // Style the calendar button
        JButton calButton = chooser.getCalendarButton();
        if (calButton != null) {
            calButton.setBackground(C_RED);
            calButton.setForeground(Color.WHITE);
            calButton.setFont(new Font("Segoe UI", Font.BOLD, 10));
            calButton.setText("📅");
            calButton.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            calButton.setFocusPainted(false);
            calButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        // Optional: style the popup calendar (UIManager)
        UIManager.put("JCalendar.background", new Color(0xFFF5F5));
        UIManager.put("JCalendar.monthNamesBackground", C_RED);
        UIManager.put("JCalendar.monthNamesForeground", Color.WHITE);
        UIManager.put("JCalendar.weekdayNamesBackground", C_RED);
        UIManager.put("JCalendar.weekdayNamesForeground", Color.WHITE);

        return chooser;
    }

    // ── Create a rounded, modern button ───────────────────────────────────────
    private JButton createButton(String text, Color bgColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? bgColor : new Color(0xCCCCCC));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 24, 8, 24));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(110, 36));
        return btn;
    }

    // ── Subtle shadow border ──────────────────────────────────────────────────
    private Border createShadowBorder() {
        return BorderFactory.createCompoundBorder(
            new LineBorder(new Color(0, 0, 0, 20), 1, true),
            new EmptyBorder(0, 0, 0, 0)
        );
    }

    // ── Validation and saving ─────────────────────────────────────────────────
    private void saveGoal() {
        String goalName = txtGoalName.getText().trim();
        String targetAmountText = txtTargetAmount.getText().trim();

        // Reset error
        lblError.setText(" ");

        // Validations
        if (goalName.isEmpty()) {
            lblError.setText("Please enter a goal name.");
            return;
        }
        if (targetAmountText.isEmpty()) {
            lblError.setText("Please enter a target amount.");
            return;
        }

        double targetAmount;
        try {
            targetAmount = Double.parseDouble(targetAmountText);
            if (targetAmount <= 0) {
                lblError.setText("Target amount must be greater than 0.");
                return;
            }
        } catch (NumberFormatException e) {
            lblError.setText("Please enter a valid number for target amount.");
            return;
        }

        Date startDateObj = dateStart.getDate();
        Date endDateObj = dateEnd.getDate();

        if (startDateObj == null) {
            lblError.setText("Please select a start date.");
            return;
        }
        if (endDateObj == null) {
            lblError.setText("Please select an end date.");
            return;
        }

        LocalDate startDate = startDateObj.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate endDate = endDateObj.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate today = LocalDate.now();

        if (startDate.isBefore(today)) {
            lblError.setText("Start date cannot be in the past.");
            return;
        }
        if (endDate.isBefore(startDate)) {
            lblError.setText("End date must be after start date.");
            return;
        }

        if (GoalManager.hasActiveGoal(userId)) {
            lblError.setText("You already have an active goal. Cancel it first.");
            return;
        }

        boolean success = GoalManager.createGoal(userId, goalName, targetAmount, startDate, endDate);
        if (success) {
            JOptionPane.showMessageDialog(this, "Goal set successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } else {
            lblError.setText("Failed to set goal. Please try again.");
        }
    }
}