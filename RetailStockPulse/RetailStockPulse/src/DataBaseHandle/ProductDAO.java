package DataBaseHandle;


import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import BluePrints.Category;
import BluePrints.Product;

public class ProductDAO {

    public List<java.util.Locale.Category> getAllCategories() throws SQLException {
        String sql = "SELECT category_id, category_name FROM category ORDER BY category_name";
        List<Category> categories = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                categories.add(new Category(
                        resultSet.getInt("category_id"),
                        resultSet.getString("category_name")));
            }
        }
        return categories;
    }

    public void addProduct(Product product) throws SQLException {
        String sql = "INSERT INTO product " +
                "(sku, product_name, category_id, selling_price, current_stock, reorder_level) " +
                "VALUES (?, ?, ?, ?, 0, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.getSku());
            statement.setString(2, product.getProductName());
            statement.setInt(3, product.getCategoryId());
            statement.setDouble(4, product.getSellingPrice());
            statement.setInt(5, product.getReorderLevel());
            statement.executeUpdate();
        }
    }

    public List<Product> getAllProducts() throws SQLException {
        String sql = "SELECT p.sku, p.product_name, p.category_id, c.category_name, " +
                "p.selling_price, p.current_stock, p.reorder_level " +
                "FROM product p JOIN category c ON p.category_id = c.category_id " +
                "ORDER BY p.sku";

        List<Product> products = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                products.add(new Product(
                        resultSet.getString("sku"),
                        resultSet.getString("product_name"),
                        resultSet.getInt("category_id"),
                        resultSet.getString("category_name"),
                        resultSet.getDouble("selling_price"),
                        resultSet.getInt("current_stock"),
                        resultSet.getInt("reorder_level")));
            }
        }
        return products;
    }
}
