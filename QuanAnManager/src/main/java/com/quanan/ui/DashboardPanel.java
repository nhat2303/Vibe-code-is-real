package com.quanan.ui;

import com.quanan.dao.OrderDao;
import com.quanan.model.Order;
import com.quanan.model.OrderItem;
import com.quanan.model.TopProduct;
import com.quanan.util.MoneyUtil;
import com.quanan.util.Theme;
import com.quanan.util.Ui;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** Tab "Thống kê": thẻ số liệu, biểu đồ doanh thu, top món bán chạy, lịch sử đơn hàng. */
public class DashboardPanel extends JPanel {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final OrderDao orderDao = new OrderDao();

    private final StatCard totalOrders = new StatCard("Tổng số đơn");
    private final StatCard totalRevenue = new StatCard("Tổng doanh thu");
    private final StatCard todayRevenue = new StatCard("Doanh thu hôm nay");
    private final StatCard bestSeller = new StatCard("Món bán chạy nhất");

    private final JSpinner fromSpin = dateSpinner(LocalDate.now().minusDays(29));
    private final JSpinner toSpin = dateSpinner(LocalDate.now());
    private final JComboBox<String> modeBox = new JComboBox<>(new String[]{"Theo ngày", "Theo tháng"});
    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{"Biểu đồ cột", "Biểu đồ đường"});

    private final ChartPanel revenuePanel;
    private final ChartPanel topPanel;

    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[]{"Mã đơn", "Thời gian", "Khách hàng", "SĐT", "Địa chỉ", "Tổng tiền"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);
    private List<Order> shownOrders = new ArrayList<>();

    public DashboardPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG);

        revenuePanel = newChartPanel(revenueChart("Doanh thu", new DefaultCategoryDataset(), false));
        topPanel = newChartPanel(topChart(new DefaultCategoryDataset()));

        ScrollablePanel content = new ScrollablePanel(new BorderLayout());
        content.setBackground(Theme.BG);
        content.setBorder(new EmptyBorder(16, 0, 16, 8));
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        content.add(stack, BorderLayout.NORTH);

        // 1) Bốn thẻ số liệu
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(totalOrders);
        stats.add(totalRevenue);
        stats.add(todayRevenue);
        stats.add(bestSeller);
        addSection(stack, stats, 96);

        // 2) Bộ lọc
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        controls.add(new JLabel("Từ ngày"));
        controls.add(fromSpin);
        controls.add(new JLabel("Đến ngày"));
        controls.add(toSpin);
        controls.add(modeBox);
        controls.add(typeBox);
        AppButton apply = new AppButton("Xem thống kê", AppButton.Style.PRIMARY);
        apply.addActionListener(e -> refresh());
        controls.add(apply);
        modeBox.addActionListener(e -> onModeChanged());
        typeBox.addActionListener(e -> refresh());
        addSection(stack, controls, 56);

        // 3) Hai biểu đồ cạnh nhau
        JPanel charts = new JPanel(new GridLayout(1, 2, 16, 0));
        charts.setOpaque(false);
        charts.add(wrapChart(revenuePanel));
        charts.add(wrapChart(topPanel));
        addSection(stack, charts, 360);

        // 4) Lịch sử đơn hàng
        addSection(stack, buildHistoryPanel(), 340);

        JScrollPane sp = new JScrollPane(content);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.BG);
        sp.getVerticalScrollBar().setUnitIncrement(24);
        add(sp, BorderLayout.CENTER);
    }

    // ---------------- Làm mới dữ liệu ----------------

    public void refresh() {
        LocalDate from = toLocalDate(fromSpin);
        LocalDate to = toLocalDate(toSpin);
        if (from.isAfter(to)) {
            Ui.showError(this, "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            return;
        }

        // Thẻ số liệu (toàn bộ thời gian)
        totalOrders.setValue(String.valueOf(orderDao.countOrders()));
        totalRevenue.setValue(MoneyUtil.format(orderDao.totalRevenue()));
        todayRevenue.setValue(MoneyUtil.format(orderDao.revenueOn(LocalDate.now())));
        TopProduct best = orderDao.bestSeller();
        bestSeller.setValue(best == null ? "—" : best.name() + " (" + best.quantity() + ")");

        // Biểu đồ doanh thu
        boolean byMonth = modeBox.getSelectedIndex() == 1;
        boolean line = typeBox.getSelectedIndex() == 1;
        DefaultCategoryDataset revenue = new DefaultCategoryDataset();
        if (byMonth) {
            Map<String, Long> data = orderDao.revenueByMonth(from, to);
            DateTimeFormatter label = DateTimeFormatter.ofPattern("MM/yyyy");
            YearMonth end = YearMonth.from(to);
            for (YearMonth ym = YearMonth.from(from); !ym.isAfter(end); ym = ym.plusMonths(1)) {
                revenue.addValue(data.getOrDefault(ym.toString(), 0L), "Doanh thu", ym.format(label));
            }
        } else {
            Map<String, Long> data = orderDao.revenueByDay(from, to);
            DateTimeFormatter label = DateTimeFormatter.ofPattern(
                    from.getYear() == to.getYear() ? "dd/MM" : "dd/MM/yy");
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                revenue.addValue(data.getOrDefault(d.toString(), 0L), "Doanh thu", d.format(label));
            }
        }
        revenuePanel.setChart(revenueChart(byMonth ? "Doanh thu theo tháng" : "Doanh thu theo ngày",
                revenue, line));

        // Biểu đồ top món
        DefaultCategoryDataset top = new DefaultCategoryDataset();
        for (TopProduct tp : orderDao.topProducts(from, to, 8)) {
            top.addValue(tp.quantity(), "Số lượng", tp.name());
        }
        topPanel.setChart(topChart(top));

        // Lịch sử đơn hàng
        shownOrders = orderDao.findOrders(from, to);
        historyModel.setRowCount(0);
        for (Order o : shownOrders) {
            historyModel.addRow(new Object[]{
                    "#" + o.getId(), o.getCreatedAt().format(DT), o.getCustomerName(),
                    o.getPhone(), o.getAddress(), MoneyUtil.format(o.getTotal())
            });
        }
    }

    /** Đổi chế độ ngày/tháng thì gợi ý khoảng thời gian phù hợp. */
    private void onModeChanged() {
        LocalDate today = LocalDate.now();
        if (modeBox.getSelectedIndex() == 1) {
            fromSpin.setValue(toDate(today.minusMonths(11).withDayOfMonth(1)));
        } else {
            fromSpin.setValue(toDate(today.minusDays(29)));
        }
        toSpin.setValue(toDate(today));
        refresh();
    }

    // ---------------- Dựng giao diện ----------------

    private JPanel buildHistoryPanel() {
        RoundedPanel panel = new RoundedPanel(24, Theme.SURFACE).withBorder(Theme.BORDER);
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Lịch sử đơn hàng");
        title.setFont(Theme.font(Font.BOLD, 16));
        JLabel hint = new JLabel("Bấm vào một đơn để xem lại bill");
        hint.setForeground(Theme.MUTED);
        hint.setFont(Theme.font(Font.PLAIN, 12));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(hint, BorderLayout.EAST);

        Ui.styleTable(historyTable);
        Ui.alignRight(historyTable, 5);
        historyTable.getColumnModel().getColumn(0).setMaxWidth(80);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(130);
        historyTable.getColumnModel().getColumn(4).setPreferredWidth(200);
        historyTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = historyTable.rowAtPoint(e.getPoint());
                if (row >= 0 && row < shownOrders.size()) {
                    Order o = shownOrders.get(row);
                    List<OrderItem> items = orderDao.findItems(o.getId());
                    new BillDialog(SwingUtilities.getWindowAncestor(DashboardPanel.this), o, items)
                            .setVisible(true);
                }
            }
        });
        JScrollPane sp = new JScrollPane(historyTable);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Color.WHITE);

        panel.add(header, BorderLayout.NORTH);
        panel.add(sp, BorderLayout.CENTER);
        return panel;
    }

    private static void addSection(JPanel stack, JPanel section, int height) {
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setPreferredSize(new Dimension(100, height));
        section.setMinimumSize(new Dimension(0, height));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        stack.add(section);
        stack.add(Ui.gap(16));
    }

    private static JPanel wrapChart(ChartPanel chart) {
        RoundedPanel p = new RoundedPanel(24, Theme.SURFACE).withBorder(Theme.BORDER);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(10, 10, 10, 10));
        p.add(chart, BorderLayout.CENTER);
        return p;
    }

    private static ChartPanel newChartPanel(JFreeChart chart) {
        ChartPanel cp = new ChartPanel(chart);
        cp.setMouseWheelEnabled(false);
        cp.setDomainZoomable(false);
        cp.setRangeZoomable(false);
        cp.setPopupMenu(null);
        cp.setOpaque(false);
        return cp;
    }

    // ---------------- Biểu đồ ----------------

    private static JFreeChart revenueChart(String title, DefaultCategoryDataset ds, boolean line) {
        JFreeChart chart = line
                ? ChartFactory.createLineChart(title, null, null, ds, PlotOrientation.VERTICAL, false, true, false)
                : ChartFactory.createBarChart(title, null, null, ds, PlotOrientation.VERTICAL, false, true, false);
        styleChart(chart, false);
        return chart;
    }

    private static JFreeChart topChart(DefaultCategoryDataset ds) {
        JFreeChart chart = ChartFactory.createBarChart("Top món bán chạy", null, null, ds,
                PlotOrientation.HORIZONTAL, false, true, false);
        styleChart(chart, true);
        return chart;
    }

    /** Phong cách tối giản: nền trắng, không viền, lưới mảnh, màu nhấn cam. */
    private static void styleChart(JFreeChart chart, boolean integerAxis) {
        chart.setBackgroundPaint(Color.WHITE);
        chart.getTitle().setFont(Theme.font(Font.BOLD, 15));
        chart.getTitle().setPaint(Theme.TEXT);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setDomainGridlinesVisible(false);
        plot.setRangeGridlinePaint(Theme.BORDER);
        plot.getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        plot.getDomainAxis().setTickLabelFont(Theme.font(Font.PLAIN, 11));
        plot.getDomainAxis().setAxisLineVisible(false);
        plot.getRangeAxis().setTickLabelFont(Theme.font(Font.PLAIN, 11));
        plot.getRangeAxis().setAxisLineVisible(false);
        if (plot.getRangeAxis() instanceof NumberAxis axis) {
            axis.setNumberFormatOverride(new DecimalFormat("#,##0"));
            if (integerAxis) {
                axis.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
            }
        }

        if (plot.getRenderer() instanceof LineAndShapeRenderer r) {
            r.setSeriesPaint(0, Theme.ACCENT);
            r.setSeriesStroke(0, new BasicStroke(2.5f));
            r.setSeriesShapesVisible(0, true);
        } else if (plot.getRenderer() instanceof BarRenderer r) {
            r.setSeriesPaint(0, Theme.ACCENT);
            r.setBarPainter(new StandardBarPainter());
            r.setShadowVisible(false);
            r.setMaximumBarWidth(0.08);
        }
    }

    // ---------------- Tiện ích ngày ----------------

    private static JSpinner dateSpinner(LocalDate initial) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel(toDate(initial), null, null, Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd/MM/yyyy"));
        spinner.setPreferredSize(new Dimension(120, spinner.getPreferredSize().height));
        return spinner;
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate toLocalDate(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // ---------------- Thẻ số liệu ----------------

    /** Thẻ hiển thị một con số nổi bật. */
    private static class StatCard extends RoundedPanel {
        private final JLabel value = new JLabel("0");

        StatCard(String title) {
            super(24, Theme.SURFACE);
            withBorder(Theme.BORDER);
            setLayout(new BorderLayout(0, 6));
            setBorder(new EmptyBorder(16, 20, 16, 20));
            JLabel t = new JLabel(title);
            t.setForeground(Theme.MUTED);
            t.setFont(Theme.font(Font.PLAIN, 13));
            value.setForeground(Theme.TEXT);
            value.setFont(Theme.font(Font.BOLD, 24));
            add(t, BorderLayout.NORTH);
            add(value, BorderLayout.CENTER);
        }

        void setValue(String text) {
            value.setText(text);
            value.setToolTipText(text);
        }
    }
}
