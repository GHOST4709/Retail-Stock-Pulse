package service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import database.ProductDAO;
import model.Product;

/** Writes the current product inventory as an RFC 4180-style CSV file. */
public class InventoryCsvExportService {
    private static final String[] HEADERS = {
            "SKU", "Product Name", "Category ID", "Category", "Selling Price",
            "Current Stock", "Reorder Level"
    };

    private final ProductDAO productDAO;

    public InventoryCsvExportService(ProductDAO productDAO) {
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO");
    }

    /** Exports a fresh database snapshot. Existing files are left untouched. */
    public int exportInventory(Path outputPath) throws SQLException, IOException {
        Objects.requireNonNull(outputPath, "outputPath");
        Path absolutePath = outputPath.toAbsolutePath().normalize();
        Path parent = absolutePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        List<Product> products = productDAO.getAllProducts();
        try (BufferedWriter writer = Files.newBufferedWriter(absolutePath,
                StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            writeRow(writer, HEADERS);
            for (Product product : products) {
                writeRow(writer,
                        product.getSku(),
                        product.getProductName(),
                        Integer.toString(product.getCategoryId()),
                        product.getCategoryName(),
                        String.format(Locale.ROOT, "%.2f", product.getSellingPrice()),
                        Integer.toString(product.getCurrentStock()),
                        Integer.toString(product.getReorderLevel()));
            }
        }
        return products.size();
    }

    private static void writeRow(BufferedWriter writer, String... values) throws IOException {
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                writer.write(',');
            }
            writer.write('"');
            writer.write(values[index].replace("\"", "\"\""));
            writer.write('"');
        }
        writer.write("\r\n");
    }
}
