package com.quanan.ui;

import com.quanan.model.Cart;
import com.quanan.model.Product;
import com.quanan.util.ImageUtil;
import com.quanan.util.MoneyUtil;
import com.quanan.util.Theme;

import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;

/** Thẻ món ăn: ảnh, tên, giá và cụm nút - / số lượng / +. */
public class ProductCard extends RoundedPanel {
    private static final int IMG_W = 184;
    private static final int IMG_H = 128;

    private final JLabel qtyLabel = new JLabel("0", SwingConstants.CENTER);
    private final AppButton minus;

    public ProductCard(Product p, Cart cart) {
        super(20, Theme.SURFACE);
        withBorder(Theme.BORDER);
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel img = new JLabel(new ImageIcon(ImageUtil.card(p.getImagePath(), p.getName(), IMG_W, IMG_H, 16)));
        img.setHorizontalAlignment(SwingConstants.CENTER);
        add(img, BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(p.getName());
        name.setFont(Theme.font(Font.BOLD, 15));
        name.setForeground(Theme.TEXT);
        name.setToolTipText(p.getName());
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel price = new JLabel(MoneyUtil.format(p.getPrice()));
        price.setFont(Theme.font(Font.BOLD, 15));
        price.setForeground(Theme.ACCENT);
        price.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(name);
        info.add(javax.swing.Box.createVerticalStrut(4));
        info.add(price);
        add(info, BorderLayout.CENTER);

        minus = AppButton.small("-", AppButton.Style.SECONDARY);
        AppButton plus = AppButton.small("+", AppButton.Style.PRIMARY);
        qtyLabel.setFont(Theme.font(Font.BOLD, 15));
        JPanel controls = new JPanel(new BorderLayout(8, 0));
        controls.setOpaque(false);
        controls.add(minus, BorderLayout.WEST);
        controls.add(qtyLabel, BorderLayout.CENTER);
        controls.add(plus, BorderLayout.EAST);
        add(controls, BorderLayout.SOUTH);

        plus.addActionListener(e -> cart.add(p));
        minus.addActionListener(e -> cart.decrease(p));
        setQuantity(0);
    }

    /** Cập nhật số lượng hiển thị (gọi khi giỏ hàng thay đổi). */
    public void setQuantity(int q) {
        qtyLabel.setText(String.valueOf(q));
        qtyLabel.setForeground(q > 0 ? Theme.TEXT : Theme.MUTED);
        minus.setEnabled(q > 0);
    }
}
