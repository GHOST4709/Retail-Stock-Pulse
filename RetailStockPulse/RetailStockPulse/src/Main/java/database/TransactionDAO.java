
package database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import exception.InsufficientStockException;
import exception.ProductNotFoundException;
import model.PurchaseReceipt;
import model.SaleTransaction;

public class TransactionDAO {

    // RECORD PURCHASE
    public int recordPurchase(PurchaseReceipt receipt)
            throws SQLException, ProductNotFoundException {

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                String sql = "SELECT current_stock FROM product WHERE sku = ? FOR UPDATE";

                PreparedStatement ps = con.prepareStatement(sql);
                ps.setString(1, receipt.getSku());

                ResultSet rs = ps.executeQuery();

                if (!rs.next()) {
                    throw new ProductNotFoundException(receipt.getSku());
                }

                int stock = rs.getInt("current_stock");
                int newStock = stock + receipt.getQuantity();

                // Update stock
                sql = "UPDATE product SET current_stock = ? WHERE sku = ?";

                ps = con.prepareStatement(sql);
                ps.setInt(1, newStock);
                ps.setString(2, receipt.getSku());
                ps.executeUpdate();

                // Save purchase record
                sql = "INSERT INTO purchase_receipt (sku, quantity, purchase_date) VALUES (?, ?, ?)";

                ps = con.prepareStatement(sql);
                ps.setString(1, receipt.getSku());
                ps.setInt(2, receipt.getQuantity());
                ps.setDate(3, Date.valueOf(receipt.getPurchaseDate()));
                ps.executeUpdate();

                con.commit();

                return newStock;

            } catch (SQLException | ProductNotFoundException | RuntimeException e) {

                con.rollback();
                throw e;
            }
        }
    }

    // RECORD SALE
    public SaleOutcome recordSale(SaleTransaction sale)
            throws SQLException, ProductNotFoundException, InsufficientStockException {

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                String sql = "SELECT current_stock, selling_price FROM product WHERE sku = ? FOR UPDATE";

                PreparedStatement ps = con.prepareStatement(sql);
                ps.setString(1, sale.getSku());

                ResultSet rs = ps.executeQuery();

                if (!rs.next()) {
                    throw new ProductNotFoundException(sale.getSku());
                }

                int stock = rs.getInt("current_stock");
                double price = rs.getDouble("selling_price");

                // Check available stock
                if (sale.getQuantity() > stock) {
                    throw new InsufficientStockException(stock, sale.getQuantity());
                }

                int newStock = stock - sale.getQuantity();

                // Update stock
                sql = "UPDATE product SET current_stock = ? WHERE sku = ?";

                ps = con.prepareStatement(sql);
                ps.setInt(1, newStock);
                ps.setString(2, sale.getSku());
                ps.executeUpdate();

                // Save sale record
                sql = "INSERT INTO sale_transaction (sku, quantity, selling_price, sale_date) VALUES (?, ?, ?, ?)";

                ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

                ps.setString(1, sale.getSku());
                ps.setInt(2, sale.getQuantity());
                ps.setDouble(3, price);
                ps.setDate(4, Date.valueOf(sale.getSaleDate()));

                ps.executeUpdate();

                ResultSet keys = ps.getGeneratedKeys();

                if (keys.next()) {
                    sale.setSaleId(keys.getInt(1));
                }

                con.commit();

                return new SaleOutcome(newStock, price);

            } catch (SQLException | ProductNotFoundException |
                     InsufficientStockException | RuntimeException e) {

                con.rollback();
                throw e;
            }
        }
    }

    // GET ALL SALES
    public List<SaleTransaction> getAllSales() throws SQLException {

        List<SaleTransaction> sales = new ArrayList<>();

        String sql = "SELECT s.sale_id, s.sku, p.product_name, " +
                     "s.quantity, s.selling_price, s.sale_date " +
                     "FROM sale_transaction s " +
                     "JOIN product p ON s.sku = p.sku " +
                     "ORDER BY s.sale_date DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                SaleTransaction sale = new SaleTransaction(
                    rs.getString("sku"),
                    rs.getString("product_name"),
                    rs.getInt("quantity"),
                    rs.getDouble("selling_price"),
                    rs.getDate("sale_date").toLocalDate()
                );

                sale.setSaleId(rs.getInt("sale_id"));

                sales.add(sale);
            }
        }

        return sales;
    }

    // STORE SALE RESULT
    public static class SaleOutcome {

        private int updatedStock;
        private double sellingPrice;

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
