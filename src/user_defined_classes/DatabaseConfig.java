package user_defined_classes;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.io.FileInputStream;
import java.io.IOException;

public class DatabaseConfig {
    
    private static String DB_URL;
    private static String DB_USER;
    private static String DB_PASS;
    
    public static java.io.File getConfigFile() {
        try {
            java.net.URI uri = DatabaseConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            java.io.File jarFile = new java.io.File(uri);
            java.io.File dir = jarFile.getParentFile();
            return new java.io.File(dir, "db.properties");
        } catch (Exception e) {
            return new java.io.File("db.properties");
        }
    }
    
    static {
        try {
            Properties props = new Properties();
            java.io.File configFile = getConfigFile();
            if (!configFile.exists()) {
                throw new IOException("Database configuration file not found at: " + configFile.getAbsolutePath());
            }
            try (FileInputStream in = new FileInputStream(configFile)) {
                props.load(in);
            }
            
            String type = props.getProperty("db.type");
            String host = props.getProperty("db.host");
            String port = props.getProperty("db.port");
            String name = props.getProperty("db.name");
            DB_USER = props.getProperty("db.user");
            DB_PASS = props.getProperty("db.password");
            
            if (type.equalsIgnoreCase("postgresql")) {
                DB_URL = "jdbc:postgresql://" + host + ":" + port + "/" + name;
                // Build parameters
                StringBuilder params = new StringBuilder();
                String ssl = props.getProperty("db.sslmode");
                if (ssl != null && !ssl.isEmpty()) {
                    params.append("sslmode=").append(ssl);
                }
                String channel = props.getProperty("db.channel_binding");
                if (channel != null && !channel.isEmpty()) {
                    if (params.length() > 0) params.append("&");
                    params.append("channel_binding=").append(channel);
                }
                if (params.length() > 0) {
                    DB_URL += "?" + params.toString();
                }
                Class.forName("org.postgresql.Driver");
            } else if (type.equalsIgnoreCase("mysql")) {
                DB_URL = "jdbc:mysql://" + host + ":" + port + "/" + name;
                Class.forName("com.mysql.cj.jdbc.Driver");
            } else {
                throw new RuntimeException("Unsupported db.type: " + type);
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("Failed to initialize database configuration", e);
        }
    }
    
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }
    
    public static String getUrl() { return DB_URL; }
    public static String getUser() { return DB_USER; }
    public static String getPass() { return DB_PASS; }
}