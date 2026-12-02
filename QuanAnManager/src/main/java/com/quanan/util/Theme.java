package com.quanan.util;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/** Bảng màu + font dùng chung (nền sáng, một màu nhấn cam). */
public final class Theme {
    public static final Color ACCENT = new Color(0xFF7A1A);
    public static final Color ACCENT_HOVER = new Color(0xE96A0C);
    public static final Color ACCENT_SOFT = new Color(0xFFF1E6);

    public static final Color BG = new Color(0xF6F6F7);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEXT = new Color(0x1F2328);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xE5E7EB);

    public static final Color SOFT = new Color(0xF1F2F4);
    public static final Color SOFT_HOVER = new Color(0xE3E5E9);

    public static final Color DANGER = new Color(0xDC2626);
    public static final Color DANGER_HOVER = new Color(0xB91C1C);

    private Theme() {
    }

    public static Font font(int style, float size) {
        Font base = UIManager.getFont("defaultFont");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
        }
        return base.deriveFont(style, size);
    }
}
