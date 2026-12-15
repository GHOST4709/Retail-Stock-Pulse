
package database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:h2:file:./data/retail_stock_pulse;MODE=MySQL;DATABASE_TO_LOWER=TRUE";

    private static boolean initialized = false;

    private DatabaseConnection() {
    }

    // CONNECT TO DATABASE
    public static Connection getConnection() throws SQLException {

        String url = System.getenv().getOrDefault("DB_URL", DEFAULT_URL).trim();

        String username = System.getenv().getOrDefault(
                "DB_USER", url.startsWith("jdbc:h2:") ? "sa" : "root"
        );

        String password = System.getenv().getOrDefault("DB_PASSWORD", "");

        // Create data folder for default H2 database
        if (url.equals(DEFAULT_URL)) {
            try {
                Files.createDirectories(Path.of("data"));
            } catch (IOException e) {
                throw new SQLException("Cannot create database folder.", e);
            }
        }

        // Create tables for H2 database
        if (url.startsWith("jdbc:h2:")) {
            initializeDatabase(url, username, password);
        }

        return DriverManager.getConnection(url, username, password);
    }

    // CREATE TABLES
    private static synchronized void initializeDatabase(
            String url, String username, String password) throws SQLException {

        if (initialized) {
            return;
        }

        try (Connection con = DriverManager.getConnection(url, username, password);
             Statement stmt = con.createStatement()) {

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS category (" +
                "category_id INT AUTO_INCREMENT PRIMARY KEY, " +
                "category_name VARCHAR(100) NOT NULL UNIQUE)"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS product (" +
                "sku VARCHAR(64) PRIMARY KEY, " +
                "product_name VARCHAR(150) NOT NULL, " +
                "category_id INT NOT NULL, " +
                "selling_price DECIMAL(12,2) NOT NULL CHECK(selling_price > 0), " +
                "current_stock INT NOT NULL DEFAULT 0 CHECK(current_stock >= 0), " +
                "reorder_level INT NOT NULL DEFAULT 0 CHECK(reorder_level >= 0), " +
                "FOREIGN KEY(category_id) REFERENCES category(category_id))"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS purchase_receipt (" +
                "receipt_id INT AUTO_INCREMENT PRIMARY KEY, " +
                "sku VARCHAR(64) NOT NULL, " +
                "quantity INT NOT NULL CHECK(quantity > 0), " +
                "purchase_date DATE NOT NULL, " +
                "FOREIGN KEY(sku) REFERENCES product(sku))"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS sale_transaction (" +
                "sale_id INT AUTO_INCREMENT PRIMARY KEY, " +
                "sku VARCHAR(64) NOT NULL, " +
                "quantity INT NOT NULL CHECK(quantity > 0), " +
                "selling_price DECIMAL(12,2) NOT NULL CHECK(selling_price > 0), " +
                "sale_date DATE NOT NULL, " +
                "FOREIGN KEY(sku) REFERENCES product(sku))"
            );

            // Insert default categories
            String[] categories = {
                "Beverages", "Bakery", "Dairy",
                "Household", "Personal Care", "Produce"
            };

            for (String category : categories) {
                seedCategory(stmt, category);
            }

        } catch (SQLException e) {
            throw new SQLException("Database initialization failed: " + e.getMessage(), e);
        }

        initialized = true;
    }

    // INSERT CATEGORY IF IT DOES NOT EXIST
    private static void seedCategory(Statement stmt, String name)
            throws SQLException {

        String sql = "INSERT INTO category (category_name) " +
                     "SELECT '" + name + "' WHERE NOT EXISTS " +
                     "(SELECT 1 FROM category WHERE category_name = '" + name + "')";

        stmt.executeUpdate(sql);
    }
}
