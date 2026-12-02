package com.quanan.ui;

import com.quanan.util.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Nút bấm bo tròn hoàn toàn, có hiệu ứng đổi màu khi rê chuột (hover). */
public class AppButton extends JButton {

    public enum Style { PRIMARY, SECONDARY, DANGER, GHOST }

    private Style style;
    private boolean hover;

    public AppButton(String text, Style style) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.font(Font.BOLD, 14));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
        setStyle(style);
    }

    /** Nút vuông nhỏ (dấu + / -) dùng trên thẻ món ăn. */
    public static AppButton small(String text, Style style) {
        AppButton b = new AppButton(text, style);
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setFont(Theme.font(Font.BOLD, 18));
        b.setPreferredSize(new Dimension(36, 36));
        return b;
    }

    public void setStyle(Style style) {
        this.style = style;
        switch (style) {
            case PRIMARY, DANGER -> setForeground(Color.WHITE);
            default -> setForeground(Theme.TEXT);
        }
        repaint();
    }

    private Color background() {
        if (!isEnabled()) {
            return Theme.SOFT;
        }
        switch (style) {
            case PRIMARY:
                return hover ? Theme.ACCENT_HOVER : Theme.ACCENT;
            case DANGER:
                return hover ? Theme.DANGER_HOVER : Theme.DANGER;
            case SECONDARY:
                return hover ? Theme.SOFT_HOVER : Theme.SOFT;
            default: // GHOST: trong suốt, chỉ hiện nền khi hover
                return hover ? Theme.SOFT_HOVER : null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Color bg = background();
        if (bg != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
        }
        super.paintComponent(g); // vẽ chữ
    }
}
