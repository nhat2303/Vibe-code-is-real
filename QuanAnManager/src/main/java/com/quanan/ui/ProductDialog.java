package com.quanan.ui;

import com.quanan.model.Product;
import com.quanan.util.AppPaths;
import com.quanan.util.ImageUtil;
import com.quanan.util.MoneyUtil;
import com.quanan.util.Theme;
import com.quanan.util.Ui;

import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.File;
import java.io.IOException;

/** Hộp thoại thêm / sửa món: tên, giá, ảnh (chọn bằng JFileChooser, được copy vào images/). */
public class ProductDialog extends JDialog {
    private static final int PREVIEW_W = 200;
    private static final int PREVIEW_H = 140;

    private final Product existing;
    private final JTextField nameField = new JTextField();
    private final JTextField priceField = new JTextField();
    private final JLabel preview = new JLabel();
    private final JLabel fileLabel = new JLabel("Chưa chọn ảnh mới");
    private final JLabel errorLabel = new JLabel(" ");

    private File newImage;          // ảnh vừa chọn (chưa copy)
    private String currentPath;     // đường dẫn ảnh hiện tại trong DB
    private Product result;         // kết quả khi bấm Lưu

    public ProductDialog(Window owner, Product existing) {
        super(owner, existing == null ? "Thêm món mới" : "Sửa món", ModalityType.APPLICATION_MODAL);
        this.existing = existing;
        this.currentPath = existing == null ? null : existing.getImagePath();

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 24, 20, 24));

        nameField.putClientProperty("JTextField.placeholderText", "Tên món");
        priceField.putClientProperty("JTextField.placeholderText", "Giá (VNĐ), ví dụ 45000");
        if (existing != null) {
            nameField.setText(existing.getName());
            priceField.setText(String.valueOf(existing.getPrice()));
        }

        preview.setHorizontalAlignment(SwingConstants.CENTER);
        Ui.left(preview);
        updatePreview();

        fileLabel.setForeground(Theme.MUTED);
        fileLabel.setFont(Theme.font(Font.PLAIN, 12));
        Ui.left(fileLabel);

        AppButton choose = new AppButton("Chọn ảnh...", AppButton.Style.SECONDARY);
        choose.addActionListener(e -> chooseImage());
        Ui.left(choose);

        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        Ui.left(errorLabel);

        AppButton save = new AppButton("Lưu", AppButton.Style.PRIMARY);
        AppButton cancel = new AppButton("Hủy", AppButton.Style.GHOST);
        save.addActionListener(e -> save());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(save);
        Ui.fixH(buttons);

        content.add(Ui.muted("Tên món"));
        content.add(Ui.gap(4));
        content.add(Ui.fixH(nameField));
        content.add(Ui.gap(12));
        content.add(Ui.muted("Giá (VNĐ)"));
        content.add(Ui.gap(4));
        content.add(Ui.fixH(priceField));
        content.add(Ui.gap(14));
        content.add(Ui.muted("Hình ảnh"));
        content.add(Ui.gap(4));
        content.add(preview);
        content.add(Ui.gap(8));
        content.add(choose);
        content.add(Ui.gap(4));
        content.add(fileLabel);
        content.add(Ui.gap(8));
        content.add(errorLabel);
        content.add(Ui.gap(8));
        content.add(buttons);

        getContentPane().add(content, BorderLayout.CENTER);
        getRootPane().setDefaultButton(save);
        setSize(380, 620);
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /** Món đã nhập (null nếu người dùng hủy). */
    public Product getResult() {
        return result;
    }

    private void chooseImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Ảnh (png, jpg, jpeg, gif)", "png", "jpg", "jpeg", "gif"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            newImage = fc.getSelectedFile();
            fileLabel.setText(newImage.getName());
            updatePreview();
        }
    }

    private void updatePreview() {
        BufferedImage img = null;
        if (newImage != null) {
            BufferedImage src = ImageUtil.readFile(newImage);
            if (src != null) {
                img = ImageUtil.cover(src, PREVIEW_W, PREVIEW_H, 16);
            }
        }
        if (img == null) {
            String name = nameField.getText().isBlank() && existing != null ? existing.getName() : nameField.getText();
            img = ImageUtil.card(currentPath, name, PREVIEW_W, PREVIEW_H, 16);
        }
        preview.setIcon(new ImageIcon(img));
    }

    private void save() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            errorLabel.setText("Vui lòng nhập tên món.");
            return;
        }
        long price;
        try {
            price = MoneyUtil.parse(priceField.getText());
        } catch (NumberFormatException ex) {
            errorLabel.setText("Giá không hợp lệ.");
            return;
        }
        if (price <= 0) {
            errorLabel.setText("Giá phải lớn hơn 0.");
            return;
        }
        String path = currentPath;
        if (newImage != null) {
            try {
                path = AppPaths.copyImage(newImage, "mon"); // copy vào thư mục images/
            } catch (IOException ex) {
                errorLabel.setText("Không copy được ảnh: " + ex.getMessage());
                return;
            }
        }
        result = new Product(existing == null ? 0 : existing.getId(), name, price, path);
        dispose();
    }
}
