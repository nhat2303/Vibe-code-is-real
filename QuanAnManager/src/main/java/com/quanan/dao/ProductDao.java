package com.quanan.dao;

import com.quanan.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Truy cập bảng products. Thêm món chỉ cần insert, giao diện sẽ tự nạp lại danh sách. */
public class ProductDao {

    public List<Product> findAll() {
        String sql = "SELECT id, name, price, image_path FROM products ORDER BY id";
        List<Product> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Product(rs.getInt("id"), rs.getString("name"),
                        rs.getLong("price"), rs.getString("image_path")));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được danh sách món ăn", e);
        }
    }

    public void insert(Product p) {
        String sql = "INSERT INTO products(name, price, image_path) VALUES(?, ?, ?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setLong(2, p.getPrice());
            ps.setString(3, p.getImagePath());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không thêm được món ăn", e);
        }
    }

    public void update(Product p) {
        String sql = "UPDATE products SET name = ?, price = ?, image_path = ? WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setLong(2, p.getPrice());
            ps.setString(3, p.getImagePath());
            ps.setInt(4, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không sửa được món ăn", e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không xóa được món ăn", e);
        }
    }
}
