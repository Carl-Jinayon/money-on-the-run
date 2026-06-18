package Default;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;
import user_defined_classes.DatabaseConfig;

/**
 * Password-confirmation popup used by Delete Account and Clear History.
 * Calls the provided Runnable only when the correct password is entered.
 */
public class ConfirmPasswordFrame extends JFrame {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color RED_PRIMARY = new Color(0xCC0000);
    private static final Color RED_DARK    = new Color(0x990000);
    private static final Color WHITE       = Color.WHITE;
    private static final Color GRAY_LINE   = new Color(0xE0E0E0);
    private static final Color TEXT_DARK   = new Color(0x1A1A1A);
    private static final Color RED_ERROR   = new Color(0xFF4444);

    private final int      userId;
    private final String   action;     // "DELETE_ACCOUNT" or "CLEAR_HISTORY"
    private final Runnable onConfirmed;

    private JPasswordField pwdField;
    private JLabel         lblError;
    private JButton        btnConfirm;
    private JButton        btnCancel;

    public ConfirmPasswordFrame(int userId, String action, Runnable onConfirmed) {
        this.userId      = userId;
        this.action      = action;
        this.onConfirmed = onConfirmed;
        initComponents();
    }

    private void initComponents() {
        // ── Window ────────────────────────────────────────────────────────────
        setTitle("Confirm Password");
        setSize(420, 320);
        setMinimumSize(new Dimension(380, 280));
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        getRootPane().setBorder(BorderFactory.createLineBorder(RED_PRIMARY, 2));

        // ── Header ────────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(RED_PRIMARY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(16, 20, 16, 20));

        String titleText = action.equals("DELETE_ACCOUNT")
            ? "DELETE ACCOUNT"
            : "CLEAR HISTORY";
        String subText = action.equals("DELETE_ACCOUNT")
            ? "This action is irreversible."
            : "All your report history will be removed.";

        JLabel lblTitle = new JLabel(titleText);
        lblTitle.setFont(new Font("Trebuchet MS", Font.BOLD, 18));
        lblTitle.setForeground(WHITE);

        JLabel lblSub = new JLabel(subText);
        lblSub.setFont(new Font("Trebuchet MS", Font.PLAIN, 11));
        lblSub.setForeground(new Color(255, 200, 200));

        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 2));
        headerText.setOpaque(false);
        headerText.add(lblTitle);
        headerText.add(lblSub);

        // Warning icon (⚠ as text)
        JLabel warningIcon = new JLabel("⚠");
        warningIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        warningIcon.setForeground(new Color(255, 220, 0));
        warningIcon.setBorder(new EmptyBorder(0, 0, 0, 10));

        header.add(warningIcon, BorderLayout.WEST);
        header.add(headerText, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        // ── Body ──────────────────────────────────────────────────────────────
        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(WHITE);
        body.setBorder(new EmptyBorder(20, 24, 12, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 4, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        JLabel lblInstruction = new JLabel("Enter your password to continue:");
        lblInstruction.setFont(new Font("Trebuchet MS", Font.PLAIN, 13));
        lblInstruction.setForeground(TEXT_DARK);
        gbc.gridy = 0;
        body.add(lblInstruction, gbc);

        pwdField = new JPasswordField();
        pwdField.setFont(new Font("Trebuchet MS", Font.PLAIN, 13));
        pwdField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));
        pwdField.setPreferredSize(new Dimension(0, 36));
        // Allow Enter key to confirm
        pwdField.addActionListener(e -> attemptConfirm());
        gbc.gridy = 1;
        gbc.insets = new Insets(8, 0, 4, 0);
        body.add(pwdField, gbc);

        lblError = new JLabel(" ");
        lblError.setFont(new Font("Trebuchet MS", Font.ITALIC, 11));
        lblError.setForeground(RED_ERROR);
        gbc.gridy = 2;
        gbc.insets = new Insets(2, 0, 0, 0);
        body.add(lblError, gbc);

        add(body, BorderLayout.CENTER);

        // ── Footer ────────────────────────────────────────────────────────────
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        footer.setBackground(WHITE);
        footer.setBorder(new MatteBorder(1, 0, 0, 0, GRAY_LINE));

        btnCancel  = styledButton("Cancel",  false);
        btnConfirm = styledButton("Confirm", true);

        // Make confirm button text more contextual
        if (action.equals("DELETE_ACCOUNT")) {
            btnConfirm.setText("Delete Account");
            btnConfirm.setBackground(RED_DARK);
        }

        btnCancel.addActionListener(e -> dispose());
        btnConfirm.addActionListener(e -> attemptConfirm());

        footer.add(btnCancel);
        footer.add(btnConfirm);
        add(footer, BorderLayout.SOUTH);

        // Focus password field on open
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) {
                pwdField.requestFocusInWindow();
            }
        });
    }

    private void attemptConfirm() {
        String entered = new String(pwdField.getPassword()).trim();
        if (entered.isEmpty()) {
            showError("Password cannot be empty.");
            return;
        }

        btnConfirm.setEnabled(false);
        btnConfirm.setText("Verifying...");

        // Run DB check off the EDT
        new Thread(() -> {
            boolean correct = verifyPassword(entered);
            SwingUtilities.invokeLater(() -> {
                if (correct) {
                    dispose();
                    onConfirmed.run();
                } else {
                    showError("Incorrect password. Please try again.");
                    pwdField.setText("");
                    pwdField.requestFocusInWindow();
                    btnConfirm.setEnabled(true);
                    btnConfirm.setText(action.equals("DELETE_ACCOUNT")
                        ? "Delete Account" : "Confirm");
                }
            });
        }).start();
    }

    private boolean verifyPassword(String plainPassword) {
        String sql = "SELECT password_hash FROM users WHERE user_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    // If the user already has a null password_hash, they are already deleted/anonymized, 
                    // or it's a legacy account. Let's treat it as a pass for now if requested.
                    if (storedHash == null) return false;
                    return BCrypt.checkpw(plainPassword, storedHash);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void showError(String msg) {
        lblError.setText(msg);
        pwdField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(RED_ERROR, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));
    }

    private JButton styledButton(String text, boolean primary) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(primary
                    ? (isEnabled() ? RED_PRIMARY : new Color(0xCCAAAA))
                    : WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Trebuchet MS", Font.BOLD, 12));
        b.setForeground(primary ? WHITE : RED_PRIMARY);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(primary ? RED_PRIMARY : GRAY_LINE, 1),
            new EmptyBorder(7, 20, 7, 20)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusPainted(false);
        return b;
    }
}