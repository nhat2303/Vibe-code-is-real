package com.quanan;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.quanan.dao.Database;
import com.quanan.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;
import java.awt.Insets;
import java.util.Collections;

/** Điểm khởi chạy ứng dụng. */
public class Main {

    public static void main(String[] args) {
        // Báo lỗi không mong muốn bằng hộp thoại thay vì im lặng
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            e.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Đã xảy ra lỗi: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE));
        });

        // Giao diện sáng, màu nhấn cam
        FlatLaf.setGlobalExtraDefaults(Collections.singletonMap("@accentColor", "#FF7A1A"));
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 999);
        UIManager.put("Component.arc", 14);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 12);
        Font base = UIManager.getFont("defaultFont");
        if (base != null) {
            UIManager.put("defaultFont", base.deriveFont(14f));
        }

        // Tạo DB + bảng + dữ liệu mẫu nếu chạy lần đầu
        try {
            Database.init();
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(null, "Không thể khởi tạo cơ sở dữ liệu:\n" + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
