package com.quanan.ui;

import com.quanan.dao.DataAccessException;
import com.quanan.dao.OrderDao;
import com.quanan.dao.ProductDao;
import com.quanan.model.Cart;
import com.quanan.model.Order;
import com.quanan.model.OrderItem;
import com.quanan.model.Product;
import com.quanan.util.MoneyUtil;
import com.quanan.util.Theme;
import com.quanan.util.Ui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Trang Bán hàng: lưới món ăn bên trái, giỏ đơn + thông tin khách bên phải. */
public class SalesPanel extends JPanel {
    private static final int CARD_W = 210;
    private static final int GAP = 16;
    /** SĐT Việt Nam: 0xxxxxxxxx (10 số) hoặc +84xxxxxxxxx. */
    private static final Pattern PHONE = Pattern.compile("^(0\\d{9}|\\+84\\d{9})$");

    private final ProductDao productDao = new ProductDao();
    private final OrderDao orderDao = new OrderDao();
    private final Cart cart = new Cart();
    private final Map<Integer, ProductCard> cards = new HashMap<>();

    private final GridLayout gridLayout = new GridLayout(0, 3, GAP, GAP);
    private final JPanel grid = new JPanel(gridLayout);
    private final JScrollPane productScroll;

    private DefaultTableModel cartModel;
    private JLabel totalLabel;
    private JLabel errorLabel;
    private JTextField nameField;
    private JTextField phoneField;
    private JTextField addressField;

    public SalesPanel() {
        setLayout(new BorderLayout(20, 0));
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        grid.setOpaque(false);
        ScrollablePanel holder = new ScrollablePanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(grid, BorderLayout.NORTH);

        productScroll = new JScrollPane(holder);
        productScroll.setBorder(null);
        productScroll.setOpaque(false);
        productScroll.getViewport().setOpaque(false);
        productScroll.getVerticalScrollBar().setUnitIncrement(24);
        // Số cột tự thay đổi theo chiều rộng cửa sổ
        productScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateColumns();
            }
        });

        JLabel title = new JLabel("Thực đơn");
        title.setFont(Theme.font(Font.BOLD, 22));
        title.setForeground(Theme.TEXT);
        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setOpaque(false);
        left.add(title, BorderLayout.NORTH);
        left.add(productScroll, BorderLayout.CENTER);

        add(left, BorderLayout.CENTER);
        add(buildCartPanel(), BorderLayout.EAST);

        cart.addListener(this::refreshCart);
        reloadProducts();
    }

    /** Nạp lại món ăn từ DB (gọi mỗi khi quay về Trang Bán hàng) - thêm món mới là tự hiện. */
    public void reloadProducts() {
        List<Product> products = productDao.findAll();
        cart.sync(products);
        grid.removeAll();
        cards.clear();
        for (Product p : products) {
            ProductCard card = new ProductCard(p, cart);
            cards.put(p.getId(), card);
            grid.add(card);
        }
        updateColumns();
        grid.revalidate();
        grid.repaint();
        refreshCart();
    }

    private void updateColumns() {
        int w = productScroll.getViewport().getWidth();
        int cols = Math.max(1, (w + GAP) / (CARD_W + GAP));
        if (gridLayout.getColumns() != cols) {
            gridLayout.setColumns(cols);
            grid.revalidate();
        }
    }

    /** Cập nhật bảng giỏ hàng, tổng tạm tính và số lượng trên từng thẻ món. */
    private void refreshCart() {
        cartModel.setRowCount(0);
        for (OrderItem it : cart.getItems()) {
            cartModel.addRow(new Object[]{
                    it.getProductName(),
                    it.getQuantity(),
                    MoneyUtil.format(it.getUnitPrice()),
                    MoneyUtil.format(it.getSubtotal())
            });
        }
        totalLabel.setText(MoneyUtil.format(cart.total()));
        for (Map.Entry<Integer, ProductCard> e : cards.entrySet()) {
            e.getValue().setQuantity(cart.quantityOf(e.getKey()));
        }
    }

    private JPanel buildCartPanel() {
        RoundedPanel panel = new RoundedPanel(24, Theme.SURFACE).withBorder(Theme.BORDER);
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));
        panel.setPreferredSize(new Dimension(430, 0));

        JLabel title = new JLabel("Đơn hàng");
        title.setFont(Theme.font(Font.BOLD, 20));
        title.setForeground(Theme.TEXT);
        panel.add(title, BorderLayout.NORTH);

        // Bảng giỏ hàng
        cartModel = new DefaultTableModel(new String[]{"Món", "SL", "Đơn giá", "Thành tiền"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(cartModel);
        Ui.styleTable(table);
        Ui.alignRight(table, 1, 2, 3);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(36);
        table.getColumnModel().getColumn(2).setPreferredWidth(80);
        table.getColumnModel().getColumn(3).setPreferredWidth(92);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Color.WHITE);
        panel.add(sp, BorderLayout.CENTER);

        // Phần dưới: tổng tiền, form khách, nút
        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));

        JLabel totalText = new JLabel("Tạm tính");
        totalText.setFont(Theme.font(Font.PLAIN, 15));
        totalText.setForeground(Theme.MUTED);
        totalLabel = new JLabel("0đ");
        totalLabel.setFont(Theme.font(Font.BOLD, 26));
        totalLabel.setForeground(Theme.ACCENT);
        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.add(totalText, BorderLayout.WEST);
        totalRow.add(totalLabel, BorderLayout.EAST);
        Ui.fixH(totalRow);

        nameField = field("Tên khách hàng");
        phoneField = field("Số điện thoại");
        addressField = field("Địa chỉ");

        errorLabel = new JLabel(" ");
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        Ui.left(errorLabel);

        AppButton checkout = new AppButton("Tạo đơn / Xuất bill", AppButton.Style.PRIMARY);
        AppButton clear = new AppButton("Xóa giỏ", AppButton.Style.SECONDARY);
        JPanel buttons = new JPanel(new BorderLayout(10, 0));
        buttons.setOpaque(false);
        buttons.add(clear, BorderLayout.WEST);
        buttons.add(checkout, BorderLayout.CENTER);
        Ui.fixH(buttons);

        checkout.addActionListener(e -> checkout());
        clear.addActionListener(e -> cart.clear());

        south.add(totalRow);
        south.add(Ui.gap(12));
        south.add(nameField);
        south.add(Ui.gap(8));
        south.add(phoneField);
        south.add(Ui.gap(8));
        south.add(addressField);
        south.add(Ui.gap(4));
        south.add(errorLabel);
        south.add(Ui.gap(4));
        south.add(buttons);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private static JTextField field(String placeholder) {
        JTextField f = new JTextField();
        f.putClientProperty("JTextField.placeholderText", placeholder);
        return Ui.fixH(f);
    }

    /** Kiểm tra dữ liệu; trả về thông báo lỗi hoặc null nếu hợp lệ. */
    private String validate(String name, String phone, String address) {
        if (cart.isEmpty()) {
            return "Giỏ hàng đang trống, hãy chọn món trước.";
        }
        if (name.isEmpty()) {
            return "Vui lòng nhập tên khách hàng.";
        }
        if (phone.isEmpty()) {
            return "Vui lòng nhập số điện thoại.";
        }
        if (!PHONE.matcher(phone.replaceAll("[\\s.\\-]", "")).matches()) {
            return "Số điện thoại không hợp lệ (ví dụ 0901234567).";
        }
        if (address.isEmpty()) {
            return "Vui lòng nhập địa chỉ.";
        }
        return null;
    }

    private void checkout() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String address = addressField.getText().trim();

        String error = validate(name, phone, address);
        if (error != null) {
            errorLabel.setText(error);
            return;
        }
        errorLabel.setText(" ");

        Order order = new Order();
        order.setCustomerName(name);
        order.setPhone(phone);
        order.setAddress(address);
        order.setCreatedAt(LocalDateTime.now());
        order.setTotal(cart.total());
        List<OrderItem> items = cart.getItems();

        try {
            orderDao.insert(order, items); // lưu orders + order_items
        } catch (DataAccessException ex) {
            Ui.showError(this, "Không lưu được đơn hàng: " + ex.getMessage());
            return;
        }

        // Làm mới giỏ hàng và form ngay sau khi lưu thành công
        cart.clear();
        nameField.setText("");
        phoneField.setText("");
        addressField.setText("");

        new BillDialog(SwingUtilities.getWindowAncestor(this), order, items).setVisible(true);
    }
}
