package com.quanan.ui;

import com.quanan.dao.SettingsDao;
import com.quanan.util.PasswordUtil;
import com.quanan.util.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/** Cửa sổ chính: thanh điều hướng giữa Trang Bán hàng và Trang Quản lý (có mật khẩu). */
public class MainFrame extends JFrame {
    private static final String SALES = "sales";
    private static final String ADMIN = "admin";

    private final SettingsDao settings = new SettingsDao();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final SalesPanel salesPanel = new SalesPanel();
    private final AdminPanel adminPanel;

    private final AppButton salesBtn = new AppButton("Bán hàng", AppButton.Style.PRIMARY);
    private final AppButton adminBtn = new AppButton("Quản lý", AppButton.Style.GHOST);
    private final JLabel storeLabel = new JLabel();

    /** Đã nhập đúng mật khẩu trong lần vào Trang Quản lý này. Quay về Bán hàng thì khóa lại. */
    private boolean adminUnlocked = false;

    public MainFrame() {
        super("Quản lý quán ăn");
        adminPanel = new AdminPanel(this::updateStoreName);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1360, 820);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);

        // Thanh trên: tên cửa hàng | nav (giữa) | trống
        JPanel bar = new JPanel(new GridLayout(1, 3));
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(12, 24, 12, 24)));
        storeLabel.setFont(Theme.font(Font.BOLD, 20));
        storeLabel.setForeground(Theme.ACCENT);

        RoundedPanel pill = new RoundedPanel(999, Theme.SOFT);
        pill.setLayout(new FlowLayout(FlowLayout.CENTER, 4, 4));
        pill.add(salesBtn);
        pill.add(adminBtn);
        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        center.setOpaque(false);
        center.add(pill);
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);

        bar.add(storeLabel);
        bar.add(center);
        bar.add(spacer);

        content.add(salesPanel, SALES);
        content.add(adminPanel, ADMIN);

        root.add(bar, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        salesBtn.addActionListener(e -> showSales());
        adminBtn.addActionListener(e -> showAdmin());

        updateStoreName();
        showSales();
    }

    private void updateStoreName() {
        storeLabel.setText(settings.get(SettingsDao.STORE_NAME, "Quán Ăn"));
    }

    private void showSales() {
        adminUnlocked = false;
        salesPanel.reloadProducts();
        cardLayout.show(content, SALES);
        setActiveNav(true);
    }

    private void showAdmin() {
        if (!adminUnlocked) {
            if (!askPassword()) {
                return;
            }
            adminUnlocked = true;
        }
        adminPanel.refresh();
        cardLayout.show(content, ADMIN);
        setActiveNav(false);
    }

    private void setActiveNav(boolean sales) {
        salesBtn.setStyle(sales ? AppButton.Style.PRIMARY : AppButton.Style.GHOST);
        adminBtn.setStyle(sales ? AppButton.Style.GHOST : AppButton.Style.PRIMARY);
    }

    /** Hộp thoại nhập mật khẩu. Sai thì báo lỗi và cho nhập lại; đúng mới trả về true. */
    private boolean askPassword() {
        JDialog dialog = new JDialog(this, "Đăng nhập quản lý", true);
        boolean[] ok = {false};

        JLabel title = new JLabel("Nhập mật khẩu để vào Trang Quản lý");
        title.setFont(Theme.font(Font.BOLD, 15));
        title.setAlignmentX(LEFT_ALIGNMENT);

        JPasswordField pw = new JPasswordField();
        pw.putClientProperty("JTextField.placeholderText", "Mật khẩu");
        pw.putClientProperty("JPasswordField.showRevealButton", true);
        pw.setAlignmentX(LEFT_ALIGNMENT);
        pw.setMaximumSize(new Dimension(Integer.MAX_VALUE, pw.getPreferredSize().height));

        JLabel error = new JLabel(" ");
        error.setForeground(Theme.DANGER);
        error.setFont(Theme.font(Font.PLAIN, 12));
        error.setAlignmentX(LEFT_ALIGNMENT);

        AppButton login = new AppButton("Đăng nhập", AppButton.Style.PRIMARY);
        AppButton cancel = new AppButton("Hủy", AppButton.Style.GHOST);

        Runnable submit = () -> {
            String stored = settings.get(SettingsDao.PASSWORD_HASH, "");
            if (PasswordUtil.verify(new String(pw.getPassword()), stored)) {
                ok[0] = true;
                dialog.dispose();
            } else {
                error.setText("Sai mật khẩu, vui lòng thử lại.");
                pw.setText("");
                pw.requestFocusInWindow();
            }
        };
        login.addActionListener(e -> submit.run());
        pw.addActionListener(e -> submit.run());
        cancel.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(login);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, buttons.getPreferredSize().height));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(22, 24, 18, 24));
        panel.add(title);
        panel.add(javax.swing.Box.createVerticalStrut(14));
        panel.add(pw);
        panel.add(javax.swing.Box.createVerticalStrut(6));
        panel.add(error);
        panel.add(javax.swing.Box.createVerticalStrut(10));
        panel.add(buttons);

        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(login);
        dialog.setSize(380, 220);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true); // chặn cho tới khi đóng
        return ok[0];
    }
}
