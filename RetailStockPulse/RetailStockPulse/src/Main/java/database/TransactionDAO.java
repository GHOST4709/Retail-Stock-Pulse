package database;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import exception.InsufficientStockException;
import exception.ProductNotFoundException;
import model.PurchaseReceipt;
import model.SaleTransaction;

public class TransactionDAO {

    /** Adds incoming stock and saves its receipt as one database transaction. */
    public int recordPurchase(PurchaseReceipt receipt)
            throws SQLException, ProductNotFoundException {
        String lockSql = "SELECT current_stock FROM product WHERE sku = ? FOR UPDATE";
        String updateSql = "UPDATE product SET current_stock = ? WHERE sku = ?";
        String insertSql = "INSERT INTO purchase_receipt (sku, quantity, purchase_date) VALUES (?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int currentStock;
                try (PreparedStatement lockStatement = connection.prepareStatement(lockSql)) {
                    lockStatement.setString(1, receipt.getSku());
                    try (ResultSet resultSet = lockStatement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new ProductNotFoundException(receipt.getSku());
                        }
                        currentStock = resultSet.getInt("current_stock");
                    }
                }

                int updatedStock = currentStock + receipt.getQuantity();
                try (PreparedStatement updateStatement = connection.prepareStatement(updateSql)) {
                    updateStatement.setInt(1, updatedStock);
                    updateStatement.setString(2, receipt.getSku());
                    updateStatement.executeUpdate();
                }

                try (PreparedStatement insertStatement = connection.prepareStatement(insertSql)) {
                    insertStatement.setString(1, receipt.getSku());
                    insertStatement.setInt(2, receipt.getQuantity());
                    insertStatement.setDate(3, Date.valueOf(receipt.getPurchaseDate()));
                    insertStatement.executeUpdate();
                }

                connection.commit();
                return updatedStock;
            } catch (SQLException | ProductNotFoundException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /**
     * Checks stock, decreases it and records the sale atomically.
     * The database price is used so the saved transaction reflects the actual product price.
     */
    public SaleOutcome recordSale(SaleTransaction sale)
            throws SQLException, ProductNotFoundException, InsufficientStockException {
        String lockSql = "SELECT current_stock, selling_price FROM product WHERE sku = ? FOR UPDATE";
        String updateSql = "UPDATE product SET current_stock = ? WHERE sku = ?";
        String insertSql = "INSERT INTO sale_transaction (sku, quantity, selling_price, sale_date) " +
                "VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int currentStock;
                double currentPrice;
                try (PreparedStatement lockStatement = connection.prepareStatement(lockSql)) {
                    lockStatement.setString(1, sale.getSku());
                    try (ResultSet resultSet = lockStatement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new ProductNotFoundException(sale.getSku());
                        }
                        currentStock = resultSet.getInt("current_stock");
                        currentPrice = resultSet.getDouble("selling_price");
                    }
                }

                if (sale.getQuantity() > currentStock) {
                    throw new InsufficientStockException(currentStock, sale.getQuantity());
                }

                int updatedStock = currentStock - sale.getQuantity();
                try (PreparedStatement updateStatement = connection.prepareStatement(updateSql)) {
                    updateStatement.setInt(1, updatedStock);
                    updateStatement.setString(2, sale.getSku());
                    updateStatement.executeUpdate();
                }

                try (PreparedStatement insertStatement = connection.prepareStatement(insertSql,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    insertStatement.setString(1, sale.getSku());
                    insertStatement.setInt(2, sale.getQuantity());
                    insertStatement.setDouble(3, currentPrice);
                    insertStatement.setDate(4, Date.valueOf(sale.getSaleDate()));
                    insertStatement.executeUpdate();

                    try (ResultSet keys = insertStatement.getGeneratedKeys()) {
                        if (keys.next()) {
                            sale.setSaleId(keys.getInt(1));
                        }
                    }
                }

                connection.commit();
                return new SaleOutcome(updatedStock, currentPrice);
            } catch (SQLException | ProductNotFoundException | InsufficientStockException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public List<SaleTransaction> getAllSales() throws SQLException {
        String sql = "SELECT s.sale_id, s.sku, p.product_name, s.quantity, " +
                "s.selling_price, s.sale_date " +
                "FROM sale_transaction s JOIN product p ON s.sku = p.sku " +
                "ORDER BY s.sale_date DESC, s.sale_id DESC";

        List<SaleTransaction> sales = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
            	SaleTransaction sale = new SaleTransaction(
                        resultSet.getString("sku"),
                        resultSet.getString("product_name"),
                        resultSet.getInt("quantity"),
                        resultSet.getDouble("selling_price"),
                        resultSet.getDate("sale_date").toLocalDate());
                sale.setSaleId(resultSet.getInt("sale_id"));
                sales.add(sale);
            }
        }
        return sales;
    }

    public static class SaleOutcome {
        private final int updatedStock;
        private final double sellingPrice;

        public SaleOutcome(int updatedStock, double sellingPrice) {
            this.updatedStock = updatedStock;
            this.sellingPrice = sellingPrice;
        }

        public int getUpdatedStock() {
            return updatedStock;
        }

        public double getSellingPrice() {
            return sellingPrice;
        }
    }
}
