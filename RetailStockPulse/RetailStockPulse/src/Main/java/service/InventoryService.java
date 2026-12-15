
package service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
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

    private ProductDAO productDAO;
    private TransactionDAO transactionDAO;

    // Store products using SKU as the key
    private static Map<String, Product> productsBySku = new HashMap<>();

    public InventoryService() throws SQLException {
        this(new ProductDAO(), new TransactionDAO());
    }

    public InventoryService(ProductDAO productDAO, TransactionDAO transactionDAO)
            throws SQLException {

        this.productDAO = productDAO;
        this.transactionDAO = transactionDAO;

        refreshProducts();
    }

    // LOAD PRODUCTS FROM DATABASE
    private void refreshProducts() throws SQLException {

        productsBySku.clear();

        List<Product> products = productDAO.getAllProducts();

        for (Product p : products) {
            productsBySku.put(p.getSku(), p);
        }
    }

    // GET ALL CATEGORIES
    public List<Category> getAllCategories() throws SQLException {
        return productDAO.getAllCategories();
    }

    // ADD NEW PRODUCT
    public void addProduct(String sku, String name, int categoryId,
            String categoryName, double sellingPrice, int reorderLevel)
            throws SQLException {

        if (sku == null || sku.trim().isEmpty()) {
            throw new IllegalArgumentException("SKU cannot be empty.");
        }

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }

        if (sellingPrice <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }

        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative.");
        }

        if (productsBySku.containsKey(sku)) {
            throw new IllegalArgumentException("Product already exists.");
        }

        Product product = new Product(
            sku, name, categoryId, categoryName,
            sellingPrice, 0, reorderLevel
        );

        productDAO.addProduct(product);

        productsBySku.put(sku, product);
    }

    // GET ALL PRODUCTS
    public List<Product> getAllProducts() {

        List<Product> products = new ArrayList<>();

        for (Product p : productsBySku.values()) {
            products.add(p);
        }

        products.sort(Comparator.comparing(p -> p.getSku()));

        return products;
    }

    // FIND PRODUCT USING SKU
    public Product getProductBySku(String sku)
            throws ProductNotFoundException {

        Product product = productsBySku.get(sku);

        if (product == null) {
            throw new ProductNotFoundException(sku);
        }

        return product;
    }

    // RECORD PURCHASE
    public int recordPurchase(String sku, int quantity)
            throws SQLException, ProductNotFoundException {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        Product product = getProductBySku(sku);

        PurchaseReceipt receipt = new PurchaseReceipt(
            sku, quantity, LocalDate.now()
        );

        int updatedStock = transactionDAO.recordPurchase(receipt);

        product.setCurrentStock(updatedStock);

        return updatedStock;
    }

    // RECORD SALE
    public TransactionDAO.SaleOutcome recordSale(String sku, int quantity)
            throws SQLException, ProductNotFoundException,
            InsufficientStockException {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        Product product = getProductBySku(sku);

        // Check available stock
        if (quantity > product.getCurrentStock()) {
            throw new InsufficientStockException(
                product.getCurrentStock(), quantity
            );
        }

        SaleTransaction sale = new SaleTransaction(
            sku,
            product.getProductName(),
            quantity,
            product.getSellingPrice(),
            LocalDate.now()
        );

        TransactionDAO.SaleOutcome result =
                transactionDAO.recordSale(sale);

        product.setCurrentStock(result.getUpdatedStock());
        product.setSellingPrice(result.getSellingPrice());

        return result;
    }

    // GET LOW STOCK PRODUCTS
    public List<Product> getLowStockProducts() {

        List<Product> lowStock = new ArrayList<>();

        for (Product p : productsBySku.values()) {

            if (p.getCurrentStock() <= p.getReorderLevel()) {
                lowStock.add(p);
            }
        }

        lowStock.sort(Comparator.comparing(p -> p.getSku()));

        return lowStock;
    }

    // GET PRODUCTS MAP
    public static Map<String, Product> getProductsBySku() {
        return new HashMap<>(productsBySku);
    }
}
