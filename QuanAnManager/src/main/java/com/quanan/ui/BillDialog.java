package com.quanan.ui;

import com.quanan.dao.SettingsDao;
import com.quanan.model.Order;
import com.quanan.model.OrderItem;
import com.quanan.util.AppPaths;
import com.quanan.util.BillRenderer;
import com.quanan.util.ImageUtil;
import com.quanan.util.QrUtil;
import com.quanan.util.Theme;
import com.quanan.util.Ui;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.util.List;

/** Hộp thoại hiển thị hóa đơn: xem, in (PrinterJob) và lưu ảnh PNG. */
public class BillDialog extends JDialog {
    private final BufferedImage image;
    private final Order order;

    public BillDialog(Window owner, Order order, List<OrderItem> items) {
        super(owner, "Hóa đơn #" + order.getId(), ModalityType.APPLICATION_MODAL);
        this.order = order;

        // Lấy tên cửa hàng + ảnh QR từ cấu hình
        SettingsDao settings = new SettingsDao();
        String store = settings.get(SettingsDao.STORE_NAME, "Quán Ăn");
        BufferedImage qr = ImageUtil.readFile(AppPaths.resolve(settings.get(SettingsDao.QR_IMAGE_PATH, "")));
        String caption;
        if (qr != null) {
            caption = "Quét mã để thanh toán";
        } else {
            // Chưa có ảnh QR ngân hàng -> tự sinh QR chứa nội dung bill
            qr = QrUtil.generate(BillRenderer.qrText(store, order, items), 220);
            caption = "Mã QR nội dung hóa đơn";
        }
        image = BillRenderer.render(store, order, items, qr, caption);

        JLabel label = new JLabel(new ImageIcon(image));
        label.setBorder(new EmptyBorder(16, 16, 16, 16));
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        holder.setBackground(Theme.BG);
        holder.add(label);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(24);

        AppButton printBtn = new AppButton("In bill", AppButton.Style.PRIMARY);
        AppButton saveBtn = new AppButton("Lưu bill dạng ảnh PNG", AppButton.Style.SECONDARY);
        AppButton closeBtn = new AppButton("Đóng", AppButton.Style.GHOST);
        printBtn.addActionListener(e -> print());
        saveBtn.addActionListener(e -> savePng());
        closeBtn.addActionListener(e -> dispose());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 12));
        bar.setBackground(Color.WHITE);
        bar.add(printBtn);
        bar.add(saveBtn);
        bar.add(closeBtn);

        getContentPane().add(scroll, BorderLayout.CENTER);
        getContentPane().add(bar, BorderLayout.SOUTH);

        int screenH = Toolkit.getDefaultToolkit().getScreenSize().height;
        int h = Math.min(image.getHeight() + 32 + 90, screenH - 100);
        setSize(image.getWidth() + 80, Math.max(h, 400));
        setLocationRelativeTo(owner);
    }

    /** In bill: thu nhỏ ảnh cho vừa khổ giấy nếu cần. */
    private void print() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Bill #" + order.getId());
        job.setPrintable((Graphics g, PageFormat pf, int pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            double sx = pf.getImageableWidth() / image.getWidth();
            double sy = pf.getImageableHeight() / image.getHeight();
            double scale = Math.min(1.0, Math.min(sx, sy));
            g2.scale(scale, scale);
            g2.drawImage(image, 0, 0, null);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                Ui.showError(this, "Không in được: " + ex.getMessage());
            }
        }
    }

    private void savePng() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("bill_" + order.getId() + ".png"));
        fc.setFileFilter(new FileNameExtensionFilter("Ảnh PNG (*.png)", "png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".png")) {
            f = new File(f.getParentFile(), f.getName() + ".png");
        }
        try {
            ImageIO.write(image, "png", f);
            Ui.showInfo(this, "Đã lưu bill: " + f.getAbsolutePath());
        } catch (IOException ex) {
            Ui.showError(this, "Không lưu được ảnh: " + ex.getMessage());
        }
    }
}
