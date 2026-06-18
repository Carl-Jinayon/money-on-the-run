/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package Default;

import javax.swing.JOptionPane;

/**
 *
 * @author carl
 */
public class password_reset extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(password_reset.class.getName());

    /**
     * Creates new form password_reset
     */
    public password_reset() {
        initComponents();
    }
    
    private boolean isUsernameExists(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ? AND is_deleted = FALSE";
        try (java.sql.Connection conn = user_defined_classes.DatabaseConfig.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean isResetCodeValid(String username, String code) {
        String sql = "SELECT reset_code_hash FROM users WHERE username = ? AND is_deleted = FALSE";
        try (java.sql.Connection conn = user_defined_classes.DatabaseConfig.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("reset_code_hash");
                    if (storedHash == null) return false;
                    return org.mindrot.jbcrypt.BCrypt.checkpw(code, storedHash);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean isNewPasswordSameAsOld(String username, String newPassword) {
        String sql = "SELECT password_hash FROM users WHERE username = ? AND is_deleted = FALSE";
        try (java.sql.Connection conn = user_defined_classes.DatabaseConfig.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String oldHash = rs.getString("password_hash");
                    return org.mindrot.jbcrypt.BCrypt.checkpw(newPassword, oldHash);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    private void checkPasswordStrength() {
        String passwordText = new String(password.getPassword());
        
        // Calculate strength score
        int score = 0;
        
        // Length check
        if (passwordText.length() >= 8) {
            score++;
        }
        if (passwordText.length() >= 12) {
            score++;
        }
        
        // Uppercase check
        if (passwordText.matches(".*[A-Z].*")) {
            score++;
        }
        
        // Lowercase check
        if (passwordText.matches(".*[a-z].*")) {
            score++;
        }
        
        // Digit check
        if (passwordText.matches(".*[0-9].*")) {
            score++;
        }
        
        // Special character check
        if (passwordText.matches(".*[!@#$%^&*(),.?\":{}|<>].*")) {
            score++;
        }
        
        // Determine strength based on score
        if (passwordText.isEmpty()) {
            strength1.setText(""); // Clear the additional label
            return;
        } else if (passwordText.length() < 6) {
            strength1.setText("Password must be at least 6 characters");
            strength1.setForeground(java.awt.Color.RED);
        } else if (score <= 2) {
            strength1.setText("Use uppercase, numbers, or special characters");
            strength1.setForeground(java.awt.Color.RED);
        } else if (score <= 4) {
            strength1.setText("Add uppercase, numbers, or special characters for strong password");
            strength1.setForeground(new java.awt.Color(255, 165, 0));
        } else {
            strength1.setText("Strong password!");
            strength1.setForeground(java.awt.Color.GREEN);
        }
        
        // Re-check password match when strength changes
        checkPasswordMatch();
    }
    
    private void checkPasswordMatch() {
        String passwordText = new String(password.getPassword());
        String confirmPasswordText = new String(confirm_password.getPassword());

        if (passwordText.isEmpty() || confirmPasswordText.isEmpty()) {
            passwordStatusLabel.setText("");
            return;
        }

        if (passwordText.equals(confirmPasswordText)) {
            passwordStatusLabel.setText("✓ Passwords match");
            passwordStatusLabel.setForeground(java.awt.Color.GREEN);
        } else {
            passwordStatusLabel.setText("✗ Passwords do not match");
            passwordStatusLabel.setForeground(java.awt.Color.RED);
        }
    }
    
    private boolean isPasswordStrongEnough() {
        String passwordText = new String(password.getPassword());
        
        // Strong password requirements
        boolean hasMinLength = passwordText.length() >= 8;
        boolean hasUppercase = passwordText.matches(".*[A-Z].*");
        boolean hasLowercase = passwordText.matches(".*[a-z].*");
        boolean hasDigit = passwordText.matches(".*[0-9].*");
        boolean hasSpecialChar = passwordText.matches(".*[!@#$%^&*(),.?\":{}|<>].*");
        
        return hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar;
    }
    
   private boolean isFormValid() {
        String usernameText = username.getText().trim();
        String resetCodeText = new String(reset_code.getPassword());
        String passwordText = new String(password.getPassword());
        String confirmPasswordText = new String(confirm_password.getPassword());

        // 1. Username empty
        if (usernameText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your username", "Validation Error", JOptionPane.ERROR_MESSAGE);
            username.requestFocus();
            return false;
        }
        // 2. Username exists?
        if (!isUsernameExists(usernameText)) {
            JOptionPane.showMessageDialog(this, "Username not found.", "Invalid Username", JOptionPane.ERROR_MESSAGE);
            username.requestFocus();
            return false;
        }
        // 3. Reset code empty
        if (resetCodeText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your reset code", "Validation Error", JOptionPane.ERROR_MESSAGE);
            reset_code.requestFocus();
            return false;
        }
        // 4. Reset code valid?
        if (!isResetCodeValid(usernameText, resetCodeText)) {
            JOptionPane.showMessageDialog(this, "Reset code is incorrect.", "Invalid Reset Code", JOptionPane.ERROR_MESSAGE);
            reset_code.requestFocus();
            return false;
        }
        // 5. Password empty
        if (passwordText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a new password", "Validation Error", JOptionPane.ERROR_MESSAGE);
            password.requestFocus();
            return false;
        }
        // 6. Password strength (existing logic, unchanged)
        if (!isPasswordStrongEnough()) {
            JOptionPane.showMessageDialog(this, 
                "Password is not strong enough!\n\n" +
                "Password must contain:\n" +
                "• At least 8 characters\n" +
                "• At least one uppercase letter\n" +
                "• At least one lowercase letter\n" +
                "• At least one number\n" +
                "• At least one special character (!@#$%^&* etc.)",
                "Weak Password", JOptionPane.WARNING_MESSAGE);
            password.requestFocus();
            return false;
        }
        // 7. Passwords match
        if (!passwordText.equals(confirmPasswordText)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match!", "Validation Error", JOptionPane.ERROR_MESSAGE);
            confirm_password.requestFocus();
            return false;
        }
        // 8. New password same as old? (NEW CHECK)
        if (isNewPasswordSameAsOld(usernameText, passwordText)) {
            JOptionPane.showMessageDialog(this, "New password must be different from your current password.", "Same Password", JOptionPane.ERROR_MESSAGE);
            password.requestFocus();
            return false;
        }
        return true;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel5 = new javax.swing.JPanel();
        passwordStatusLabel = new javax.swing.JLabel();
        confirm_password = new javax.swing.JPasswordField();
        jLabel36 = new javax.swing.JLabel();
        jLabel37 = new javax.swing.JLabel();
        jLabel38 = new javax.swing.JLabel();
        reset = new javax.swing.JButton();
        jLabel42 = new javax.swing.JLabel();
        jLabel43 = new javax.swing.JLabel();
        password = new javax.swing.JPasswordField();
        reset_code = new javax.swing.JPasswordField();
        jLabel45 = new javax.swing.JLabel();
        username = new javax.swing.JTextField();
        show_confirm_password = new javax.swing.JCheckBox();
        show_password = new javax.swing.JCheckBox();
        strength1 = new javax.swing.JLabel();
        btnCancel = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Reset password");
        setMinimumSize(new java.awt.Dimension(459, 480));
        setPreferredSize(new java.awt.Dimension(459, 480));
        setResizable(false);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel5.setBackground(new java.awt.Color(230, 242, 242));
        jPanel5.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel5.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        passwordStatusLabel.setFont(new java.awt.Font("URW Gothic", 0, 10)); // NOI18N
        jPanel5.add(passwordStatusLabel, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 270, 250, 20));

        confirm_password.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        confirm_password.addActionListener(this::confirm_passwordActionPerformed);
        confirm_password.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                confirm_passwordKeyReleased(evt);
            }
        });
        jPanel5.add(confirm_password, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 240, 370, 30));

        jLabel36.setFont(new java.awt.Font("URW Gothic", 1, 15)); // NOI18N
        jLabel36.setForeground(new java.awt.Color(204, 51, 0));
        jLabel36.setText("Username *");
        jPanel5.add(jLabel36, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 80, -1, 20));

        jLabel37.setFont(new java.awt.Font("URW Gothic", 1, 15)); // NOI18N
        jLabel37.setForeground(new java.awt.Color(204, 51, 0));
        jLabel37.setText("Password Reset Code *");
        jPanel5.add(jLabel37, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 290, -1, -1));

        jLabel38.setFont(new java.awt.Font("URW Gothic", 0, 14)); // NOI18N
        jLabel38.setForeground(new java.awt.Color(0, 102, 102));
        jLabel38.setText("Secure Your Account");
        jPanel5.add(jLabel38, new org.netbeans.lib.awtextra.AbsoluteConstraints(160, 50, -1, -1));

        reset.setBackground(new java.awt.Color(204, 51, 0));
        reset.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        reset.setForeground(new java.awt.Color(255, 255, 255));
        reset.setText("Save Changes");
        reset.addActionListener(this::resetActionPerformed);
        jPanel5.add(reset, new org.netbeans.lib.awtextra.AbsoluteConstraints(140, 360, 160, 30));

        jLabel42.setFont(new java.awt.Font("URW Gothic", 1, 24)); // NOI18N
        jLabel42.setForeground(new java.awt.Color(255, 153, 51));
        jLabel42.setText("Reset Password");
        jPanel5.add(jLabel42, new org.netbeans.lib.awtextra.AbsoluteConstraints(130, 20, -1, -1));

        jLabel43.setFont(new java.awt.Font("URW Gothic", 1, 15)); // NOI18N
        jLabel43.setForeground(new java.awt.Color(204, 51, 0));
        jLabel43.setText("Confirm New Password *");
        jPanel5.add(jLabel43, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 220, -1, -1));

        password.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        password.addActionListener(this::passwordActionPerformed);
        password.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                passwordKeyReleased(evt);
            }
        });
        jPanel5.add(password, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 170, 370, 30));

        reset_code.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        reset_code.addActionListener(this::reset_codeActionPerformed);
        jPanel5.add(reset_code, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 310, 370, 30));

        jLabel45.setFont(new java.awt.Font("URW Gothic", 1, 15)); // NOI18N
        jLabel45.setForeground(new java.awt.Color(204, 51, 0));
        jLabel45.setText("New Password *");
        jPanel5.add(jLabel45, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 150, -1, -1));

        username.setFont(new java.awt.Font("URW Gothic", 0, 15)); // NOI18N
        username.addActionListener(this::usernameActionPerformed);
        username.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                usernameKeyReleased(evt);
            }
        });
        jPanel5.add(username, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 100, 370, 30));

        show_confirm_password.setFont(new java.awt.Font("URW Gothic", 0, 12)); // NOI18N
        show_confirm_password.setText("Show Password");
        show_confirm_password.addActionListener(this::show_confirm_passwordActionPerformed);
        jPanel5.add(show_confirm_password, new org.netbeans.lib.awtextra.AbsoluteConstraints(300, 270, -1, -1));

        show_password.setFont(new java.awt.Font("URW Gothic", 0, 12)); // NOI18N
        show_password.setText("Show Password");
        show_password.addActionListener(this::show_passwordActionPerformed);
        jPanel5.add(show_password, new org.netbeans.lib.awtextra.AbsoluteConstraints(300, 200, -1, -1));

        strength1.setFont(new java.awt.Font("URW Gothic", 0, 10)); // NOI18N
        jPanel5.add(strength1, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 200, 260, 20));

        btnCancel.setBackground(new java.awt.Color(255, 153, 51));
        btnCancel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCancel.setForeground(new java.awt.Color(255, 255, 255));
        btnCancel.setText("Cancel");
        btnCancel.addActionListener(this::btnCancelActionPerformed);
        jPanel5.add(btnCancel, new org.netbeans.lib.awtextra.AbsoluteConstraints(180, 400, 90, 30));

        getContentPane().add(jPanel5, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 460, 450));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/resources/main_white.jpg"))); // NOI18N
        jLabel1.setText("jLabel1");
        jLabel1.setMinimumSize(new java.awt.Dimension(749, 470));
        jLabel1.setPreferredSize(new java.awt.Dimension(553, 556));
        getContentPane().add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, -10, 550, 630));

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void show_passwordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_show_passwordActionPerformed
        // TODO add your handling code here:
        if (show_password.isSelected()) {
            password.setEchoChar((char) 0); // show text
        } else {
            password.setEchoChar('*'); // hide text
        }
    }//GEN-LAST:event_show_passwordActionPerformed

    private void show_confirm_passwordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_show_confirm_passwordActionPerformed
        // TODO add your handling code here:
        if (show_confirm_password.isSelected()) {
            confirm_password.setEchoChar((char) 0); // show text
        } else {
            confirm_password.setEchoChar('*'); // hide text
        }
    }//GEN-LAST:event_show_confirm_passwordActionPerformed

    private void usernameKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_usernameKeyReleased
        // TODO add your handling code here:
        username.setText(username.getText().toLowerCase());
    }//GEN-LAST:event_usernameKeyReleased

    private void usernameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_usernameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_usernameActionPerformed

    private void reset_codeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_reset_codeActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_reset_codeActionPerformed

    private void passwordKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_passwordKeyReleased
        // TODO add your handling code here:
        checkPasswordStrength();
    }//GEN-LAST:event_passwordKeyReleased

    private void passwordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_passwordActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_passwordActionPerformed

    private void resetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_resetActionPerformed
        // TODO add your handling code here:
          if (isFormValid()) {
            boolean success = user_defined_classes.ResetPassword.resetPassword(
                username.getText(), 
                new String(reset_code.getPassword()), 
                new String(password.getPassword()), 
                new String(confirm_password.getPassword())
            );

            if (success) {
                javax.swing.JOptionPane.showMessageDialog(this, 
                    "Password reset successfully!\nPlease login with your new password.", 
                    "Success", 
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
                new default_frame().setVisible(true);
                this.dispose();
            }
        }
    }//GEN-LAST:event_resetActionPerformed

    private void confirm_passwordKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_confirm_passwordKeyReleased
        // TODO add your handling code here:
        checkPasswordMatch();
    }//GEN-LAST:event_confirm_passwordKeyReleased

    private void confirm_passwordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_confirm_passwordActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_confirm_passwordActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        // TODO add your handling code here:
        int confirm = javax.swing.JOptionPane.showConfirmDialog(this,
            "Discard changes?",
            "Cancel", javax.swing.JOptionPane.YES_NO_OPTION);
        if (confirm == javax.swing.JOptionPane.YES_OPTION) {
            this.dispose();
        }
    }//GEN-LAST:event_btnCancelActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new password_reset().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JPasswordField confirm_password;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel36;
    private javax.swing.JLabel jLabel37;
    private javax.swing.JLabel jLabel38;
    private javax.swing.JLabel jLabel42;
    private javax.swing.JLabel jLabel43;
    private javax.swing.JLabel jLabel45;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPasswordField password;
    private javax.swing.JLabel passwordStatusLabel;
    private javax.swing.JButton reset;
    private javax.swing.JPasswordField reset_code;
    private javax.swing.JCheckBox show_confirm_password;
    private javax.swing.JCheckBox show_password;
    private javax.swing.JLabel strength1;
    private javax.swing.JTextField username;
    // End of variables declaration//GEN-END:variables
}
