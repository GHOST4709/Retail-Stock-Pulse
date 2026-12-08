
package database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;

public class DatabaseTest {

    public static void main(String[] args) {

        try (Connection conn = DatabaseConnection.getConnection()) {

            DatabaseMetaData meta = conn.getMetaData();

            System.out.println("Database connection successful!");
            System.out.println("Database: " + conn.getCatalog());
            System.out.println("MySQL Version: " + meta.getDatabaseProductVersion());

        } catch (Exception e) {
            System.out.println("Database connection failed!");
            e.printStackTrace();
        }
    }
}
