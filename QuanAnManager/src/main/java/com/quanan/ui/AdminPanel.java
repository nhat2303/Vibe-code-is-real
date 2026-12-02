package com.quanan.ui;

import com.quanan.util.Theme;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;

/** Trang Quản lý gồm 2 tab: Tùy chỉnh và Thống kê. */
public class AdminPanel extends JPanel {
    private final CustomizePanel customize;
    private final DashboardPanel dashboard;
    private final JTabbedPane tabs = new JTabbedPane();

    public AdminPanel(Runnable onStoreChanged) {
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(8, 24, 16, 24));

        customize = new CustomizePanel(onStoreChanged);
        dashboard = new DashboardPanel();

        tabs.putClientProperty("JTabbedPane.tabType", "underlined");
        tabs.addTab("Tùy chỉnh", customize);
        tabs.addTab("Thống kê", dashboard);
        // Mở tab Thống kê thì nạp lại số liệu mới nhất
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() == dashboard) {
                dashboard.refresh();
            }
        });
        add(tabs, BorderLayout.CENTER);
    }

    /** Gọi mỗi khi vào Trang Quản lý. */
    public void refresh() {
        customize.reload();
        dashboard.refresh();
    }
}
