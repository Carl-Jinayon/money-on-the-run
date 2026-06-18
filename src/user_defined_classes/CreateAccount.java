/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package user_defined_classes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.mindrot.jbcrypt.BCrypt;

/**
 *
 * @author carl
 */
public class CreateAccount {
    
    // =========================
    // MAIN CREATE ACCOUNT METHOD
    // =========================
    public static boolean registerUser(
            String username,
            String password,
            String confirm_password,
            String nickname,
            String birthday,
            String reset_code
    ) {

        // =========================
        // USERNAME VALIDATION
        // lowercase letters, numbers, underscore
        // 3 to 20 characters
        // =========================
        if (!username.matches("^[a-z0-9_]{3,20}$")) {
            javax.swing.JOptionPane.showMessageDialog(null, 
                "Invalid username. Use lowercase letters, numbers, underscore only. (3-20 characters)");
            return false;
        }
        
        // Check if username already exists
        if (isUsernameTaken(username)) {
            javax.swing.JOptionPane.showMessageDialog(null, 
                "Username already taken. Please choose another one.");
            return false;
        }

        // =========================
        // PASSWORD MATCH VALIDATION
        // =========================
        if (!password.equals(confirm_password)) {
            javax.swing.JOptionPane.showMessageDialog(null, "Passwords do not match.");
            return false;
        }

        // =========================
        // PASSWORD STRENGTH VALIDATION
        // Same requirements as ResetPassword and ChangePassword
        // =========================
        if (!isStrongPassword(password)) {
            javax.swing.JOptionPane.showMessageDialog(null, 
                "Password is not strong enough!\n\n" +
                "Password must contain:\n" +
                "• At least 8 characters\n" +
                "• At least one uppercase letter (A-Z)\n" +
                "• At least one lowercase letter (a-z)\n" +
                "• At least one number (0-9)\n" +
                "• At least one special character (!@#$%^&* etc.)");
            return false;
        }

        // =========================
        // DISPLAY NAME VALIDATION
        // letters, numbers, spaces only
        // 3 to 100 characters
        // =========================
        if (!nickname.matches("^[a-zA-Z0-9 ]{3,100}$")) {
            javax.swing.JOptionPane.showMessageDialog(null, "Invalid display name. (3-100 characters, letters, numbers, spaces only)");
            return false;
        }

        // =========================
        // BIRTHDAY VALIDATION
        // YYYY-MM-DD
        // =========================
        LocalDate parsedBirthday;

        try {
            parsedBirthday = LocalDate.parse(birthday);
        } catch (DateTimeParseException e) {
            javax.swing.JOptionPane.showMessageDialog(null, 
                "Invalid birthday format. Use YYYY-MM-DD.");
            return false;
        }
        
        // Check if user is at least 13 years old (optional but recommended)
        LocalDate today = LocalDate.now();
        LocalDate minAgeDate = today.minusYears(13);
        if (parsedBirthday.isAfter(minAgeDate)) {
            javax.swing.JOptionPane.showMessageDialog(null, 
                "You must be at least 13 years old to create an account.");
            return false;
        }
        
        // =========================
        // RESET CODE VALIDATION
        // Must be at least 6 characters
        // =========================
        if (reset_code == null || reset_code.length() < 6) {
            javax.swing.JOptionPane.showMessageDialog(null, 
                "Recovery code must be at least 6 characters long.");
            return false;
        }

        // =========================
        // HASH PASSWORD
        // =========================
        String hashedPassword = BCrypt.hashpw(
                password,
                BCrypt.gensalt()
        );

        // =========================
        // HASH RESET CODE
        // =========================
        String hashedResetCode = BCrypt.hashpw(
                reset_code,
                BCrypt.gensalt()
        );

        // =========================
        // INSERT INTO DATABASE
        // =========================
        String sql = """
            INSERT INTO users
            (username, password_hash, display_name, birthday, reset_code_hash)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (
            Connection conn = DatabaseConfig.getConnection();

            PreparedStatement ps = conn.prepareStatement(sql)
        ) {

            ps.setString(1, username.toLowerCase());
            ps.setString(2, hashedPassword);
            ps.setString(3, nickname);
            ps.setDate(4, Date.valueOf(parsedBirthday));
            ps.setString(5, hashedResetCode);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                javax.swing.JOptionPane.showMessageDialog(null, "Account created successfully!");
                return true;
            } else {
                javax.swing.JOptionPane.showMessageDialog(null, "Failed to create account.");
                return false;
            }

        } catch (Exception e) {
            e.printStackTrace();
            javax.swing.JOptionPane.showMessageDialog(null, "Database error. Please try again.");
            return false;
        }
    }
    
    // =========================
    // CHECK IF USERNAME EXISTS
    // =========================
    public static boolean isUsernameTaken(String username) {
        String sql = "SELECT username FROM users WHERE username = ? AND is_deleted = FALSE";

        try (
            Connection conn = DatabaseConfig.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, username.toLowerCase());
            var rs = ps.executeQuery();
            return rs.next(); // true = exists
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    // =========================
    // PASSWORD STRENGTH CHECKER
    // Same as ResetPassword and ChangeUsername classes
    // =========================
    private static boolean isStrongPassword(String password) {
        boolean hasMinLength = password.length() >= 8;
        boolean hasUppercase = password.matches(".*[A-Z].*");
        boolean hasLowercase = password.matches(".*[a-z].*");
        boolean hasDigit = password.matches(".*[0-9].*");
        boolean hasSpecialChar = password.matches(".*[!@#$%^&*(),.?\":{}|<>].*");
        
        return hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar;
    }
    
    // =========================
    // GET PASSWORD REQUIREMENTS MESSAGE
    // =========================
    public static String getPasswordRequirements() {
        return "Password must contain:\n" +
               "• At least 8 characters\n" +
               "• At least one uppercase letter (A-Z)\n" +
               "• At least one lowercase letter (a-z)\n" +
               "• At least one number (0-9)\n" +
               "• At least one special character (!@#$%^&* etc.)";
    }
}