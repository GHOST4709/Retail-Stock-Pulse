
package app;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

import database.ProductDAO;
import database.TransactionDAO;
import exception.InsufficientStockException;
import exception.ProductNotFoundException;
import model.Category;
import model.Product;
import service.InventoryCsvExportService;
import service.InventoryService;
import service.ReportService;

public class Main {

    private Scanner scanner;
    private InventoryService inventoryService;
    private ReportService reportService;
    private InventoryCsvExportService csvExportService;

    public Main(Scanner scanner, InventoryService inventoryService) {
        this.scanner = scanner;
        this.inventoryService = inventoryService;

        reportService = new ReportService(inventoryService, new TransactionDAO());
        csvExportService = new InventoryCsvExportService(new ProductDAO());
    }

    public static void main(String[] args) {

        try {
            Scanner scanner = new Scanner(System.in);

            InventoryService inventoryService = new InventoryService();
            Main app = new Main(scanner, inventoryService);

            app.run();

            scanner.close();

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // MAIN MENU
    private void run() {

        boolean running = true;

        while (running) {

            System.out.println("\n===== RETAIL STOCK PULSE =====");
            System.out.println("1. Add Product");
            System.out.println("2. View All Products");
            System.out.println("3. Record Purchase");
            System.out.println("4. Record Sale");
            System.out.println("5. Low Stock Products");
            System.out.println("6. Reports");
            System.out.println("7. Export CSV");
            System.out.println("8. Exit");

            int choice = readInt("Enter choice: ");

            try {

                switch (choice) {

                    case 1:
                        addProduct();
                        break;

                    case 2:
                        viewAllProducts();
                        break;

                    case 3:
                        recordPurchaseReceipt();
                        break;

                    case 4:
                        recordSale();
                        break;

                    case 5:
                        showLowStockProducts();
                        break;

                    case 6:
                        showReportsMenu();
                        break;

                    case 7:
                        exportInventoryCsv();
                        break;

                    case 8:
                        running = false;
                        System.out.println("Thank you for using Retail Stock Pulse.");
                        break;

                    default:
                        System.out.println("Invalid choice!");
                }

            } catch (ProductNotFoundException | InsufficientStockException e) {
                System.out.println("Operation failed: " + e.getMessage());

            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());

            } catch (FileAlreadyExistsException e) {
                System.out.println("File already exists: " + e.getFile());

            } catch (IOException e) {
                System.out.println("CSV export failed: " + e.getMessage());

            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
    }

    // ADD PRODUCT
    private void addProduct() throws SQLException {

        List<Category> categories = inventoryService.getAllCategories();

        if (categories.isEmpty()) {
            System.out.println("No categories available.");
            return;
        }

        System.out.println("\nAvailable Categories:");

        for (Category c : categories) {
            System.out.println(c.getCategoryId() + ". " + c.getCategoryName());
        }

        String sku = readText("Enter SKU: ");
        String name = readText("Enter product name: ");
        int categoryId = readInt("Enter category ID: ");

        Category selectedCategory = null;

        for (Category c : categories) {
            if (c.getCategoryId() == categoryId) {
                selectedCategory = c;
                break;
            }
        }

        if (selectedCategory == null) {
            throw new IllegalArgumentException("Invalid category ID.");
        }

        double price = readDouble("Enter selling price: ");
        int reorderLevel = readInt("Enter reorder level: ");

        inventoryService.addProduct(
            sku, name, categoryId,
            selectedCategory.getCategoryName(),
            price, reorderLevel
        );

        System.out.println("Product added successfully!");
        System.out.println("Initial stock is 0.");
    }

    // VIEW ALL PRODUCTS
    private void viewAllProducts() {

        List<Product> products = inventoryService.getAllProducts();

        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.println("\n===== ALL PRODUCTS =====");

        System.out.printf("%-12s %-22s %-15s %12s %10s %14s%n",
                "SKU", "Product", "Category",
                "Price", "Stock", "Reorder Level");

        for (Product p : products) {

            System.out.printf("%-12s %-22s %-15s %12.2f %10d %14d%n",
                    p.getSku(),
                    p.getProductName(),
                    p.getCategoryName(),
                    p.getSellingPrice(),
                    p.getCurrentStock(),
                    p.getReorderLevel());
        }
    }

    // RECORD PURCHASE
    private void recordPurchaseReceipt()
            throws SQLException, ProductNotFoundException {

        String sku = readText("Enter product SKU: ");
        int quantity = readInt("Enter received quantity: ");

        int stock = inventoryService.recordPurchase(sku, quantity);

        System.out.println("Purchase recorded successfully!");
        System.out.println("Updated stock: " + stock);
    }

    // RECORD SALE
    private void recordSale()
            throws SQLException, ProductNotFoundException,
            InsufficientStockException {

        String sku = readText("Enter product SKU: ");
        int quantity = readInt("Enter sale quantity: ");

        TransactionDAO.SaleOutcome result =
                inventoryService.recordSale(sku, quantity);

        double amount = quantity * result.getSellingPrice();

        System.out.println("Sale recorded successfully!");
        System.out.printf("Sale amount: ₹%.2f%n", amount);
        System.out.println("Remaining stock: " + result.getUpdatedStock());
    }

    // LOW STOCK PRODUCTS
    private void showLowStockProducts() {

        List<Product> products = inventoryService.getLowStockProducts();

        if (products.isEmpty()) {
            System.out.println("No low-stock products.");
            return;
        }

        System.out.println("\n===== LOW STOCK PRODUCTS =====");

        for (Product p : products) {

            System.out.println(
                "SKU: " + p.getSku()
                + " | Product: " + p.getProductName()
                + " | Stock: " + p.getCurrentStock()
                + " | Reorder Level: " + p.getReorderLevel()
            );
        }
    }

    // REPORTS MENU
    private void showReportsMenu() throws SQLException {

        while (true) {

            System.out.println("\n===== REPORTS =====");
            System.out.println("1. Category-wise Stock Valuation");
            System.out.println("2. Fast-moving Items");
            System.out.println("3. Sales Report");
            System.out.println("4. Back to Main Menu");

            int choice = readInt("Enter choice: ");

            switch (choice) {

                case 1:
                    reportService.printCategoryWiseStockValuation();
                    break;

                case 2:
                    reportService.printFastMovingItems();
                    break;

                case 3:
                    reportService.printSalesReport();
                    break;

                case 4:
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    // EXPORT CSV
    private void exportInventoryCsv() throws SQLException, IOException {

        String fileName = "retail-inventory-" +
                LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
                ) + ".csv";

        System.out.print("Enter file path (press Enter for default): ");

        String path = scanner.nextLine().trim();

        if (path.isEmpty()) {
            path = fileName;
        }

        Path outputPath = Path.of(path).toAbsolutePath().normalize();

        int count = csvExportService.exportInventory(outputPath);

        System.out.println(count + " products exported successfully!");
        System.out.println("Saved at: " + outputPath);
    }

    // TAKE STRING INPUT
    private String readText(String message) {

        while (true) {

            System.out.print(message);
            String input = scanner.nextLine().trim();

            if (!input.isEmpty()) {
                return input;
            }

            System.out.println("Input cannot be empty!");
        }
    }

    // TAKE INTEGER INPUT
    private int readInt(String message) {

        while (true) {

            try {
                System.out.print(message);
                return Integer.parseInt(scanner.nextLine().trim());

            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer!");
            }
        }
    }

    // TAKE DECIMAL INPUT
    private double readDouble(String message) {

        while (true) {

            try {
                System.out.print(message);
                return Double.parseDouble(scanner.nextLine().trim());

            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number!");
            }
        }
    }
}
