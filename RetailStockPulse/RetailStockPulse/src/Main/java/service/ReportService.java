
package service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.TreeMap;

import database.TransactionDAO;
import model.Product;
import model.SaleTransaction;

public class ReportService {

    private InventoryService inventoryService;
    private TransactionDAO transactionDAO;

    public ReportService(InventoryService inventoryService,
                         TransactionDAO transactionDAO) {

        this.inventoryService = inventoryService;
        this.transactionDAO = transactionDAO;
    }

    // CATEGORY-WISE STOCK VALUATION
    public void printCategoryWiseStockValuation() {

        List<Product> products = inventoryService.getAllProducts();

        // TreeMap automatically sorts categories by name
        Map<String, Double> categoryValues = new TreeMap<>();

        for (Product p : products) {

            double value = p.getCurrentStock() * p.getSellingPrice();

            double previousValue = 0;

            if (categoryValues.containsKey(p.getCategoryName())) {
                previousValue = categoryValues.get(p.getCategoryName());
            }

            categoryValues.put(p.getCategoryName(), previousValue + value);
        }

        System.out.println("\n===== CATEGORY-WISE STOCK VALUATION =====");

        if (categoryValues.isEmpty()) {
            System.out.println("No products available.");
            return;
        }

        double total = 0;

        for (String category : categoryValues.keySet()) {

            double value = categoryValues.get(category);

            System.out.printf("%-20s : ₹%.2f%n", category, value);

            total = total + value;
        }

        System.out.printf("%-20s : ₹%.2f%n", "TOTAL", total);

        System.out.println("Note: Stock value at selling price, not profit.");
    }

    // FAST-MOVING ITEMS (TOP 10)
    public void printFastMovingItems() throws SQLException {

        List<SaleTransaction> sales = transactionDAO.getAllSales();

        Map<String, Integer> quantitySold = new HashMap<>();

        // Calculate total quantity sold for each SKU
        for (SaleTransaction sale : sales) {

            String sku = sale.getSku();
            int quantity = sale.getQuantity();

            int previousQuantity = 0;

            if (quantitySold.containsKey(sku)) {
                previousQuantity = quantitySold.get(sku);
            }

            quantitySold.put(sku, previousQuantity + quantity);
        }

        System.out.println("\n===== FAST-MOVING ITEMS =====");

        if (quantitySold.isEmpty()) {
            System.out.println("No sales recorded yet.");
            return;
        }

        Map<String, Product> products = InventoryService.getProductsBySku();

        // Convert map entries into a list for sorting
        List<Map.Entry<String, Integer>> items =
                new ArrayList<>(quantitySold.entrySet());

        // Sort by quantity sold (highest first)
        items.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        // Display top 10 products
        for (int i = 0; i < items.size() && i < 10; i++) {

            String sku = items.get(i).getKey();
            int quantity = items.get(i).getValue();

            Product product = products.get(sku);

            String name = "Unknown product";

            if (product != null) {
                name = product.getProductName();
            }

            System.out.printf(
                "%-12s %-22s Quantity sold: %d%n",
                sku, name, quantity
            );
        }
    }

    // SALES REPORT
    public void printSalesReport() throws SQLException {

        List<SaleTransaction> sales = transactionDAO.getAllSales();

        System.out.println("\n===== SALES REPORT =====");

        if (sales.isEmpty()) {
            System.out.println("No sales recorded yet.");
            return;
        }

        System.out.printf(
            "%-7s %-10s %-20s %8s %12s %12s %-12s%n",
            "Sale ID", "SKU", "Product", "Quantity",
            "Unit Price", "Amount", "Date"
        );

        System.out.println("-".repeat(95));

        double totalSales = 0;

        for (SaleTransaction sale : sales) {

            System.out.printf(
                "%-7d %-10s %-20s %8d %12.2f %12.2f %-12s%n",
                sale.getSaleId(),
                sale.getSku(),
                sale.getProductName(),
                sale.getQuantity(),
                sale.getSellingPrice(),
                sale.getTotalAmount(),
                sale.getSaleDate()
            );

            totalSales = totalSales + sale.getTotalAmount();
        }

        System.out.println("-".repeat(95));

        System.out.printf("TOTAL SALES AMOUNT: ₹%.2f%n", totalSales);
    }
}
