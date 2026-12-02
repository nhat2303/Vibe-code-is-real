package com.quanan.util;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** Các hàm tiện ích dựng giao diện. */
public final class Ui {

    private Ui() {
    }

    /** Canh trái, và khóa chiều cao theo kích thước ưa thích (để BoxLayout không kéo giãn dọc). */
    public static <T extends JComponent> T fixH(T c) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    public static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.MUTED);
        l.setFont(Theme.font(Font.PLAIN, 12));
        return left(l);
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.TEXT);
        l.setFont(Theme.font(Font.BOLD, 16));
        return left(l);
    }

    public static Component gap(int h) {
        return Box.createVerticalStrut(h);
    }

    /** Kiểu bảng gọn: không kẻ lưới, hàng cao, chọn dòng màu cam nhạt. */
    public static void styleTable(JTable t) {
        t.setRowHeight(34);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setSelectionBackground(Theme.ACCENT_SOFT);
        t.setSelectionForeground(Theme.TEXT);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(Theme.font(Font.BOLD, 13));
    }

    public static void alignRight(JTable t, int... cols) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c : cols) {
            t.getColumnModel().getColumn(c).setCellRenderer(r);
        }
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.WARNING_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }
}
