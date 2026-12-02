package com.quanan.dao;

import com.quanan.model.Order;
import com.quanan.model.OrderItem;
import com.quanan.model.TopProduct;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Truy cập bảng orders / order_items và các truy vấn thống kê. */
public class OrderDao {
    /** created_at lưu dạng chuỗi yyyy-MM-dd HH:mm:ss (giờ địa phương) để lọc theo ngày bằng substr(). */
    private static final DateTimeFormatter DB_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Lưu đơn + các dòng món trong một transaction. Trả về id đơn mới. */
    public long insert(Order o, List<OrderItem> items) {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                String sqlOrder = "INSERT INTO orders(customer_name, phone, address, created_at, total) "
                        + "VALUES(?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(sqlOrder)) {
                    ps.setString(1, o.getCustomerName());
                    ps.setString(2, o.getPhone());
                    ps.setString(3, o.getAddress());
                    ps.setString(4, o.getCreatedAt().format(DB_FMT));
                    ps.setLong(5, o.getTotal());
                    ps.executeUpdate();
                }
                long id;
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                    rs.next();
                    id = rs.getLong(1);
                }
                String sqlItem = "INSERT INTO order_items(order_id, product_id, product_name, quantity, "
                        + "unit_price, subtotal) VALUES(?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(sqlItem)) {
                    for (OrderItem it : items) {
                        ps.setLong(1, id);
                        ps.setInt(2, it.getProductId());
                        ps.setString(3, it.getProductName());
                        ps.setInt(4, it.getQuantity());
                        ps.setLong(5, it.getUnitPrice());
                        ps.setLong(6, it.getSubtotal());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
                o.setId(id);
                for (OrderItem it : items) {
                    it.setOrderId(id);
                }
                return id;
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không lưu được đơn hàng", e);
        }
    }

    /** Đơn hàng trong khoảng ngày [from, to], mới nhất trước. */
    public List<Order> findOrders(LocalDate from, LocalDate to) {
        String sql = "SELECT id, customer_name, phone, address, created_at, total FROM orders "
                + "WHERE substr(created_at, 1, 10) BETWEEN ? AND ? ORDER BY created_at DESC, id DESC";
        List<Order> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order o = new Order();
                    o.setId(rs.getLong("id"));
                    o.setCustomerName(rs.getString("customer_name"));
                    o.setPhone(rs.getString("phone"));
                    o.setAddress(rs.getString("address"));
                    o.setCreatedAt(LocalDateTime.parse(rs.getString("created_at"), DB_FMT));
                    o.setTotal(rs.getLong("total"));
                    list.add(o);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được lịch sử đơn hàng", e);
        }
    }

    public List<OrderItem> findItems(long orderId) {
        String sql = "SELECT id, order_id, product_id, product_name, quantity, unit_price, subtotal "
                + "FROM order_items WHERE order_id = ? ORDER BY id";
        List<OrderItem> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem it = new OrderItem();
                    it.setId(rs.getLong("id"));
                    it.setOrderId(rs.getLong("order_id"));
                    it.setProductId(rs.getInt("product_id"));
                    it.setProductName(rs.getString("product_name"));
                    it.setQuantity(rs.getInt("quantity"));
                    it.setUnitPrice(rs.getLong("unit_price"));
                    it.setSubtotal(rs.getLong("subtotal"));
                    list.add(it);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được chi tiết đơn hàng", e);
        }
    }

    // ---------------- Thống kê ----------------

    public long countOrders() {
        return scalar("SELECT COUNT(*) FROM orders", null);
    }

    public long totalRevenue() {
        return scalar("SELECT COALESCE(SUM(total), 0) FROM orders", null);
    }

    public long revenueOn(LocalDate day) {
        return scalar("SELECT COALESCE(SUM(total), 0) FROM orders WHERE substr(created_at, 1, 10) = ?",
                day.toString());
    }

    /** Món bán chạy nhất (theo số lượng, toàn bộ thời gian). Null nếu chưa có đơn. */
    public TopProduct bestSeller() {
        List<TopProduct> list = queryTop("SELECT product_name, SUM(quantity) AS q FROM order_items "
                + "GROUP BY product_name ORDER BY q DESC, product_name LIMIT 1", null, null, 0);
        return list.isEmpty() ? null : list.get(0);
    }

    /** Doanh thu theo ngày: khóa yyyy-MM-dd. Ngày không có đơn sẽ không xuất hiện trong map. */
    public Map<String, Long> revenueByDay(LocalDate from, LocalDate to) {
        return revenueGrouped(
                "SELECT substr(created_at, 1, 10) AS k, SUM(total) FROM orders "
                        + "WHERE substr(created_at, 1, 10) BETWEEN ? AND ? GROUP BY k ORDER BY k",
                from.toString(), to.toString());
    }

    /** Doanh thu theo tháng: khóa yyyy-MM. */
    public Map<String, Long> revenueByMonth(LocalDate from, LocalDate to) {
        return revenueGrouped(
                "SELECT substr(created_at, 1, 7) AS k, SUM(total) FROM orders "
                        + "WHERE substr(created_at, 1, 7) BETWEEN ? AND ? GROUP BY k ORDER BY k",
                from.toString().substring(0, 7), to.toString().substring(0, 7));
    }

    /** Top món bán chạy trong khoảng ngày. */
    public List<TopProduct> topProducts(LocalDate from, LocalDate to, int limit) {
        return queryTop("SELECT i.product_name, SUM(i.quantity) AS q FROM order_items i "
                        + "JOIN orders o ON o.id = i.order_id "
                        + "WHERE substr(o.created_at, 1, 10) BETWEEN ? AND ? "
                        + "GROUP BY i.product_name ORDER BY q DESC, i.product_name LIMIT ?",
                from.toString(), to.toString(), limit);
    }

    // ---------------- hàm phụ ----------------

    private long scalar(String sql, String param) {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) {
                ps.setString(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được số liệu thống kê", e);
        }
    }

    private Map<String, Long> revenueGrouped(String sql, String a, String b) {
        Map<String, Long> map = new LinkedHashMap<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a);
            ps.setString(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString(1), rs.getLong(2));
                }
            }
            return map;
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được doanh thu", e);
        }
    }

    /** a, b là tham số ngày (có thể null); limit > 0 thì gắn thêm làm tham số cuối. */
    private List<TopProduct> queryTop(String sql, String a, String b, int limit) {
        List<TopProduct> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            int idx = 1;
            if (a != null) {
                ps.setString(idx++, a);
                ps.setString(idx++, b);
            }
            if (limit > 0) {
                ps.setInt(idx, limit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new TopProduct(rs.getString(1), rs.getLong(2)));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được món bán chạy", e);
        }
    }
}
