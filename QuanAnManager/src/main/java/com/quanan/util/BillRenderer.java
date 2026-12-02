package com.quanan.util;

import com.quanan.model.Order;
import com.quanan.model.OrderItem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Vẽ hóa đơn thành một ảnh BufferedImage.
 * Cùng một ảnh được dùng để hiển thị trên màn hình, in (PrinterJob) và lưu PNG.
 */
public final class BillRenderer {
    private static final int W = 520;       // chiều rộng ảnh bill
    private static final int M = 32;        // lề
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color INK = new Color(0x1F2328);
    private static final Color GRAY = new Color(0x6B7280);
    private static final Color LINE = new Color(0xB8BDC6);

    private BillRenderer() {
    }

    public static BufferedImage render(String store, Order o, List<OrderItem> items,
                                       BufferedImage qr, String qrCaption) {
        // Lượt 1: vẽ thử lên ảnh tạm để đo chiều cao
        BufferedImage probe = new BufferedImage(W, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D pg = probe.createGraphics();
        int h = draw(pg, store, o, items, qr, qrCaption);
        pg.dispose();

        // Lượt 2: vẽ thật
        BufferedImage img = new BufferedImage(W, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, h);
        draw(g, store, o, items, qr, qrCaption);
        g.dispose();
        return img;
    }

    /** Nội dung chữ đưa vào mã QR tự sinh (khi chưa cài ảnh QR ngân hàng). */
    public static String qrText(String store, Order o, List<OrderItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append(store).append('\n');
        sb.append("Don #").append(o.getId()).append(" - ").append(o.getCreatedAt().format(DT)).append('\n');
        sb.append("Khach: ").append(o.getCustomerName()).append(" - ").append(o.getPhone()).append('\n');
        for (OrderItem it : items) {
            sb.append(it.getProductName()).append(" x").append(it.getQuantity())
                    .append(" = ").append(MoneyUtil.format(it.getSubtotal())).append('\n');
        }
        sb.append("TONG: ").append(MoneyUtil.format(o.getTotal()));
        String s = sb.toString();
        return s.length() > 600 ? s.substring(0, 600) : s; // giới hạn dung lượng QR
    }

    /** Vẽ bill, trả về tổng chiều cao cần thiết. */
    private static int draw(Graphics2D g, String store, Order o, List<OrderItem> items,
                            BufferedImage qr, String qrCaption) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        Font plain = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
        Font bold = plain.deriveFont(Font.BOLD);
        Font small = plain.deriveFont(Font.PLAIN, 13f);
        Font smallBold = small.deriveFont(Font.BOLD);
        int y = M;

        // Tên cửa hàng
        g.setFont(plain.deriveFont(Font.BOLD, 26f));
        g.setColor(Theme.ACCENT);
        FontMetrics fm = g.getFontMetrics();
        for (String line : wrap(store, fm, W - 2 * M)) {
            center(g, line, y + fm.getAscent());
            y += fm.getHeight();
        }
        y += 2;
        g.setFont(smallBold);
        g.setColor(GRAY);
        fm = g.getFontMetrics();
        center(g, "HÓA ĐƠN BÁN HÀNG", y + fm.getAscent());
        y += fm.getHeight() + 10;
        y = dashed(g, y);

        // Thông tin đơn + khách
        y = infoRow(g, plain, bold, "Mã đơn:", "#" + o.getId(), y);
        y = infoRow(g, plain, bold, "Ngày giờ:", o.getCreatedAt().format(DT), y);
        y = infoRow(g, plain, bold, "Khách hàng:", o.getCustomerName(), y);
        y = infoRow(g, plain, bold, "SĐT:", o.getPhone(), y);
        y = infoRow(g, plain, bold, "Địa chỉ:", o.getAddress(), y);
        y = dashed(g, y);

        // Tiêu đề bảng món
        final int nameW = 190;
        final int qtyR = 262;
        final int unitR = 372;
        final int subR = W - M;
        g.setFont(smallBold);
        g.setColor(GRAY);
        fm = g.getFontMetrics();
        int base = y + fm.getAscent();
        g.drawString("Món", M, base);
        right(g, "SL", qtyR, base);
        right(g, "Giá", unitR, base);
        right(g, "Thành tiền", subR, base);
        y += fm.getHeight() + 6;

        // Từng món
        g.setFont(plain);
        g.setColor(INK);
        fm = g.getFontMetrics();
        for (OrderItem it : items) {
            List<String> lines = wrap(it.getProductName(), fm, nameW);
            int b = y + fm.getAscent();
            g.drawString(lines.get(0), M, b);
            right(g, String.valueOf(it.getQuantity()), qtyR, b);
            right(g, MoneyUtil.format(it.getUnitPrice()), unitR, b);
            right(g, MoneyUtil.format(it.getSubtotal()), subR, b);
            y += fm.getHeight();
            for (int i = 1; i < lines.size(); i++) {
                g.drawString(lines.get(i), M, y + fm.getAscent());
                y += fm.getHeight();
            }
            y += 4;
        }
        y = dashed(g, y);

        // Tổng bill
        g.setFont(plain.deriveFont(Font.BOLD, 20f));
        g.setColor(INK);
        fm = g.getFontMetrics();
        int tb = y + fm.getAscent();
        g.drawString("TỔNG BILL", M, tb);
        g.setColor(Theme.ACCENT);
        right(g, MoneyUtil.format(o.getTotal()), subR, tb);
        y += fm.getHeight() + 14;

        // Mã QR thanh toán
        if (qr != null) {
            BufferedImage q = ImageUtil.scaleToFit(qr, 220, 220);
            g.drawImage(q, (W - q.getWidth()) / 2, y, null);
            y += q.getHeight() + 8;
            g.setFont(small);
            g.setColor(GRAY);
            fm = g.getFontMetrics();
            center(g, qrCaption, y + fm.getAscent());
            y += fm.getHeight() + 10;
        }

        // Lời cảm ơn
        g.setFont(small.deriveFont(Font.ITALIC));
        g.setColor(GRAY);
        fm = g.getFontMetrics();
        center(g, "Cảm ơn quý khách - Hẹn gặp lại!", y + fm.getAscent());
        y += fm.getHeight();

        return y + M;
    }

    // ---------- các hàm vẽ phụ ----------

    private static int infoRow(Graphics2D g, Font plain, Font bold, String label, String value, int y) {
        final int labelW = 100;
        g.setFont(bold);
        g.setColor(INK);
        FontMetrics fmb = g.getFontMetrics();
        g.drawString(label, M, y + fmb.getAscent());
        g.setFont(plain);
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = wrap(value, fm, W - 2 * M - labelW);
        for (String line : lines) {
            g.drawString(line, M + labelW, y + fm.getAscent());
            y += fm.getHeight();
        }
        return y + 2;
    }

    private static int dashed(Graphics2D g, int y) {
        g.setColor(LINE);
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
        g.drawLine(M, y + 6, W - M, y + 6);
        g.setStroke(new BasicStroke(1f));
        return y + 14;
    }

    private static void center(Graphics2D g, String text, int baseline) {
        int w = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (W - w) / 2, baseline);
    }

    private static void right(Graphics2D g, String text, int rightX, int baseline) {
        int w = g.getFontMetrics().stringWidth(text);
        g.drawString(text, rightX - w, baseline);
    }

    /** Ngắt dòng theo độ rộng cho phép (tên món/địa chỉ dài). */
    private static List<String> wrap(String text, FontMetrics fm, int maxW) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) {
            lines.add("");
            return lines;
        }
        StringBuilder cur = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            String candidate = cur.length() == 0 ? word : cur + " " + word;
            if (fm.stringWidth(candidate) <= maxW) {
                cur.setLength(0);
                cur.append(candidate);
            } else {
                if (cur.length() > 0) {
                    lines.add(cur.toString());
                    cur.setLength(0);
                }
                String w = word;
                // Từ quá dài: cắt cứng theo độ rộng
                while (fm.stringWidth(w) > maxW && w.length() > 1) {
                    int cut = w.length();
                    while (cut > 1 && fm.stringWidth(w.substring(0, cut)) > maxW) {
                        cut--;
                    }
                    lines.add(w.substring(0, cut));
                    w = w.substring(cut);
                }
                cur.append(w);
            }
        }
        if (cur.length() > 0) {
            lines.add(cur.toString());
        }
        return lines;
    }
}
