package service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import database.ProductDAO;
import database.TransactionDAO;
import exception.InsufficientStockException;
import exception.ProductNotFoundException;
import model.Category;
import model.Product;
import model.PurchaseReceipt;
import model.SaleTransaction;

public class InventoryService {
    private final ProductDAO productDAO;
    private final TransactionDAO transactionDAO;

    // SKU is the key; the corresponding Product object is the value.
    private static final Map<String, Product> productsBySku = new HashMap<>();

    public InventoryService() throws SQLException {
        this(new ProductDAO(), new TransactionDAO());
    }

    public InventoryService(ProductDAO productDAO, TransactionDAO transactionDAO) throws SQLException {
        this.productDAO = productDAO;
        this.transactionDAO = transactionDAO;
        refreshProducts();
    }

    private void refreshProducts() throws SQLException {
        productsBySku.clear();
        for (Product product : productDAO.getAllProducts()) {
            productsBySku.put(product.getSku(), product);
        }
    }

    public List<Category> getAllCategories() throws SQLException {
        return productDAO.getAllCategories();
    }

    public void addProduct(String sku, String name, int categoryId, String categoryName, double sellingPrice, int reorderLevel)
            throws SQLException {
        validateText(sku, "SKU");
        validateText(name, "Product name");
        if (sellingPrice <= 0) {
            throw new IllegalArgumentException("Selling price must be greater than zero.");
        }
        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative.");
        }
        if (productsBySku.containsKey(sku)) {
            throw new IllegalArgumentException("A product with this SKU already exists.");
        }

        Product product = new Product(sku, name, categoryId, categoryName,
                sellingPrice, 0, reorderLevel);
        productDAO.addProduct(product);
        productsBySku.put(sku, product);
    }

    public List<Product> getAllProducts() {
        return productsBySku.values().stream()
                .sorted(Comparator.comparing(Product::getSku))
                .toList();
    }

    public Product getProductBySku(String sku) throws ProductNotFoundException {
        Product product = productsBySku.get(sku);
        if (product == null) {
            throw new ProductNotFoundException(sku);
        }
        return product;
    }

    public int recordPurchase(String sku, int quantity)
            throws SQLException, ProductNotFoundException {
        validateQuantity(quantity);
        Product product = getProductBySku(sku);
        PurchaseReceipt receipt = new PurchaseReceipt(sku, quantity, LocalDate.now());
        int updatedStock = transactionDAO.recordPurchase(receipt);
        product.setCurrentStock(updatedStock);
        return updatedStock;
    }

    public TransactionDAO.SaleOutcome recordSale(String sku, int quantity)
            throws SQLException, ProductNotFoundException, InsufficientStockException {
        validateQuantity(quantity);
        Product product = getProductBySku(sku);

        // Quick check against the in-memory HashMap. The DAO checks again in the database
        // inside a transaction, so a second application session cannot oversell stock.
        if (quantity > product.getCurrentStock()) {
            throw new InsufficientStockException(product.getCurrentStock(), quantity);
        }

        SaleTransaction sale = new SaleTransaction(sku, product.getProductName(),
                quantity, product.getSellingPrice(), LocalDate.now());
        TransactionDAO.SaleOutcome outcome = transactionDAO.recordSale(sale);
        product.setCurrentStock(outcome.getUpdatedStock());
        product.setSellingPrice(outcome.getSellingPrice());
        return outcome;
    }

    public List<Product> getLowStockProducts() {
        return productsBySku.values().stream()
                .filter(product -> product.getCurrentStock() <= product.getReorderLevel())
                .sorted(Comparator.comparing(Product::getSku))
                .toList();
    }

    public static Map<String, Product> getProductsBySku() {
        return new HashMap<>(productsBySku);
    }

    private static void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
    }

    private static void validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
    }
}
