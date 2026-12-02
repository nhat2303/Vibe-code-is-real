package com.quanan.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Bảng settings(key, value): mật khẩu hash, ảnh QR, tên cửa hàng. */
public class SettingsDao {
    public static final String STORE_NAME = "store_name";
    public static final String QR_IMAGE_PATH = "qr_image_path";
    public static final String PASSWORD_HASH = "admin_password_hash";

    public String get(String key, String defaultValue) {
        String sql = "SELECT value FROM settings WHERE key = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String v = rs.getString(1);
                    return v == null ? defaultValue : v;
                }
            }
            return defaultValue;
        } catch (SQLException e) {
            throw new DataAccessException("Không đọc được cấu hình: " + key, e);
        }
    }

    public void set(String key, String value) {
        String sql = "INSERT INTO settings(key, value) VALUES(?, ?) "
                + "ON CONFLICT(key) DO UPDATE SET value = excluded.value";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Không lưu được cấu hình: " + key, e);
        }
    }
}
