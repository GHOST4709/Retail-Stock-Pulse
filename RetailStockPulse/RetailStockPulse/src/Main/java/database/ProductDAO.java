
package database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import model.Category;
import model.Product;

public class ProductDAO {

    // GET ALL CATEGORIES
    public List<Category> getAllCategories() throws SQLException {

        List<Category> categories = new ArrayList<>();

        String sql = "SELECT * FROM category ORDER BY category_name";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Category category = new Category(
                    rs.getInt("category_id"),
                    rs.getString("category_name")
                );

                categories.add(category);
            }
        }

        return categories;
    }

    // ADD PRODUCT
    public void addProduct(Product product) throws SQLException {

        String sql = "INSERT INTO product " +
                     "(sku, product_name, category_id, selling_price, current_stock, reorder_level) " +
                     "VALUES (?, ?, ?, ?, 0, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, product.getSku());
            ps.setString(2, product.getProductName());
            ps.setInt(3, product.getCategoryId());
            ps.setDouble(4, product.getSellingPrice());
            ps.setInt(5, product.getReorderLevel());

            ps.executeUpdate();
        }
    }

    // GET ALL PRODUCTS
    public List<Product> getAllProducts() throws SQLException {

        List<Product> products = new ArrayList<>();

        String sql = "SELECT * FROM product p " +
                     "JOIN category c ON p.category_id = c.category_id " +
                     "ORDER BY p.sku";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Product product = new Product(
                    rs.getString("sku"),
                    rs.getString("product_name"),
                    rs.getInt("category_id"),
                    rs.getString("category_name"),
                    rs.getDouble("selling_price"),
                    rs.getInt("current_stock"),
                    rs.getInt("reorder_level")
                );

                products.add(product);
            }
        }

        return products;
    }
}
