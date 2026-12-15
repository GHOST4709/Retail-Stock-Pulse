
package service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.List;

import database.ProductDAO;
import model.Product;

public class InventoryCsvExportService {

    private ProductDAO productDAO;

    public InventoryCsvExportService(ProductDAO productDAO) {
        this.productDAO = productDAO;
    }

    // EXPORT INVENTORY TO CSV
    public int exportInventory(Path filePath) throws SQLException, IOException {

        List<Product> products = productDAO.getAllProducts();

        Path path = filePath.toAbsolutePath().normalize();

        // Create folder if it doesn't exist
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                path, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {

            // Write column names
            writeRow(writer,
                "SKU", "Product Name", "Category ID", "Category",
                "Selling Price", "Current Stock", "Reorder Level"
            );

            // Write product details
            for (Product p : products) {

                writeRow(writer,
                    p.getSku(),
                    p.getProductName(),
                    String.valueOf(p.getCategoryId()),
                    p.getCategoryName(),
                    String.format(java.util.Locale.ROOT, "%.2f", p.getSellingPrice()),
                    String.valueOf(p.getCurrentStock()),
                    String.valueOf(p.getReorderLevel())
                );
            }
        }

        System.out.println("CSV file created successfully!");

        return products.size();
    }

    // WRITE ONE ROW IN CSV
    private void writeRow(BufferedWriter writer, String... values)
            throws IOException {

        for (int i = 0; i < values.length; i++) {

            if (i > 0) {
                writer.write(",");
            }

            // Handle double quotes inside text
            String value = values[i].replace("\"", "\"\"");

            writer.write("\"" + value + "\"");
        }

        writer.write("\r\n");
    }
}
