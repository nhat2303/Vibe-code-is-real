package com.quanan.util;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Đọc, cắt, bo góc ảnh; tự vẽ ảnh thay thế khi món chưa có ảnh. */
public final class ImageUtil {

    private ImageUtil() {
    }

    /** Đọc file ảnh, trả về null nếu lỗi/không phải ảnh. */
    public static BufferedImage readFile(File f) {
        try {
            if (f != null && f.isFile()) {
                return ImageIO.read(f);
            }
        } catch (IOException ignored) {
            // trả về null bên dưới
        }
        return null;
    }

    /** Ảnh món ăn kích thước cố định, bo góc. Không có ảnh thì vẽ ảnh thay thế có chữ cái đầu. */
    public static BufferedImage card(String path, String name, int w, int h, int arc) {
        BufferedImage src = readFile(AppPaths.resolve(path));
        if (src != null) {
            return cover(src, w, h, arc);
        }
        return placeholder(name, w, h, arc);
    }

    /** Phóng ảnh phủ kín khung w x h (cắt phần thừa ở giữa) và bo góc. */
    public static BufferedImage cover(BufferedImage src, int w, int h, int arc) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        quality(g);
        // Vẽ mặt nạ bo góc rồi chỉ giữ phần ảnh nằm trong mặt nạ
        g.setComposite(AlphaComposite.Src);
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
        g.setComposite(AlphaComposite.SrcIn);
        double scale = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = (int) Math.ceil(src.getWidth() * scale);
        int sh = (int) Math.ceil(src.getHeight() * scale);
        g.drawImage(src, (w - sw) / 2, (h - sh) / 2, sw, sh, null);
        g.dispose();
        return out;
    }

    /** Thu nhỏ/phóng to giữ nguyên tỉ lệ để vừa khung maxW x maxH. */
    public static BufferedImage scaleToFit(BufferedImage src, int maxW, int maxH) {
        double s = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * s));
        int h = Math.max(1, (int) Math.round(src.getHeight() * s));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        quality(g);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    /** Ảnh thay thế: nền gradient pastel theo tên + chữ cái đầu. */
    public static BufferedImage placeholder(String name, int w, int h, int arc) {
        String text = (name == null || name.isBlank()) ? "?" : name.trim().substring(0, 1).toUpperCase();
        float hue = (Math.abs((name == null ? "" : name).hashCode()) % 360) / 360f;
        Color c1 = Color.getHSBColor(hue, 0.35f, 1.0f);
        Color c2 = Color.getHSBColor((hue + 0.06f) % 1f, 0.55f, 0.95f);

        BufferedImage raw = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = raw.createGraphics();
        quality(g);
        g.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(255, 255, 255, 230));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(16, h / 2)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (w - fm.stringWidth(text)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
        return cover(raw, w, h, arc);
    }

    private static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}
