/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package user_defined_classes;

/**
 *
 * @author carl
 */
public class main {
    private static java.net.ServerSocket lockSocket;

    public static void releaseLock() {
        if (lockSocket != null && !lockSocket.isClosed()) {
            try {
                lockSocket.close();
            } catch (java.io.IOException e) {
                // Ignore
            }
        }
    }

    public static void main(String[] args) {
        try {
            // Single Instance Check
            try {
                lockSocket = new java.net.ServerSocket(54321);
            } catch (java.io.IOException e) {
                javax.swing.JOptionPane.showMessageDialog(null, 
                    "An instance of Student Budget System is already running.", 
                    "Already Running", 
                    javax.swing.JOptionPane.WARNING_MESSAGE);
                System.exit(0);
            }

            /* Set the Nimbus look and feel */
            try {
                for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        javax.swing.UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ex) {
                java.util.logging.Logger.getLogger(main.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
            }

            // Check if db.properties exists
            java.io.File dbFile = DatabaseConfig.getConfigFile();
            if (!dbFile.exists()) {
                int choice = javax.swing.JOptionPane.showConfirmDialog(null, 
                    "Database configuration file (db.properties) not found.\n" +
                    "Expected at: " + dbFile.getAbsolutePath() + "\n\n" +
                    "Would you like to run the Database Setup Wizard now?", 
                    "Configuration Missing", 
                    javax.swing.JOptionPane.YES_NO_OPTION);
                
                if (choice == javax.swing.JOptionPane.YES_OPTION) {
                    Default.DatabaseSetupWizard.showWizard(null);
                    return;
                } else {
                    System.exit(0);
                }
            }

            SessionInfo session = SessionManager.getValidSession();
            
            if (session != null) {
                new Default.user_frame(session.getUsername(), session.getUserId()).setVisible(true);
            } else {
                new Default.default_frame().setVisible(true);
            }
        } catch (Throwable t) {
            String message = t.getMessage();
            if (t instanceof ExceptionInInitializerError && t.getCause() != null) {
                message = t.getCause().getMessage();
            }
            javax.swing.JOptionPane.showMessageDialog(null, 
                "Application failed to start:\n" + message + "\n\nStack trace:\n" + getStackTrace(t), 
                "Startup Error", 
                javax.swing.JOptionPane.ERROR_MESSAGE);
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static String getStackTrace(Throwable t) {
        java.io.StringWriter sw = new java.io.StringWriter();
        java.io.PrintWriter pw = new java.io.PrintWriter(sw);
        t.printStackTrace(pw);
        return sw.toString();
    }
}
