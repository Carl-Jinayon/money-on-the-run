package Default;

import javax.swing.*;
import java.awt.*;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseSetupWizard extends JDialog {

    private JRadioButton radioNeon;
    private JRadioButton radioLocal;
    private JTextField hostField, portField, dbNameField, userField, passField, sslField, channelField;
    private JButton testButton, saveButton;
    private JLabel statusLabel;
    private JLabel currentConfigLabel;
    private Properties currentProperties = new Properties();

    public DatabaseSetupWizard(Frame owner) {
        super(owner, "Database Configuration Guide", true);
        setSize(750, 650);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());

        // Load current properties
        loadCurrentProperties();

        // Top explanation panel
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String currentInfo = "None (Using defaults)";
        if (!currentProperties.isEmpty()) {
            currentInfo = currentProperties.getProperty("db.type") + " on " + currentProperties.getProperty("db.host");
        }
        
        currentConfigLabel = new JLabel("<html><b>Current Connection:</b> <font color='blue'>" + currentInfo + "</font></html>");
        currentConfigLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JLabel infoLabel = new JLabel("<html><h3>Welcome to Money on the Run</h3>"
                + "<p>You can store your data either <b>online (Neon PostgreSQL)</b> – recommended – or <b>locally (MySQL)</b>.<br>"
                + "Your connection details are pre‑filled for Neon. Change them if needed, or switch to local MySQL.</p></html>");
        
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.add(currentConfigLabel, BorderLayout.NORTH);
        headerPanel.add(infoLabel, BorderLayout.CENTER);
        
        topPanel.add(headerPanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // Center panel: radio buttons + input fields
        JPanel centerPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.anchor = GridBagConstraints.WEST;

        // Radio group – Neon selected by default
        radioNeon = new JRadioButton("Neon / PostgreSQL (online, no installation)");
        radioLocal = new JRadioButton("Local MySQL (requires MySQL installed)");
        ButtonGroup group = new ButtonGroup();
        group.add(radioNeon);
        group.add(radioLocal);
        radioNeon.setSelected(true);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        centerPanel.add(radioNeon, gbc);
        gbc.gridy = 1;
        centerPanel.add(radioLocal, gbc);
        gbc.gridwidth = 1;

        // Common fields
        JLabel hostLabel = new JLabel("Host:");
        hostField = new JTextField(30);
        JLabel portLabel = new JLabel("Port:");
        portField = new JTextField(10);
        JLabel dbLabel = new JLabel("Database name:");
        dbNameField = new JTextField(20);
        JLabel userLabel = new JLabel("Username:");
        userField = new JTextField(20);
        JLabel passLabel = new JLabel("Password:");
        passField = new JPasswordField(20);
        JLabel sslLabel = new JLabel("SSL mode (PostgreSQL only):");
        sslField = new JTextField(10);
        JLabel channelLabel = new JLabel("Channel binding (PostgreSQL only):");
        channelField = new JTextField(10);

        int row = 2;
        addRow(centerPanel, hostLabel, hostField, row++);
        addRow(centerPanel, portLabel, portField, row++);
        addRow(centerPanel, dbLabel, dbNameField, row++);
        addRow(centerPanel, userLabel, userField, row++);
        addRow(centerPanel, passLabel, passField, row++);
        addRow(centerPanel, sslLabel, sslField, row++);
        addRow(centerPanel, channelLabel, channelField, row++);

        add(centerPanel, BorderLayout.CENTER);

        // Button panel
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        testButton = new JButton("Test Connection");
        saveButton = new JButton("Save Configuration");
        JButton cancelButton = new JButton("Cancel");
        actionsPanel.add(testButton);
        actionsPanel.add(saveButton);
        actionsPanel.add(cancelButton);
        actionsPanel.setMaximumSize(new Dimension(800, 50));

        statusLabel = new JLabel("<html><div style='text-align: center;'>&nbsp;<br>&nbsp;</div></html>");
        statusLabel.setForeground(Color.BLUE);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);

        buttonPanel.add(actionsPanel);
        buttonPanel.add(Box.createVerticalStrut(10));
        buttonPanel.add(statusLabel);

        add(buttonPanel, BorderLayout.SOUTH);

        // Event handlers
        radioNeon.addActionListener(e -> {
            updateFieldsVisibility();
            resetStatus();
        });
        radioLocal.addActionListener(e -> {
            updateFieldsVisibility();
            resetStatus();
        });

        // Add listeners to reset status when any field is typed in
        javax.swing.event.DocumentListener resetListener = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { resetStatus(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { resetStatus(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { resetStatus(); }
        };
        hostField.getDocument().addDocumentListener(resetListener);
        portField.getDocument().addDocumentListener(resetListener);
        dbNameField.getDocument().addDocumentListener(resetListener);
        userField.getDocument().addDocumentListener(resetListener);
        passField.getDocument().addDocumentListener(resetListener);
        sslField.getDocument().addDocumentListener(resetListener);
        channelField.getDocument().addDocumentListener(resetListener);

        updateFieldsVisibility();

        testButton.addActionListener(e -> testConnection());
        saveButton.addActionListener(e -> saveConfiguration());
        cancelButton.addActionListener(e -> dispose());

        setDefaultValues();
    }

    private void resetStatus() {
        statusLabel.setText("<html><div style='text-align: center;'>&nbsp;<br>&nbsp;</div></html>");
        statusLabel.setForeground(Color.BLUE);
    }

    private void addRow(JPanel panel, JLabel label, JComponent field, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 10, 4, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(label, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, gbc);
    }

    private void loadCurrentProperties() {
        java.io.File configFile = user_defined_classes.DatabaseConfig.getConfigFile();
        if (configFile.exists()) {
            try (FileInputStream in = new FileInputStream(configFile)) {
                currentProperties.load(in);
            } catch (IOException e) {
                // Ignore
            }
        }
    }

    private void updateFieldsVisibility() {
        boolean isNeon = radioNeon.isSelected();
        sslField.setEnabled(isNeon);
        channelField.setEnabled(isNeon);
        
        // Only set default neon values if not already loaded from current config or if explicitly switching
        // Actually, let's keep it simple: if currentProperties matches the type, use it.
        String type = isNeon ? "postgresql" : "mysql";
        if (currentProperties.getProperty("db.type", "").equals(type)) {
            hostField.setText(currentProperties.getProperty("db.host", ""));
            portField.setText(currentProperties.getProperty("db.port", ""));
            dbNameField.setText(currentProperties.getProperty("db.name", ""));
            userField.setText(currentProperties.getProperty("db.user", ""));
            passField.setText(currentProperties.getProperty("db.password", ""));
            sslField.setText(currentProperties.getProperty("db.sslmode", ""));
            channelField.setText(currentProperties.getProperty("db.channel_binding", ""));
        } else {
            if (isNeon) {
                hostField.setText("ep-bitter-shape-ao181nfq.c-2.ap-southeast-1.aws.neon.tech");
                portField.setText("5432");
                dbNameField.setText("neondb");
                userField.setText("neondb_owner");
                passField.setText("npg_bl3CLUw1aSAk");
                sslField.setText("require");
                channelField.setText("require");
            } else {
                hostField.setText("localhost");
                portField.setText("3306");
                dbNameField.setText("money_on_the_run");
                userField.setText("root");
                passField.setText("");
                sslField.setText("");
                channelField.setText("");
            }
        }
        
        if (isNeon) {
            hostField.setToolTipText("Neon host (e.g., ep-bitter-shape-ao181nfq.c-2.ap-southeast-1.aws.neon.tech)");
        } else {
            hostField.setToolTipText("MySQL host (e.g., localhost)");
            dbNameField.setToolTipText("Name of your MySQL database");
        }
    }

    private void setDefaultValues() {
        // Pre-select based on current config
        String type = currentProperties.getProperty("db.type", "postgresql");
        if (type.equalsIgnoreCase("mysql")) {
            radioLocal.setSelected(true);
        } else {
            radioNeon.setSelected(true);
        }
        updateFieldsVisibility();
    }

    private void testConnection() {
        statusLabel.setText("Testing...");
        statusLabel.setForeground(Color.BLUE);
        try {
            String type = radioNeon.isSelected() ? "postgresql" : "mysql";
            String url = buildJdbcUrl(type);
            String user = userField.getText().trim();
            String password = passField.getText().trim();

            if (type.equals("postgresql")) {
                Class.forName("org.postgresql.Driver");
            } else {
                Class.forName("com.mysql.cj.jdbc.Driver");
            }

            // Set a short timeout for the test
            DriverManager.setLoginTimeout(10);
            
            try (Connection conn = DriverManager.getConnection(url, user, password)) {
                statusLabel.setText("<html><b>✓ Connection successful!</b></html>");
                statusLabel.setForeground(new Color(0, 128, 0)); // Dark green
            }
        } catch (ClassNotFoundException e) {
            statusLabel.setText("✗ JDBC driver missing: " + e.getMessage());
            statusLabel.setForeground(Color.RED);
        } catch (SQLException e) {
            String errorMsg = "✗ Connection failed: ";
            if (e.getSQLState() != null) {
                if (e.getSQLState().startsWith("08")) {
                    errorMsg += "Network error/Host unreachable";
                } else if (e.getSQLState().startsWith("28")) {
                    errorMsg += "Invalid username or password";
                } else if (e.getSQLState().startsWith("3D")) {
                    errorMsg += "Database does not exist";
                } else {
                    errorMsg += e.getMessage();
                }
            } else {
                errorMsg += e.getMessage();
            }
            
            statusLabel.setText("<html>" + errorMsg + "<br><small><i>Check your settings and try again.</i></small></html>");
            statusLabel.setForeground(Color.RED);
        } finally {
            revalidate();
            repaint();
        }
    }

    private void saveConfiguration() {
        boolean isNeon = radioNeon.isSelected();
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        String dbName = dbNameField.getText().trim();
        String user = userField.getText().trim();
        String password = passField.getText().trim();
        String ssl = sslField.getText().trim();
        String channel = channelField.getText().trim();

        if (host.isEmpty() || port.isEmpty() || dbName.isEmpty() || user.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all required fields (Host, Port, Database name, Username).",
                    "Missing Info", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Check if there are any changes
        String type = isNeon ? "postgresql" : "mysql";
        boolean changed = !type.equals(currentProperties.getProperty("db.type", ""))
                || !host.equals(currentProperties.getProperty("db.host", ""))
                || !port.equals(currentProperties.getProperty("db.port", ""))
                || !dbName.equals(currentProperties.getProperty("db.name", ""))
                || !user.equals(currentProperties.getProperty("db.user", ""))
                || !password.equals(currentProperties.getProperty("db.password", ""))
                || !ssl.equals(currentProperties.getProperty("db.sslmode", ""))
                || !channel.equals(currentProperties.getProperty("db.channel_binding", ""));

        if (!changed) {
            JOptionPane.showMessageDialog(this, 
                    "No changes detected from the current configuration.\nSave cancelled.", 
                    "No Changes", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Build properties file content
        StringBuilder content = new StringBuilder();
        content.append("# Database Configuration for Student Budget System\n");
        content.append("# --------------------------------------------\n");
        content.append("# Choose backend: postgresql (Neon) or mysql (local)\n\n");

        if (isNeon) {
            content.append("db.type=postgresql\n");
            content.append("db.host=").append(host).append("\n");
            content.append("db.port=").append(port).append("\n");
            content.append("db.name=").append(dbName).append("\n");
            content.append("db.user=").append(user).append("\n");
            content.append("db.password=").append(password).append("\n");
            content.append("db.sslmode=").append(sslField.getText().trim()).append("\n");
            if (!channelField.getText().trim().isEmpty()) {
                content.append("db.channel_binding=").append(channelField.getText().trim()).append("\n");
            }
            content.append("\n# For local MySQL, change db.type to mysql and use these defaults:\n");
            content.append("# db.type=mysql\n");
            content.append("# db.host=localhost\n");
            content.append("# db.port=3306\n");
            content.append("# db.name=money_on_the_run\n");
            content.append("# db.user=motr\n");
            content.append("# db.password=pass123\n");
        } else {
            // Local MySQL – use user's defaults
            content.append("db.type=mysql\n");
            content.append("db.host=").append(host).append("\n");
            content.append("db.port=").append(port).append("\n");
            content.append("db.name=").append(dbName).append("\n");
            content.append("db.user=").append(user).append("\n");
            content.append("db.password=").append(password).append("\n");
            content.append("\n# For Neon (PostgreSQL) online, uncomment the following block and comment the MySQL block:\n");
            content.append("# db.type=postgresql\n");
            content.append("# db.host=ep-bitter-shape-ao181nfq.c-2.ap-southeast-1.aws.neon.tech\n");
            content.append("# db.port=5432\n");
            content.append("# db.name=neondb\n");
            content.append("# db.user=neondb_owner\n");
            content.append("# db.password=npg_bl3CLUw1aSAk\n");
            content.append("# db.sslmode=require\n");
            content.append("# db.channel_binding=require\n");
        }

        try (FileOutputStream out = new FileOutputStream(user_defined_classes.DatabaseConfig.getConfigFile())) {
            out.write(content.toString().getBytes());

            int option = JOptionPane.showConfirmDialog(this,
                    "Database configuration saved successfully.\n\n" +
                    "The application must be restarted to apply the new settings.\n\n" +
                    "Do you want to restart the application now?",
                    "Restart Required",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE);

            if (option == JOptionPane.YES_OPTION) {
                restartApplication();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Please restart the application manually to use the new database configuration.",
                        "Restart Later", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Failed to save config: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void restartApplication() {
        try {
            java.net.URI uri = DatabaseSetupWizard.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI();
            String path = new java.io.File(uri).getAbsolutePath();
            
            if (path.endsWith(".jar")) {
                String javaBin = System.getProperty("java.home") + "/bin/java";
                if (System.getProperty("os.name").toLowerCase().contains("win")) {
                    javaBin += "w.exe"; // Use javaw for GUI app on Windows
                    if (!new java.io.File(javaBin).exists()) {
                        javaBin = System.getProperty("java.home") + "/bin/java.exe";
                    }
                }
                
                // Release the instance lock before starting the new process
                user_defined_classes.main.releaseLock();
                
                ProcessBuilder pb = new ProcessBuilder(javaBin, "-jar", path);
                pb.start();
                System.exit(0);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Running from IDE. Please restart the application manually.",
                        "Restart Manually", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Could not restart automatically: " + e.getMessage() + "\nPlease restart manually.",
                    "Restart Failed", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        }
    }

    private String buildJdbcUrl(String type) {
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        String dbName = dbNameField.getText().trim();
        if (type.equals("postgresql")) {
            String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbName;
            String ssl = sslField.getText().trim();
            String channel = channelField.getText().trim();
            if (!ssl.isEmpty() || !channel.isEmpty()) {
                StringBuilder params = new StringBuilder("?");
                if (!ssl.isEmpty()) params.append("sslmode=").append(ssl);
                if (!channel.isEmpty()) {
                    if (params.length() > 1) params.append("&");
                    params.append("channel_binding=").append(channel);
                }
                url += params.toString();
            }
            return url;
        } else {
            return "jdbc:mysql://" + host + ":" + port + "/" + dbName;
        }
    }

    public static void showWizard(Frame parent) {
        SwingUtilities.invokeLater(() -> new DatabaseSetupWizard(parent).setVisible(true));
    }
}