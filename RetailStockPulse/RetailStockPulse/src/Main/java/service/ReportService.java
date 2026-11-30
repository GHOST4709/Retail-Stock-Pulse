package service;

import java.sql.SQLException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import database.TransactionDAO;
import model.Product;
import model.SaleTransaction;

public class ReportService {
    private final InventoryService inventoryService;
    private final TransactionDAO transactionDAO;

    public ReportService(InventoryService inventoryService, TransactionDAO transactionDAO) {
        this.inventoryService = inventoryService;
        this.transactionDAO = transactionDAO;
    }

    public void printCategoryWiseStockValuation() {
        List<Product> products = inventoryService.getAllProducts();
        Map<String, Double> valueByCategory = new HashMap<>();

        for (Product product : products) {
            double productValue = product.getCurrentStock() * product.getSellingPrice();
            valueByCategory.merge(product.getCategoryName(), productValue, Double::sum);
        }

        System.out.println("\n===== CATEGORY-WISE STOCK VALUATION =====");
        if (valueByCategory.isEmpty()) {
            System.out.println("No products available.");
            return;
        }

        valueByCategory.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> System.out.printf("%-20s : ₹%.2f%n",
                        entry.getKey(), entry.getValue()));

        double grandTotal = valueByCategory.values().stream()
                .mapToDouble(Double::doubleValue).sum();
        System.out.printf("%-20s : ₹%.2f%n", "TOTAL", grandTotal);
        System.out.println("Note: This is stock value at selling price, not profit.");
    }

    public void printFastMovingItems() throws SQLException {
        List<SaleTransaction> sales = transactionDAO.getAllSales();
        Map<String, Integer> quantitySoldBySku = new HashMap<>();

        // Combine all sale rows for the same SKU.
        sales.forEach(sale -> quantitySoldBySku.merge(
                sale.getSku(), sale.getQuantity(), Integer::sum));

        System.out.println("\n===== FAST-MOVING ITEMS =====");
        if (quantitySoldBySku.isEmpty()) {
            System.out.println("No sales have been recorded yet.");
            return;
        }

        Map<String, Product> products = InventoryService.getProductsBySku();
        quantitySoldBySku.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(10)
                .forEach(entry -> {
                    Product product = products.get(entry.getKey());
                    String productName = product == null ? "Unknown product" : product.getProductName();
                    System.out.printf("%-12s %-22s Quantity sold: %d%n",
                            entry.getKey(), productName, entry.getValue());
                });
    }

    public void printSalesReport() throws SQLException {
        List<SaleTransaction> sales = transactionDAO.getAllSales();
        System.out.println("\n===== SALES REPORT =====");
        if (sales.isEmpty()) {
            System.out.println("No sales have been recorded yet.");
            return;
        }

        System.out.printf("%-7s %-10s %-20s %8s %12s %12s %-12s%n",
                "Sale ID", "SKU", "Product", "Quantity", "Unit Price", "Amount", "Date");
        System.out.println("-".repeat(95));

        sales.forEach(sale -> System.out.printf("%-7d %-10s %-20s %8d %12.2f %12.2f %-12s%n",
                sale.getSaleId(), sale.getSku(), sale.getProductName(), sale.getQuantity(),
                sale.getSellingPrice(), sale.getTotalAmount(), sale.getSaleDate()));

        double totalSales = sales.stream().mapToDouble(SaleTransaction::getTotalAmount).sum();
        System.out.println("-".repeat(95));
        System.out.printf("TOTAL SALES AMOUNT: ₹%.2f%n", totalSales);
    }
}
