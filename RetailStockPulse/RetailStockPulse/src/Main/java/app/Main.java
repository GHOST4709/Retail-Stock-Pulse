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
    private final Scanner scanner;
    private final InventoryService inventoryService;
    private final ReportService reportService;
    private final InventoryCsvExportService csvExportService;

    private Main(Scanner scanner, InventoryService inventoryService) {
        this.scanner = scanner;
        this.inventoryService = inventoryService;
        this.reportService = new ReportService(inventoryService, new TransactionDAO());
        this.csvExportService = new InventoryCsvExportService(new ProductDAO());
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            InventoryService inventoryService = new InventoryService();
            Main application = new Main(scanner, inventoryService);
            application.run();
        } catch (SQLException exception) {
            System.out.println("Database startup failed: " + exception.getMessage());
            System.out.println("The default database is local H2. For MySQL, set DB_URL, DB_USER, and DB_PASSWORD, then run database/schema-mysql.sql.");
        }
    }

    private void run() {
        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = readInt("Enter your choice: ");

            try {
                switch (choice) {
                    case 1 -> addProduct();
                    case 2 -> viewAllProducts();
                    case 3 -> recordPurchaseReceipt();
                    case 4 -> recordSale();
                    case 5 -> showLowStockProducts();
                    case 6 -> showReportsMenu();
                    case 7 -> exportInventoryCsv();
                    case 8 -> {
                        running = false;
                        System.out.println("Thank you for using Retail Stock Pulse.");
                    }
                    default -> System.out.println("Invalid choice. Please enter a number from 1 to 8.");
                }
            } catch (ProductNotFoundException | InsufficientStockException exception) {
                System.out.println("Operation failed: " + exception.getMessage());
            } catch (SQLException exception) {
                System.out.println("Database error: " + exception.getMessage());
            } catch (FileAlreadyExistsException exception) {
                System.out.println("That CSV file already exists. Choose a different path: "
                        + exception.getFile());
            } catch (IOException exception) {
                System.out.println("CSV export failed: " + exception.getMessage());
            } catch (IllegalArgumentException exception) {
                System.out.println("Invalid input: " + exception.getMessage());
            }

            if (running) {
                System.out.println();
            }
        }
    }

    private void printMainMenu() {
        System.out.println("===== RETAIL STOCK PULSE =====");
        System.out.println("1. Add product");
        System.out.println("2. View all products");
        System.out.println("3. Record purchase receipt");
        System.out.println("4. Record sale");
        System.out.println("5. Low-stock products");
        System.out.println("6. Reports");
        System.out.println("7. Export inventory to CSV");
        System.out.println("8. Exit");
    }

    private void exportInventoryCsv() throws SQLException, IOException {
        System.out.println("\n===== EXPORT INVENTORY TO CSV =====");
        String defaultFileName = "retail-inventory-" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")) + ".csv";
        System.out.printf("Enter file path, or press Enter for %s: ", defaultFileName);
        String enteredPath = scanner.nextLine().trim();
        Path outputPath = Path.of(enteredPath.isEmpty() ? defaultFileName : enteredPath)
                .toAbsolutePath()
                .normalize();

        int exportedProducts = csvExportService.exportInventory(outputPath);
        System.out.printf("Exported %d products to %s%n", exportedProducts, outputPath);
    }

    private void addProduct() throws SQLException {
        System.out.println("\n===== ADD PRODUCT =====");
        List<Category> categories = inventoryService.getAllCategories();
        if (categories.isEmpty()) {
            System.out.println("No categories found. Add categories to the database and try again.");
            return;
        }

        System.out.println("Available categories:");
        categories.forEach(category -> System.out.printf("%d. %s%n",
                category.getCategoryId(), category.getCategoryName()));

        String sku = readText("Enter SKU: ");
        String productName = readText("Enter product name: ");
        int categoryId = readInt("Enter category ID: ");
        Category selectedCategory = categories.stream()
                .filter(category -> category.getCategoryId() == categoryId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Please enter an ID from the category list."));
        double sellingPrice = readDouble("Enter selling price: ");
        int reorderLevel = readInt("Enter reorder level: ");

        inventoryService.addProduct(sku, productName, categoryId,
                selectedCategory.getCategoryName(), sellingPrice, reorderLevel);
        System.out.println("Product added successfully. Initial stock is 0.");
        System.out.println("Use option 3 to record the first purchase and add stock.");
    }

    private void viewAllProducts() {
        System.out.println("\n===== ALL PRODUCTS =====");
        List<Product> products = inventoryService.getAllProducts();
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.printf("%-12s %-22s %-15s %12s %10s %14s%n",
                "SKU", "Product", "Category", "Price", "Stock", "Reorder Level");
        System.out.println("-".repeat(91));
        products.forEach(product -> System.out.printf("%-12s %-22s %-15s %12.2f %10d %14d%n",
                product.getSku(), product.getProductName(), product.getCategoryName(),
                product.getSellingPrice(), product.getCurrentStock(), product.getReorderLevel()));
    }

    private void recordPurchaseReceipt() throws SQLException, ProductNotFoundException {
        System.out.println("\n===== RECORD PURCHASE RECEIPT =====");
        String sku = readText("Enter product SKU: ");
        int quantity = readInt("Enter received quantity: ");
        int updatedStock = inventoryService.recordPurchase(sku, quantity);
        System.out.println("Purchase receipt recorded successfully.");
        System.out.println("Updated stock: " + updatedStock);
    }

    private void recordSale() throws SQLException, ProductNotFoundException, InsufficientStockException {
        System.out.println("\n===== RECORD SALE =====");
        String sku = readText("Enter product SKU: ");
        int quantity = readInt("Enter sale quantity: ");
        TransactionDAO.SaleOutcome outcome = inventoryService.recordSale(sku, quantity);
        double totalAmount = quantity * outcome.getSellingPrice();
        System.out.println("Sale recorded successfully.");
        System.out.printf("Sale amount: ₹%.2f%n", totalAmount);
        System.out.println("Remaining stock: " + outcome.getUpdatedStock());
    }

    private void showLowStockProducts() {
        System.out.println("\n===== LOW-STOCK PRODUCTS =====");
        List<Product> lowStockProducts = inventoryService.getLowStockProducts();
        if (lowStockProducts.isEmpty()) {
            System.out.println("No low-stock products.");
            return;
        }

        System.out.printf("%-12s %-22s %12s %15s%n",
                "SKU", "Product", "Current Stock", "Reorder Level");
        System.out.println("-".repeat(65));
        lowStockProducts.forEach(product -> System.out.printf("%-12s %-22s %12d %15d%n",
                product.getSku(), product.getProductName(),
                product.getCurrentStock(), product.getReorderLevel()));
    }

    private void showReportsMenu() throws SQLException {
        boolean reportsOpen = true;
        while (reportsOpen) {
            System.out.println("\n===== REPORTS =====");
            System.out.println("1. Category-wise stock valuation");
            System.out.println("2. Fast-moving items");
            System.out.println("3. Sales report");
            System.out.println("4. Back to main menu");
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1 -> reportService.printCategoryWiseStockValuation();
                case 2 -> reportService.printFastMovingItems();
                case 3 -> reportService.printSalesReport();
                case 4 -> reportsOpen = false;
                default -> System.out.println("Invalid report choice.");
            }
        }
    }

    private String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException exception) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
