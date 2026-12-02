package com.quanan.ui;

import com.quanan.dao.ProductDao;
import com.quanan.dao.SettingsDao;
import com.quanan.model.Product;
import com.quanan.util.AppPaths;
import com.quanan.util.ImageUtil;
import com.quanan.util.MoneyUtil;
import com.quanan.util.PasswordUtil;
import com.quanan.util.Theme;
import com.quanan.util.Ui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Tab "Tùy chỉnh": quản lý món ăn, tên cửa hàng, ảnh QR thanh toán, đổi mật khẩu. */
public class CustomizePanel extends JPanel {
    private final ProductDao productDao = new ProductDao();
    private final SettingsDao settings = new SettingsDao();
    private final Runnable onStoreChanged;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Tên món", "Giá", "Ảnh"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Product> products = new ArrayList<>();

    private final JTextField storeField = new JTextField();
    private final JLabel qrPreview = new JLabel("", SwingConstants.CENTER);
    private final JLabel qrPathLabel = new JLabel(" ");
    private final JPasswordField currentPw = new JPasswordField();
    private final JPasswordField newPw = new JPasswordField();
    private final JPasswordField confirmPw = new JPasswordField();

    public CustomizePanel(Runnable onStoreChanged) {
        this.onStoreChanged = onStoreChanged;
        setLayout(new BorderLayout(20, 0));
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 0, 0, 0));

        add(buildProductPanel(), BorderLayout.CENTER);
        add(buildSettingsPanel(), BorderLayout.EAST);
    }

    /** Nạp lại dữ liệu từ DB. */
    public void reload() {
        products = productDao.findAll();
        model.setRowCount(0);
        for (Product p : products) {
            String img = p.getImagePath() == null || p.getImagePath().isBlank()
                    ? "(ảnh mặc định)" : new File(p.getImagePath()).getName();
            model.addRow(new Object[]{p.getId(), p.getName(), MoneyUtil.format(p.getPrice()), img});
        }
        storeField.setText(settings.get(SettingsDao.STORE_NAME, ""));
        updateQrPreview();
    }

    // ---------------- Danh sách món ----------------

    private JPanel buildProductPanel() {
        RoundedPanel panel = new RoundedPanel(24, Theme.SURFACE).withBorder(Theme.BORDER);
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel title = new JLabel("Danh sách món ăn");
        title.setFont(Theme.font(Font.BOLD, 18));
        title.setForeground(Theme.TEXT);

        AppButton add = new AppButton("+ Thêm món", AppButton.Style.PRIMARY);
        AppButton edit = new AppButton("Sửa", AppButton.Style.SECONDARY);
        AppButton delete = new AppButton("Xóa", AppButton.Style.DANGER);
        add.addActionListener(e -> addProduct());
        edit.addActionListener(e -> editProduct());
        delete.addActionListener(e -> deleteProduct());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(add);
        actions.add(edit);
        actions.add(delete);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);

        Ui.styleTable(table);
        Ui.alignRight(table, 2);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    editProduct(); // nhấp đúp để sửa
                }
            }
        });
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Color.WHITE);

        panel.add(header, BorderLayout.NORTH);
        panel.add(sp, BorderLayout.CENTER);
        return panel;
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.showError(this, "Hãy chọn một món trong bảng trước.");
            return null;
        }
        return products.get(table.convertRowIndexToModel(row));
    }

    private void addProduct() {
        ProductDialog d = new ProductDialog(SwingUtilities.getWindowAncestor(this), null);
        d.setVisible(true);
        Product p = d.getResult();
        if (p != null) {
            productDao.insert(p);
            reload();
        }
    }

    private void editProduct() {
        Product current = selectedProduct();
        if (current == null) {
            return;
        }
        ProductDialog d = new ProductDialog(SwingUtilities.getWindowAncestor(this), current);
        d.setVisible(true);
        Product p = d.getResult();
        if (p != null) {
            productDao.update(p);
            reload();
        }
    }

    private void deleteProduct() {
        Product current = selectedProduct();
        if (current == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn xóa món \"" + current.getName() + "\"?",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            productDao.delete(current.getId());
            reload();
        }
    }

    // ---------------- Cài đặt ----------------

    private RoundedPanel section() {
        RoundedPanel p = new RoundedPanel(24, Theme.SURFACE) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.withBorder(Theme.BORDER);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(16, 18, 18, 18));
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private JScrollPane buildSettingsPanel() {
        ScrollablePanel column = new ScrollablePanel(new BorderLayout());
        column.setOpaque(false);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        // --- Tên cửa hàng ---
        RoundedPanel store = section();
        store.add(Ui.heading("Tên cửa hàng"));
        store.add(Ui.gap(10));
        storeField.putClientProperty("JTextField.placeholderText", "Tên cửa hàng hiển thị trên bill");
        store.add(Ui.fixH(storeField));
        store.add(Ui.gap(10));
        AppButton saveStore = new AppButton("Lưu tên cửa hàng", AppButton.Style.PRIMARY);
        saveStore.addActionListener(e -> saveStoreName());
        store.add(Ui.left(saveStore));

        // --- Ảnh QR thanh toán ---
        RoundedPanel qr = section();
        qr.add(Ui.heading("Ảnh QR thanh toán"));
        qr.add(Ui.gap(4));
        qr.add(Ui.muted("Ảnh QR ngân hàng cố định hiển thị trên bill"));
        qr.add(Ui.gap(10));
        qrPreview.setPreferredSize(new Dimension(200, 200));
        qrPreview.setMaximumSize(new Dimension(200, 200));
        qrPreview.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        qrPreview.setForeground(Theme.MUTED);
        Ui.left(qrPreview);
        qr.add(qrPreview);
        qr.add(Ui.gap(6));
        qrPathLabel.setFont(Theme.font(Font.PLAIN, 12));
        qrPathLabel.setForeground(Theme.MUTED);
        qr.add(Ui.left(qrPathLabel));
        qr.add(Ui.gap(8));
        AppButton chooseQr = new AppButton("Chọn ảnh QR...", AppButton.Style.SECONDARY);
        AppButton clearQr = new AppButton("Bỏ ảnh QR", AppButton.Style.GHOST);
        chooseQr.addActionListener(e -> chooseQrImage());
        clearQr.addActionListener(e -> clearQrImage());
        JPanel qrButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        qrButtons.setOpaque(false);
        qrButtons.add(chooseQr);
        qrButtons.add(clearQr);
        qr.add(Ui.fixH(qrButtons));

        // --- Đổi mật khẩu ---
        RoundedPanel pw = section();
        pw.add(Ui.heading("Đổi mật khẩu quản lý"));
        pw.add(Ui.gap(10));
        currentPw.putClientProperty("JTextField.placeholderText", "Mật khẩu hiện tại");
        newPw.putClientProperty("JTextField.placeholderText", "Mật khẩu mới");
        confirmPw.putClientProperty("JTextField.placeholderText", "Nhập lại mật khẩu mới");
        for (JPasswordField f : new JPasswordField[]{currentPw, newPw, confirmPw}) {
            f.putClientProperty("JPasswordField.showRevealButton", true);
        }
        pw.add(Ui.fixH(currentPw));
        pw.add(Ui.gap(8));
        pw.add(Ui.fixH(newPw));
        pw.add(Ui.gap(8));
        pw.add(Ui.fixH(confirmPw));
        pw.add(Ui.gap(10));
        AppButton changePw = new AppButton("Đổi mật khẩu", AppButton.Style.PRIMARY);
        changePw.addActionListener(e -> changePassword());
        pw.add(Ui.left(changePw));

        stack.add(store);
        stack.add(Ui.gap(16));
        stack.add(qr);
        stack.add(Ui.gap(16));
        stack.add(pw);
        column.add(stack, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(column);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(24);
        sp.setPreferredSize(new Dimension(400, 0));
        return sp;
    }

    private void saveStoreName() {
        String name = storeField.getText().trim();
        if (name.isEmpty()) {
            Ui.showError(this, "Tên cửa hàng không được để trống.");
            return;
        }
        settings.set(SettingsDao.STORE_NAME, name);
        onStoreChanged.run();
        Ui.showInfo(this, "Đã lưu tên cửa hàng.");
    }

    private void updateQrPreview() {
        String path = settings.get(SettingsDao.QR_IMAGE_PATH, "");
        BufferedImage img = ImageUtil.readFile(AppPaths.resolve(path));
        if (img != null) {
            qrPreview.setText(null);
            qrPreview.setIcon(new ImageIcon(ImageUtil.scaleToFit(img, 190, 190)));
            qrPathLabel.setText(path);
        } else {
            qrPreview.setIcon(null);
            qrPreview.setText("Chưa có ảnh QR");
            qrPathLabel.setText("Chưa cài ảnh: bill sẽ tự sinh QR từ nội dung bill");
        }
    }

    private void chooseQrImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Ảnh (png, jpg, jpeg)", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = fc.getSelectedFile();
        if (ImageUtil.readFile(file) == null) {
            Ui.showError(this, "File này không phải ảnh hợp lệ.");
            return;
        }
        try {
            String path = AppPaths.copyImage(file, "qr");
            settings.set(SettingsDao.QR_IMAGE_PATH, path);
            updateQrPreview();
        } catch (IOException ex) {
            Ui.showError(this, "Không copy được ảnh: " + ex.getMessage());
        }
    }

    private void clearQrImage() {
        settings.set(SettingsDao.QR_IMAGE_PATH, "");
        updateQrPreview();
    }

    private void changePassword() {
        String current = new String(currentPw.getPassword());
        String next = new String(newPw.getPassword());
        String confirm = new String(confirmPw.getPassword());

        String stored = settings.get(SettingsDao.PASSWORD_HASH, "");
        if (!PasswordUtil.verify(current, stored)) {
            Ui.showError(this, "Mật khẩu hiện tại không đúng.");
            return;
        }
        if (next.length() < 4) {
            Ui.showError(this, "Mật khẩu mới phải có ít nhất 4 ký tự.");
            return;
        }
        if (!next.equals(confirm)) {
            Ui.showError(this, "Mật khẩu nhập lại không khớp.");
            return;
        }
        settings.set(SettingsDao.PASSWORD_HASH, PasswordUtil.hash(next));
        currentPw.setText("");
        newPw.setText("");
        confirmPw.setText("");
        Ui.showInfo(this, "Đã đổi mật khẩu thành công.");
    }
}
