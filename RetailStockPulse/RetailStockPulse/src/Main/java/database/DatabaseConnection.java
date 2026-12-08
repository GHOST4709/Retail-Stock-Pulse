package database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseConnection {
    private static final String DEFAULT_URL =
            "jdbc:h2:file:./data/retail_stock_pulse;MODE=MySQL;DATABASE_TO_LOWER=TRUE";
    private static volatile boolean embeddedSchemaInitialized;

    private DatabaseConnection() {
        // Utility class: do not create instances.
    }

    public static Connection getConnection() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", DEFAULT_URL).trim();
        String defaultUsername = url.startsWith("jdbc:h2:") ? "sa" : "root";
        String username = System.getenv().getOrDefault("DB_USER", defaultUsername);
        String password = System.getenv().getOrDefault("DB_PASSWORD", "");

        if (url.equals(DEFAULT_URL)) {
            try {
                Files.createDirectories(Path.of("data"));
            } catch (IOException exception) {
                throw new SQLException("Could not create the local data directory.", exception);
            }
        }

        if (url.startsWith("jdbc:h2:")) {
            initializeEmbeddedSchema(url, username, password);
        }

        return DriverManager.getConnection(url, username, password);
    }

    private static void initializeEmbeddedSchema(String url, String username, String password)
            throws SQLException {
        if (embeddedSchemaInitialized) {
            return;
        }

        synchronized (DatabaseConnection.class) {
            if (embeddedSchemaInitialized) {
                return;
            }

            try (Connection connection = DriverManager.getConnection(url, username, password);
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS category ("
                        + "category_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "category_name VARCHAR(100) NOT NULL UNIQUE)");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS product ("
                        + "sku VARCHAR(64) PRIMARY KEY, "
                        + "product_name VARCHAR(150) NOT NULL, "
                        + "category_id INT NOT NULL, "
                        + "selling_price DECIMAL(12, 2) NOT NULL CHECK (selling_price > 0), "
                        + "current_stock INT NOT NULL DEFAULT 0 CHECK (current_stock >= 0), "
                        + "reorder_level INT NOT NULL DEFAULT 0 CHECK (reorder_level >= 0), "
                        + "FOREIGN KEY (category_id) REFERENCES category(category_id))");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS purchase_receipt ("
                        + "receipt_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "sku VARCHAR(64) NOT NULL, "
                        + "quantity INT NOT NULL CHECK (quantity > 0), "
                        + "purchase_date DATE NOT NULL, "
                        + "FOREIGN KEY (sku) REFERENCES product(sku))");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS sale_transaction ("
                        + "sale_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "sku VARCHAR(64) NOT NULL, "
                        + "quantity INT NOT NULL CHECK (quantity > 0), "
                        + "selling_price DECIMAL(12, 2) NOT NULL CHECK (selling_price > 0), "
                        + "sale_date DATE NOT NULL, "
                        + "FOREIGN KEY (sku) REFERENCES product(sku))");

                seedCategory(statement, "Beverages");
                seedCategory(statement, "Bakery");
                seedCategory(statement, "Dairy");
                seedCategory(statement, "Household");
                seedCategory(statement, "Personal Care");
                seedCategory(statement, "Produce");
            } catch (SQLException exception) {
                throw new SQLException("Could not initialize the embedded H2 database: "
                        + exception.getMessage(), exception);
            }

            embeddedSchemaInitialized = true;
        }
    }

    private static void seedCategory(Statement statement, String categoryName) throws SQLException {
        statement.executeUpdate("INSERT INTO category (category_name) "
                + "SELECT '" + categoryName + "' WHERE NOT EXISTS "
                + "(SELECT 1 FROM category WHERE category_name = '" + categoryName + "')");
    }
}
