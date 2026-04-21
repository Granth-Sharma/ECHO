package services;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class DatabaseService {

    private static HikariDataSource dataSource;

    public static void initialize() {
        try {
            Properties props = new Properties();
            try (InputStream in = DatabaseService.class.getResourceAsStream("/config.properties")) {
                if (in == null) throw new RuntimeException("Could not find config.properties");
                props.load(in);
            }

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(props.getProperty("db.url"));
            config.setUsername(props.getProperty("db.username"));
            config.setPassword(props.getProperty("db.password"));
            
            config.setMaximumPoolSize(10);
            config.setConnectionTimeout(30000);
            config.setIdleTimeout(600000);
            config.setMaxLifetime(1800000);

            dataSource = new HikariDataSource(config);
            
            initializeSchema();
            System.out.println("Database initialized successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Database connection failed. Please check your configuration.");
        }
    }

    private static void initializeSchema() throws SQLException {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "full_name VARCHAR(100) NOT NULL," +
                    "mobile VARCHAR(15)," +
                    "email VARCHAR(100) UNIQUE NOT NULL," +
                    "password VARCHAR(255) NOT NULL," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ");");

            stmt.execute("CREATE TABLE IF NOT EXISTS incidents (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "user_id INT NOT NULL," +
                    "title VARCHAR(150) NOT NULL," +
                    "type VARCHAR(50)," +
                    "scale ENUM('Local','Moderate','Large','Catastrophic')," +
                    "threat_level ENUM('Low','Moderate','High','Critical')," +
                    "description TEXT," +
                    "address VARCHAR(255)," +
                    "lat DOUBLE," +
                    "lng DOUBLE," +
                    "reporter VARCHAR(100)," +
                    "contact VARCHAR(15)," +
                    "additional_contact_info VARCHAR(255)," +
                    "reported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(id)" +
                    ");");
            
            // Attempt to add the column if it doesn't exist (handle legacy databases gracefully)
            try {
                stmt.execute("ALTER TABLE incidents ADD COLUMN additional_contact_info VARCHAR(255);");
            } catch (SQLException e) {
                // Ignore if column already exists
            }

            stmt.execute("CREATE TABLE IF NOT EXISTS routes (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "user_id INT NOT NULL," +
                    "origin VARCHAR(255)," +
                    "destination VARCHAR(255)," +
                    "origin_lat DOUBLE," +
                    "origin_lng DOUBLE," +
                    "dest_lat DOUBLE," +
                    "dest_lng DOUBLE," +
                    "calculated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(id)" +
                    ");");
        }
    }

    public static Connection getConnection() {
        if (dataSource == null) {
            throw new RuntimeException("Database connection failed. Please check your configuration.");
        }
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new RuntimeException("Database connection failed. Please check your configuration.");
        }
    }
}
