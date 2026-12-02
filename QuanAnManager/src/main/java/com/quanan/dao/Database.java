package com.quanan.dao;

import com.quanan.util.AppPaths;
import com.quanan.util.PasswordUtil;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Kết nối SQLite, tự tạo file DB + bảng + dữ liệu mẫu ở lần chạy đầu tiên. */
public final class Database {
    private static final String URL =
            "jdbc:sqlite:" + new File(AppPaths.dataDir(), "quanan.db").getAbsolutePath();

    /** Mật khẩu mặc định của Trang Quản lý (chỉ lưu dạng hash trong DB). */
    public static final String DEFAULT_PASSWORD = "admin123";

    private Database() {
    }

    /** Mỗi lần gọi mở một kết nối mới; nơi dùng đóng bằng try-with-resources. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void init() {
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS products ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "price INTEGER NOT NULL, "
                    + "image_path TEXT)");
            st.execute("CREATE TABLE IF NOT EXISTS orders ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "customer_name TEXT NOT NULL, "
                    + "phone TEXT NOT NULL, "
                    + "address TEXT NOT NULL, "
                    + "created_at TEXT NOT NULL, "
                    + "total INTEGER NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS order_items ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "order_id INTEGER NOT NULL, "
                    + "product_id INTEGER, "
                    + "product_name TEXT NOT NULL, "
                    + "quantity INTEGER NOT NULL, "
                    + "unit_price INTEGER NOT NULL, "
                    + "subtotal INTEGER NOT NULL, "
                    + "FOREIGN KEY(order_id) REFERENCES orders(id) ON DELETE CASCADE)");
            st.execute("CREATE TABLE IF NOT EXISTS settings ("
                    + "key TEXT PRIMARY KEY, "
                    + "value TEXT)");
        } catch (SQLException e) {
            throw new DataAccessException("Không tạo được bảng dữ liệu", e);
        }
        seedSettings();
        seedProducts();
    }

    private static void seedSettings() {
        SettingsDao s = new SettingsDao();
        if (s.get(SettingsDao.PASSWORD_HASH, null) == null) {
            s.set(SettingsDao.PASSWORD_HASH, PasswordUtil.hash(DEFAULT_PASSWORD));
        }
        if (s.get(SettingsDao.STORE_NAME, null) == null) {
            s.set(SettingsDao.STORE_NAME, "Quán Ăn Ngon");
        }
        if (s.get(SettingsDao.QR_IMAGE_PATH, null) == null) {
            s.set(SettingsDao.QR_IMAGE_PATH, "");
        }
    }

    /** Thêm vài món mẫu nếu bảng products còn trống. */
    private static void seedProducts() {
        try (Connection c = getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Không kiểm tra được dữ liệu mẫu", e);
        }

        String[][] samples = {
                {"Phở bò", "45000"},
                {"Bún chả", "40000"},
                {"Cơm tấm sườn", "42000"},
                {"Bánh mì thịt", "25000"},
                {"Gỏi cuốn", "30000"},
                {"Trà đào", "28000"},
                {"Cà phê sữa", "25000"},
                {"Nước cam ép", "30000"}
        };
        String sql = "INSERT INTO products(name, price, image_path) VALUES(?, ?, NULL)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] s : samples) {
                ps.setString(1, s[0]);
                ps.setLong(2, Long.parseLong(s[1]));
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new DataAccessException("Không thêm được món mẫu", e);
        }
    }
}
