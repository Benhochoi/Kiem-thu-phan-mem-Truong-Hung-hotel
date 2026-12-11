package data.GUI;

import data.*;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.data.category.DefaultCategoryDataset;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class ThongKeGUI extends JFrame {

    // ─── Blue Glass Theme - đồng bộ QuanLyGUI / ThuePhongGUI / TraPhongGUI ───
    private static final Color GRAD_TOP        = new Color(100, 180, 255);
    private static final Color GRAD_BOTTOM     = new Color(20, 110, 210);

    private static final Color TOPBAR_BG       = new Color(18, 60, 130);
    private static final Color TOPBAR_BORDER   = new Color(255, 255, 255, 60);

    private static final Color GLASS_FILL      = new Color(255, 255, 255, 32);
    private static final Color GLASS_FILL_2    = new Color(255, 255, 255, 46);
    private static final Color GLASS_BORDER    = new Color(255, 255, 255, 82);
    private static final Color GLASS_HOVER     = new Color(255, 255, 255, 58);

    private static final Color TEXT_PRIMARY    = Color.WHITE;
    private static final Color TEXT_MUTED      = new Color(220, 235, 255, 205);
    private static final Color TEXT_DIM        = new Color(150, 180, 220);
    private static final Color TEXT_DARK       = new Color(30, 50, 80);

    private static final Color INPUT_BG        = Color.WHITE;
    private static final Color INPUT_BORDER    = new Color(210, 225, 245);
    private static final Color INPUT_READONLY  = new Color(235, 244, 255);

    private static final Color ROW_EVEN        = new Color(245, 249, 255);
    private static final Color ROW_ODD         = new Color(232, 242, 255);
    private static final Color ROW_SELECTED    = new Color(60, 140, 240, 55);

    private static final Color BLUE_DARK       = new Color(18, 60, 130);
    private static final Color BLUE_MAIN       = new Color(60, 140, 240);
    private static final Color BLUE_LIGHT      = new Color(90, 185, 255);
    private static final Color CYAN_MAIN       = new Color(80, 220, 220);
    private static final Color SUCCESS         = new Color(80, 220, 160);
    private static final Color INFO = new Color(90, 185, 255);
    private static final Color ACCENT          = new Color(225, 240, 255);
    private static final Color GREY_CHART      = new Color(145, 160, 180);

    // ─── Giá dịch vụ ─────────────────────────────────────────────────────────
    private static final int PRICE_SAN_BAY = 200_000;
    private static final int PRICE_AN_TRUA = 150_000;
    private static final int PRICE_DO_AN   = 100_000;

    private String vaiTro;
    private Image logoImage;

    public ThongKeGUI(String vaiTro) {
    this();
    this.vaiTro = vaiTro;
}

    // ─── Dropdown options cho biểu đồ lượt khách ─────────────────────────────
    private static final String[] PERIOD_OPTIONS = {
        "Trong 7 ngày gần đây (~1 tuần)",
        "Trong 30 ngày gần đây (~1 tháng)",
        "Trong 90 ngày gần đây (~3 tháng)",
        "Trong 168 ngày gần đây (~6 tháng)",
        "Trong 365 ngày gần đây (~1 năm)",
        "Theo khoảng thời gian đã lọc"
    };

    // ─── Components ──────────────────────────────────────────────────────────
    private JSpinner          spFrom, spTo;
    private DefaultTableModel modelHD;
    private JTable            tableHD;
    private JLabel            lblCount;
    private JLabel            lblTongDoanhThu, lblTongHoaDon, lblTongDichVu, lblTongHangHoa;
    private JPanel            chartsRow;
    private JPanel            checkinSectionWrapper;
    private JComboBox<String> cbPeriod;
    private JLabel            lblCheckinDateRange;
    private DefaultTableModel modelCheckin;
    private JPanel            checkinChartWrapper;
    private JTextField        txtSearch;

    private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy");

    // ─────────────────────────────────────────────────────────────────────────
    public ThongKeGUI() {
        try {
            logoImage = new ImageIcon(getClass().getResource("/images/logo1.png")).getImage();
        } catch (Exception ignored) {
            logoImage = null;
        }
        setTitle("Truong Hung Hotel — Thống Kê Doanh Thu");
        setSize(1160, 720);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        JPanel root = createRootPanel();
        root.add(createHeader(),     BorderLayout.NORTH);
        root.add(createScrollArea(), BorderLayout.CENTER);
        root.add(createButtonRow(),  BorderLayout.SOUTH);

        setContentPane(root);
        initDefaultDateRange();
        applyFilter();
        applyCheckinFilter();
    }

    private JPanel createRootPanel() {
        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                GradientPaint gp = new GradientPaint(
                        0, 0, GRAD_TOP,
                        getWidth(), getHeight(), GRAD_BOTTOM
                );
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(255, 255, 255, 28));
                g2.fillOval(-180, 140, 390, 390);
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fillOval(getWidth() - 300, getHeight() - 250, 400, 400);

                g2.dispose();
            }
        };
        root.setOpaque(false);
        return root;
    }

    // ─── Khởi tạo khoảng ngày mặc định ─────────────────────────────────────
    private void initDefaultDateRange() {
        List<HoaDon> all = HoaDon.xemDanhSachHoaDon();
        Date earliest = all.stream()
            .filter(hd -> HoaDon.DA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan())))
            .map(hd -> toDate(hd.getNgayTraPhong()))
            .filter(Objects::nonNull)
            .min(Date::compareTo)
            .orElse(new Date());
        spFrom.setValue(stripTime(earliest));
        spTo.setValue(endOfDay(new Date()));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // HEADER
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(TOPBAR_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, TOPBAR_BORDER),
            new EmptyBorder(10, 24, 14, 24)));
        header.setPreferredSize(new Dimension(0, 90));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setBackground(TOPBAR_BG);

        JLabel icon = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

                if (logoImage != null) {
                    // Vẽ ảnh logo bo góc mượt mà
                    java.awt.Shape clip = new java.awt.geom.RoundRectangle2D.Float(0, 0, 42, 42, 12, 12);
                    g2.setClip(clip);
                    g2.drawImage(logoImage, 0, 0, 42, 42, null);
                    g2.setClip(null);

                    g2.setColor(new Color(255, 255, 255, 80));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(0, 0, 41, 41, 12, 12);
                } else {
                    g2.setColor(new Color(255, 255, 255, 35));
                    g2.fillRoundRect(0, 0, 42, 42, 12, 12);
                    g2.setColor(new Color(255, 255, 255, 90));
                    g2.drawRoundRect(0, 0, 41, 41, 12, 12);

                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 22));
                    FontMetrics fm = g2.getFontMetrics();
                    String s = "TK";
                    int x = (42 - fm.stringWidth(s)) / 2;
                    int y = (42 + fm.getAscent() - fm.getDescent()) / 2;
                    g2.drawString(s, x, y);
                }
                g2.dispose();
            }
        };
        icon.setPreferredSize(new Dimension(42, 42));

        JPanel textBox = new JPanel();
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.setBackground(TOPBAR_BG);

        JLabel t = new JLabel("Thống Kê Doanh Thu");
        t.setFont(new Font("Serif", Font.BOLD, 22));
        t.setForeground(TEXT_PRIMARY);

        JLabel s = new JLabel("Lọc và phân tích theo khoảng thời gian");
        s.setFont(new Font("SansSerif", Font.PLAIN, 12));
        s.setForeground(TEXT_MUTED);

        textBox.add(t);
        textBox.add(Box.createVerticalStrut(2));
        textBox.add(s);

        left.add(icon);
        left.add(textBox);
        header.add(left, BorderLayout.WEST);

        lblCount = new JLabel("0 hóa đơn");
        lblCount.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblCount.setForeground(TEXT_PRIMARY);
        lblCount.setBackground(new Color(255, 255, 255, 25));
        lblCount.setOpaque(true);
        lblCount.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(255, 255, 255, 90), 1, true),
            new EmptyBorder(6, 14, 6, 14)));
        header.add(lblCount, BorderLayout.EAST);
        return header;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // VÙNG CUỘN
    // ════════════════════════════════════════════════════════════════════════════
    private JScrollPane createScrollArea() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 24, 16, 24));

        body.add(createSectionTitle("🔍  Tìm Kiếm Khách Hàng"));
        body.add(Box.createVerticalStrut(8));
        body.add(createSearchKHPanel());
        body.add(Box.createVerticalStrut(6));

        JPanel tablePanel = createTablePanel();
        tablePanel.setPreferredSize(new Dimension(1100, 220));
        tablePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        body.add(tablePanel);
        body.add(Box.createVerticalStrut(20));

        body.add(createSectionTitle("📊  Thống Kê Theo Khoảng Thời Gian"));
        body.add(Box.createVerticalStrut(8));
        body.add(createDateRangePanel());
        body.add(Box.createVerticalStrut(10));
        body.add(createThongKePanel());
        body.add(Box.createVerticalStrut(14));

        chartsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        chartsRow.setOpaque(false);
        chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 310));
        chartsRow.setPreferredSize(new Dimension(1100, 310));
        body.add(chartsRow);
        body.add(Box.createVerticalStrut(22));

        body.add(createSectionTitle("📅  Biểu Đồ Lượt Khách Đến Checkin"));
        body.add(Box.createVerticalStrut(8));
        body.add(createCheckinSection());
        body.add(Box.createVerticalStrut(16));

        JScrollPane scroll = new JScrollPane(body);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new BlueScrollBarUI());
        return scroll;
    }

    private JPanel createGlassPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(GLASS_FILL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(GLASS_BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);

                g2.dispose();
            }
        };
        panel.setOpaque(false);
        return panel;
    }

    private JPanel createSectionTitle(String title) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(TEXT_PRIMARY);

        JSeparator line = new JSeparator();
        line.setForeground(new Color(255, 255, 255, 75));
        line.setBackground(new Color(255, 255, 255, 75));

        p.add(lbl, BorderLayout.WEST);
        p.add(line, BorderLayout.CENTER);
        return p;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SECTION 1: Tìm kiếm khách hàng
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createSearchKHPanel() {
        JPanel panel = createGlassPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        panel.setBorder(new EmptyBorder(9, 14, 9, 14));

        txtSearch = new JTextField(30);
        styleTextField(txtSearch);
        txtSearch.addActionListener(e -> searchHoaDonByKH());

        JButton btnTim   = createActionButton("Tìm Kiếm",  SUCCESS, Color.WHITE);
        JButton btnClear = createActionButton("Xóa",       ACCENT, new Color(30, 60, 110));
        btnTim.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnTim.addActionListener(e -> searchHoaDonByKH());
        btnClear.addActionListener(e -> { txtSearch.setText(""); applyFilter(); });

        panel.add(makeLabel("Tìm theo mã KH / tên khách hàng:"));
        panel.add(txtSearch);
        panel.add(btnClear);
        panel.add(btnTim);
        return panel;
    }

    private void searchHoaDonByKH() {
        if (modelHD == null) return;
        String q = txtSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { applyFilter(); return; }

        modelHD.setRowCount(0);
        double tongDT = 0, tongDV = 0, tongHH = 0;
        List<HoaDon> all = HoaDon.xemDanhSachHoaDon();
        List<HoaDon> filtered = all.stream().filter(hd -> {
            if (!HoaDon.DA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan()))) return false;
            String maKH  = hd.getKhachHang().getMaKhachHang();
            String hoTen = "";
            try { hoTen = hd.getKhachHang().getHoTen(); } catch (Exception ignored) {}
            return maKH.toLowerCase().contains(q) || hoTen.toLowerCase().contains(q);
        }).collect(Collectors.toList());

        for (HoaDon hd : filtered) {
            addRow(hd);
            tongDT += hd.getTongTien();
            tongDV += hd.getTienDichVu();
            tongHH += hd.getTienHangHoa();
        }

        lblCount.setText(filtered.size() + " hóa đơn đã thanh toán");
        lblTongHoaDon.setText(cardHtml("Tổng hóa đơn", String.valueOf(filtered.size())));
        lblTongDoanhThu.setText(cardHtml("Tổng doanh thu", formatMoney(tongDT)));
        lblTongDichVu.setText(cardHtml("Tổng tiền dịch vụ", formatMoney(tongDV)));
        lblTongHangHoa.setText(cardHtml("Tổng tiền hàng hóa", formatMoney(tongHH)));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SECTION 2: Thanh lọc ngày
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createDateRangePanel() {
        spFrom = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        spTo   = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        styleSpinner(spFrom);
        styleSpinner(spTo);

        JPanel panel = createGlassPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        panel.setBorder(new EmptyBorder(9, 16, 9, 16));

        JButton btnLoc   = createActionButton("Lọc",     SUCCESS, Color.WHITE);
        JButton btnReset = createActionButton("Toàn bộ", ACCENT, new Color(30, 60, 110));
        btnLoc.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnLoc.addActionListener(e -> applyFilter());
        btnReset.addActionListener(e -> { initDefaultDateRange(); applyFilter(); });

        panel.add(makeLabel("Từ ngày:"));
        panel.add(spFrom);
        panel.add(Box.createHorizontalStrut(4));
        panel.add(makeLabel("Đến ngày:"));
        panel.add(spTo);
        panel.add(Box.createHorizontalStrut(12));
        panel.add(btnReset);
        panel.add(btnLoc);
        return panel;
    }

    private JPanel createThongKePanel() {
        JPanel panel = new JPanel(new GridLayout(1, 4, 15, 0));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));

        lblTongHoaDon   = makeCardLabel("Tổng hóa đơn",     "0");
        lblTongDoanhThu = makeCardLabel("Tổng doanh thu",    "0 VND");
        lblTongDichVu   = makeCardLabel("Tổng tiền dịch vụ", "0 VND");
        lblTongHangHoa  = makeCardLabel("Tổng tiền hàng hóa", "0 VND");

        panel.add(wrapCard(lblTongHoaDon));
        panel.add(wrapCard(lblTongDoanhThu));
        panel.add(wrapCard(lblTongDichVu));
        panel.add(wrapCard(lblTongHangHoa));
        return panel;
    }

    private JPanel wrapCard(JLabel lbl) {
        JPanel p = createGlassPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(12, 15, 12, 15));
        p.add(lbl, BorderLayout.CENTER);
        return p;
    }

    private JLabel makeCardLabel(String title, String value) {
        return new JLabel(cardHtml(title, value), SwingConstants.CENTER);
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Bảng hóa đơn
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createTablePanel() {
        modelHD = new DefaultTableModel(new String[]{
            "Mã Hóa Đơn", "Mã KH", "Mã Phòng",
            "Ngày Nhận", "Ngày Trả", "Tiền Phòng", "Dịch Vụ Đã Sử Dụng", "Tổng Tiền"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableHD = new JTable(modelHD);
        styleTable(tableHD);

        int[] widths = {100, 70, 80, 105, 105, 120, 330, 130};
        for (int i = 0; i < widths.length; i++) {
            tableHD.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(tableHD);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBackground(Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        scroll.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new BlueScrollBarUI());

        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SECTION 3: BIỂU ĐỒ LƯỢT KHÁCH ĐẾN CHECKIN
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createCheckinSection() {
        JPanel section = createGlassPanel(null);
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBorder(new EmptyBorder(14, 16, 14, 16));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 620));

        JPanel controlRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controlRow.setOpaque(false);
        controlRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        cbPeriod = new JComboBox<>(PERIOD_OPTIONS);
        cbPeriod.setSelectedIndex(3);
        styleComboBox(cbPeriod);
        cbPeriod.setPreferredSize(new Dimension(280, 32));

        JButton btnXem = createActionButton("Xem", INFO, Color.WHITE);
        btnXem.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnXem.addActionListener(e -> applyCheckinFilter());

        lblCheckinDateRange = makeLabel("");

        controlRow.add(makeLabel("Chọn thời gian:"));
        controlRow.add(cbPeriod);
        controlRow.add(btnXem);
        controlRow.add(Box.createHorizontalStrut(16));
        controlRow.add(lblCheckinDateRange);
        section.add(controlRow);
        section.add(Box.createVerticalStrut(12));

        JPanel tableWrap = buildCheckinStatTable();
        tableWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
        tableWrap.setPreferredSize(new Dimension(1060, 125));
        section.add(tableWrap);
        section.add(Box.createVerticalStrut(12));

        checkinChartWrapper = new JPanel(new BorderLayout());
        checkinChartWrapper.setOpaque(false);
        checkinChartWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        checkinChartWrapper.setPreferredSize(new Dimension(1060, 300));
        section.add(checkinChartWrapper);

        return section;
    }

    private JPanel buildCheckinStatTable() {
        String[] days = {"Thời gian:", "T.2", "T.3", "T.4", "T.5", "T.6", "T.7", "CN", "T/C"};
        String[][] rows = {
            {"Thuê ngày",  "0","0","0","0","0","0","0","0"},
            {"Qua đêm",    "0","0","0","0","0","0","0","0"},
            {"Thuê giờ",   "0","0","0","0","0","0","0","0"}
        };

        modelCheckin = new DefaultTableModel(rows, days) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable tbl = new JTable(modelCheckin);
        tbl.setBackground(Color.WHITE);
        tbl.setForeground(TEXT_DARK);
        tbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tbl.setRowHeight(30);
        tbl.setShowGrid(true);
        tbl.setGridColor(INPUT_BORDER);
        tbl.setIntercellSpacing(new Dimension(1, 1));
        tbl.setFocusable(false);
        tbl.setSelectionBackground(ROW_SELECTED);
        tbl.setSelectionForeground(TEXT_DARK);

        JTableHeader h = tbl.getTableHeader();
        h.setBackground(BLUE_DARK);
        h.setForeground(Color.WHITE);
        h.setFont(new Font("SansSerif", Font.BOLD, 11));
        h.setReorderingAllowed(false);

        tbl.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object val, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);

                setBackground(Color.WHITE);
                setForeground(TEXT_DARK);
                setBorder(new EmptyBorder(3, 10, 3, 10));
                setFont(new Font("SansSerif", Font.PLAIN, 12));
                setHorizontalAlignment(col == 0 ? JLabel.LEFT : JLabel.CENTER);

                if (col == 6 || col == 7) {
                    setBackground(new Color(232, 244, 255));
                    setForeground(new Color(30, 90, 170));
                }
                if (col == 8) {
                    setFont(new Font("SansSerif", Font.BOLD, 12));
                    setForeground(new Color(10, 80, 170));
                }
                if (col == 0) {
                    setFont(new Font("SansSerif", Font.BOLD, 12));
                    setForeground(new Color(60, 90, 130));
                }
                if (sel) {
                    setBackground(ROW_SELECTED);
                    setForeground(TEXT_DARK);
                }

                setText(val == null ? "" : val.toString());
                return this;
            }
        });

        int[] cw = {90, 70, 70, 70, 70, 70, 70, 70, 70};
        for (int i = 0; i < cw.length; i++) {
            tbl.getColumnModel().getColumn(i).setPreferredWidth(cw[i]);
        }

        JScrollPane scroll = new JScrollPane(tbl);
        scroll.setBackground(Color.WHITE);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private void applyCheckinFilter() {
        if (cbPeriod == null || checkinChartWrapper == null) return;

        int idx = cbPeriod.getSelectedIndex();
        Date to   = endOfDay(new Date());
        Date from;

        if (idx == 5) {
            from = stripTime((Date) spFrom.getValue());
            to   = endOfDay((Date) spTo.getValue());
        } else {
            int[] days = {7, 30, 90, 168, 365};
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, -days[idx]);
            from = stripTime(c.getTime());
        }

        lblCheckinDateRange.setText("(" + SDF.format(from) + " – " + SDF.format(to) + ")");

        List<HoaDon> all = HoaDon.xemDanhSachHoaDon();
        final Date fFrom = from, fTo = to;
        List<HoaDon> filtered = all.stream().filter(hd -> {
            Date d = toDate(hd.getNgayNhanPhong());
            return d != null && !d.before(fFrom) && !d.after(fTo);
        }).collect(Collectors.toList());

        int[] thueNgay = new int[7];
        int[] quaDem   = new int[7];
        int[] thueGio  = new int[7];

        for (HoaDon hd : filtered) {
            Date d = toDate(hd.getNgayNhanPhong());
            if (d == null) continue;
            Calendar cal = Calendar.getInstance();
            cal.setTime(d);
            int dow = cal.get(Calendar.DAY_OF_WEEK);
            int idx2 = (dow == Calendar.SUNDAY) ? 6 : (dow - 2);

            Date ngayTra = toDate(hd.getNgayTraPhong());
            if (ngayTra == null) {
                thueNgay[idx2]++;
            } else {
                long diffMs = ngayTra.getTime() - d.getTime();
                long diffH  = diffMs / (1000 * 3600);
                if (diffH <= 6)        thueGio[idx2]++;
                else if (diffH <= 20)  thueNgay[idx2]++;
                else                   quaDem[idx2]++;
            }
        }

        if (modelCheckin != null) {
            int tnTC = 0, qdTC = 0, tgTC = 0;
            for (int i = 0; i < 7; i++) {
                tnTC += thueNgay[i];
                qdTC += quaDem[i];
                tgTC += thueGio[i];
            }

            modelCheckin.setValueAt("Thuê ngày", 0, 0);
            for (int i = 0; i < 7; i++) modelCheckin.setValueAt(String.valueOf(thueNgay[i]), 0, i + 1);
            modelCheckin.setValueAt(String.valueOf(tnTC), 0, 8);

            modelCheckin.setValueAt("Qua đêm", 1, 0);
            for (int i = 0; i < 7; i++) modelCheckin.setValueAt(String.valueOf(quaDem[i]), 1, i + 1);
            modelCheckin.setValueAt(String.valueOf(qdTC), 1, 8);

            modelCheckin.setValueAt("Thuê giờ", 2, 0);
            for (int i = 0; i < 7; i++) modelCheckin.setValueAt(String.valueOf(thueGio[i]), 2, i + 1);
            modelCheckin.setValueAt(String.valueOf(tgTC), 2, 8);
        }

        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        String[] dayLabels = {"T.2","T.3","T.4","T.5","T.6","T.7","CN"};
        for (int i = 0; i < 7; i++) {
            ds.addValue(thueNgay[i], "Thuê ngày", dayLabels[i]);
            ds.addValue(quaDem[i],   "Qua đêm",   dayLabels[i]);
            ds.addValue(thueGio[i],  "Thuê giờ",  dayLabels[i]);
        }

        String xLabel = "Các ngày trong tuần trong "
            + (idx < 5 ? PERIOD_OPTIONS[idx].replaceFirst("Trong ", "").replaceFirst(" gần đây", "")
                       : "khoảng đã lọc")
            + " (" + SDF.format(from) + "–" + SDF.format(to) + ")";

        JFreeChart chart = ChartFactory.createBarChart(
            "Biểu đồ lượt khách đến Checkin",
            xLabel,
            "Lượt thuê",
            ds,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        styleChart(chart, new Color[]{BLUE_MAIN, CYAN_MAIN, GREY_CHART}, false);

        BarRenderer renderer = (BarRenderer) chart.getCategoryPlot().getRenderer();
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new Font("SansSerif", Font.BOLD, 10));
        renderer.setDefaultItemLabelPaint(TEXT_DARK);

        ChartPanel cp = new ChartPanel(chart);
        cp.setBackground(Color.WHITE);

        checkinChartWrapper.removeAll();
        checkinChartWrapper.add(cp, BorderLayout.CENTER);
        checkinChartWrapper.revalidate();
        checkinChartWrapper.repaint();
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Nút trở về
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createButtonRow() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(6, 24, 14, 24));

        JButton btnBack = createActionButton("←  Trở Về", ACCENT, new Color(30, 60, 110));
        btnBack.addActionListener(e -> {
            MenuGUI menuGUI = new MenuGUI(vaiTro);
            menuGUI.setLocationRelativeTo(null);
            menuGUI.setVisible(true);
            dispose();
        });
        panel.add(btnBack);
        return panel;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // LỌC & CẬP NHẬT
    // ════════════════════════════════════════════════════════════════════════════
    private void applyFilter() {
        Date from = stripTime((Date) spFrom.getValue());
        Date to   = endOfDay((Date) spTo.getValue());

        List<HoaDon> all = HoaDon.xemDanhSachHoaDon();
        final Date fFrom = from, fTo = to;
        List<HoaDon> filtered = all.stream().filter(hd -> {
            if (!HoaDon.DA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan()))) return false;
            Date d = toDate(hd.getNgayTraPhong()); // chỉ ghi doanh thu vào ngày đã thanh toán
            return d != null && !d.before(fFrom) && !d.after(fTo);
        }).collect(Collectors.toList());

        modelHD.setRowCount(0);
        double tongDT = 0, tongDV = 0, tongHH = 0;
        for (HoaDon hd : filtered) {
            addRow(hd);
            tongDT += hd.getTongTien();
            tongDV += hd.getTienDichVu();
            tongHH += hd.getTienHangHoa();
        }

        lblCount.setText(filtered.size() + " hóa đơn đã thanh toán");
        lblTongHoaDon.setText(cardHtml("Tổng hóa đơn", String.valueOf(filtered.size())));
        lblTongDoanhThu.setText(cardHtml("Tổng doanh thu", formatMoney(tongDT)));
        lblTongDichVu.setText(cardHtml("Tổng tiền dịch vụ", formatMoney(tongDV)));
        lblTongHangHoa.setText(cardHtml("Tổng tiền hàng hóa", formatMoney(tongHH)));

        chartsRow.removeAll();
        chartsRow.add(buildRevenueChart(filtered, from, to));
        chartsRow.add(buildCheckinTimeChart(filtered, from, to));
        chartsRow.revalidate();
        chartsRow.repaint();
    }

    private JPanel buildRevenueChart(List<HoaDon> filtered, Date from, Date to) {
        Map<String, double[]> grouped = buildGroupedMap(filtered, from, to, false);
        boolean byMonth = isDaySpanOver31(from, to);
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, double[]> e : grouped.entrySet()) {
            double phong = e.getValue()[0] / (byMonth ? 1_000_000.0 : 1_000.0);
            double dv    = e.getValue()[1] / (byMonth ? 1_000_000.0 : 1_000.0);
            ds.addValue(phong, byMonth ? "Tiền Phòng (triệu)" : "Tiền Phòng (nghìn)", e.getKey());
            ds.addValue(dv,    byMonth ? "Dịch Vụ (triệu)"   : "Dịch Vụ (nghìn)",    e.getKey());
        }

        JFreeChart chart = ChartFactory.createBarChart(
            "Biểu Đồ Doanh Thu",
            null,
            byMonth ? "Triệu VND" : "Nghìn VND",
            ds,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );
        styleChart(chart, new Color[]{BLUE_MAIN, CYAN_MAIN}, !byMonth);
        return wrapChart(chart);
    }

    private JPanel buildCheckinTimeChart(List<HoaDon> filtered, Date from, Date to) {
        Map<String, double[]> grouped = buildGroupedMap(filtered, from, to, true);
        boolean byMonth = isDaySpanOver31(from, to);
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, double[]> e : grouped.entrySet()) {
            ds.addValue(e.getValue()[0], "Lượt Checkin", e.getKey());
        }

        JFreeChart chart = ChartFactory.createBarChart(
            "Biểu Đồ Lượt Checkin",
            null,
            "Lượt",
            ds,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );
        styleChart(chart, new Color[]{SUCCESS}, !byMonth);
        return wrapChart(chart);
    }

    private Map<String, double[]> buildGroupedMap(
            List<HoaDon> filtered, Date from, Date to, boolean countMode) {
        boolean byMonth = isDaySpanOver31(from, to);
        Map<String, double[]> map = new LinkedHashMap<>();

        if (byMonth) {
            Calendar c = Calendar.getInstance();
            c.setTime(from);
            c.set(Calendar.DAY_OF_MONTH, 1);
            Calendar end = Calendar.getInstance();
            end.setTime(to);
            while (!c.after(end)) {
                map.put(String.format("%02d/%04d", c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR)),
                        new double[countMode ? 1 : 2]);
                c.add(Calendar.MONTH, 1);
            }
        } else {
            Calendar c = Calendar.getInstance();
            c.setTime(from);
            while (!c.getTime().after(to)) {
                map.put(SDF.format(c.getTime()), new double[countMode ? 1 : 2]);
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
        }

        for (HoaDon hd : filtered) {
            Date d = toDate(countMode ? hd.getNgayNhanPhong() : hd.getNgayTraPhong());
            if (d == null) continue;

            String key;
            if (byMonth) {
                Calendar c = Calendar.getInstance();
                c.setTime(d);
                key = String.format("%02d/%04d", c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR));
            } else {
                key = SDF.format(d);
            }

            double[] v = map.get(key);
            if (v == null) continue;

            if (countMode) {
                v[0]++;
            } else {
                v[0] += hd.getTongTien() - hd.getTienDichVu();
                v[1] += hd.getTienDichVu();
            }
        }
        return map;
    }

    private boolean isDaySpanOver31(Date from, Date to) {
        return (to.getTime() - from.getTime()) > (long) 31 * 24 * 3600 * 1000;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Chart + Table Style
    // ════════════════════════════════════════════════════════════════════════════
    private void styleChart(JFreeChart chart, Color[] barColors, boolean rotateLabels) {
        chart.setBackgroundPaint(Color.WHITE);
        chart.getTitle().setPaint(TEXT_DARK);
        chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 12));

        if (chart.getLegend() != null) {
            chart.getLegend().setBackgroundPaint(Color.WHITE);
            chart.getLegend().setItemPaint(new Color(60, 80, 110));
        }

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(INPUT_BORDER);
        plot.setRangeGridlinePaint(INPUT_BORDER);
        plot.getDomainAxis().setTickLabelPaint(new Color(60, 80, 110));
        plot.getDomainAxis().setTickLabelFont(new Font("SansSerif", Font.PLAIN, 9));
        plot.getDomainAxis().setLabelPaint(new Color(60, 80, 110));
        plot.getRangeAxis().setTickLabelPaint(new Color(60, 80, 110));
        plot.getRangeAxis().setLabelPaint(new Color(60, 80, 110));

        if (rotateLabels) {
            plot.getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        }

        BarRenderer r = (BarRenderer) plot.getRenderer();
        for (int i = 0; i < barColors.length; i++) {
            r.setSeriesPaint(i, barColors[i]);
        }
        r.setBarPainter(new StandardBarPainter());
        r.setShadowVisible(false);
    }

    private JPanel wrapChart(JFreeChart chart) {
        ChartPanel cp = new ChartPanel(chart);
        cp.setBackground(Color.WHITE);

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        p.add(cp, BorderLayout.CENTER);
        return p;
    }

    private void styleTable(JTable table) {
        table.setBackground(Color.WHITE);
        table.setForeground(TEXT_DARK);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(ROW_SELECTED);
        table.setSelectionForeground(TEXT_DARK);
        table.setFocusable(false);
        table.setFillsViewportHeight(true);

        JTableHeader h = table.getTableHeader();
        h.setBackground(BLUE_DARK);
        h.setForeground(Color.WHITE);
        h.setFont(new Font("SansSerif", Font.BOLD, 11));
        h.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(60, 100, 200)));
        h.setReorderingAllowed(false);
        ((DefaultTableCellRenderer) h.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object val, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);

                setBackground(sel ? ROW_SELECTED : (row % 2 == 0 ? ROW_EVEN : ROW_ODD));
                setForeground(TEXT_DARK);
                setBorder(new EmptyBorder(5, 12, 5, 12));
                setFont(new Font("SansSerif", Font.PLAIN, 12));
                setHorizontalAlignment(JLabel.LEFT);

                String text = (val == null || val.toString().isBlank()) ? "—" : val.toString();

                switch (col) {
                    case 0:
                        setFont(new Font("SansSerif", Font.BOLD, 12));
                        setForeground(new Color(20, 90, 180));
                        setText(text);
                        break;
                    case 5:
                        setHorizontalAlignment(JLabel.RIGHT);
                        setForeground(TEXT_DARK);
                        setText(text);
                        break;
                    case 6:
                        setFont(new Font("SansSerif", Font.PLAIN, 11));
                        setForeground(text.equals("Không có dịch vụ") ? TEXT_DIM : new Color(30, 90, 170));
                        setText(text);
                        break;
                    case 7:
                        setFont(new Font("SansSerif", Font.BOLD, 13));
                        setForeground(new Color(10, 80, 170));
                        setHorizontalAlignment(JLabel.RIGHT);
                        setText(text);
                        break;
                    case 3:
                    case 4:
                        setForeground(text.equals("—") ? TEXT_DIM : TEXT_DARK);
                        setText(text);
                        break;
                    default:
                        setText(text);
                }

                if (sel) {
                    setBackground(ROW_SELECTED);
                    setForeground(new Color(10, 60, 140));
                }
                return this;
            }
        });
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Helpers
    // ════════════════════════════════════════════════════════════════════════════
    private void addRow(HoaDon hd) {
        double tienPhong = hd.getTienPhong();
        modelHD.addRow(new Object[]{
            hd.getMaHoaDon(),
            hd.getKhachHang().getMaKhachHang(),
            PhieuThue.layDanhSachPhongHienThi(hd.getMaPhieuThue(), hd.getMaPhong()),
            formatDate(hd.getNgayNhanPhong()),
            formatDate(hd.getNgayTraPhong()),
            formatMoney(tienPhong),
            getDichVuDetail((int) hd.getTienDichVu()),
            formatMoney(hd.getTongTien())
        });
    }

    private String getDichVuDetail(int dv) {
        if (dv <= 0) return "Không có dịch vụ";

        boolean sanBay = (dv == PRICE_SAN_BAY)
                || (dv == PRICE_SAN_BAY + PRICE_AN_TRUA)
                || (dv == PRICE_SAN_BAY + PRICE_DO_AN)
                || (dv == PRICE_SAN_BAY + PRICE_AN_TRUA + PRICE_DO_AN);

        boolean anTrua = (dv == PRICE_AN_TRUA)
                || (dv == PRICE_AN_TRUA + PRICE_DO_AN)
                || (dv == PRICE_SAN_BAY + PRICE_AN_TRUA)
                || (dv == PRICE_SAN_BAY + PRICE_AN_TRUA + PRICE_DO_AN);

        boolean doAn = (dv == PRICE_DO_AN)
                || (dv == PRICE_AN_TRUA + PRICE_DO_AN)
                || (dv == PRICE_SAN_BAY + PRICE_DO_AN)
                || (dv == PRICE_SAN_BAY + PRICE_AN_TRUA + PRICE_DO_AN);

        StringBuilder sb = new StringBuilder();
        if (sanBay) sb.append("✈ Đưa Đón Sân Bay (+200,000 VND)");
        if (anTrua) {
            if (sb.length() > 0) sb.append("   |   ");
            sb.append("🍽 Ăn Trưa Buffet (+150,000 VND)");
        }
        if (doAn) {
            if (sb.length() > 0) sb.append("   |   ");
            sb.append("🍷 Đồ Ăn / Nước Uống (+100,000 VND)");
        }
        return sb.length() > 0 ? sb.toString() : "Dịch vụ khác (" + formatMoney(dv) + ")";
    }

    private String cardHtml(String title, String value) {
        return "<html><center>"
            + "<div style='font-size:11px;color:#dcecff'>" + title + "</div>"
            + "<div style='font-size:18px;color:#ffffff;font-weight:bold;'>" + value + "</div>"
            + "</center></html>";
    }

    private JLabel makeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    private void styleTextField(JTextField field) {
        field.setOpaque(true);
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_DARK);
        field.setCaretColor(TEXT_DARK);
        field.setDisabledTextColor(TEXT_DARK);
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        field.setPreferredSize(new Dimension(0, 32));
        field.setDoubleBuffered(true);
    }

    private void styleComboBox(JComboBox<String> cb) {
        cb.setOpaque(true);
        cb.setBackground(INPUT_BG);
        cb.setForeground(TEXT_DARK);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cb.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        cb.setDoubleBuffered(true);
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                           int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBackground(isSelected ? BLUE_MAIN : Color.WHITE);
                setForeground(isSelected ? Color.WHITE : TEXT_DARK);
                setBorder(new EmptyBorder(4, 10, 4, 10));
                return this;
            }
        });
    }

    private void styleSpinner(JSpinner sp) {
        sp.setEditor(new JSpinner.DateEditor(sp, "dd/MM/yyyy"));
        sp.setPreferredSize(new Dimension(128, 32));
        sp.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        sp.setDoubleBuffered(true);

        JFormattedTextField tf = ((JSpinner.DefaultEditor) sp.getEditor()).getTextField();
        tf.setOpaque(true);
        tf.setBackground(INPUT_BG);
        tf.setForeground(TEXT_DARK);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setCaretColor(TEXT_DARK);
        tf.setBorder(new EmptyBorder(3, 8, 3, 8));
        tf.setHorizontalAlignment(JTextField.CENTER);
        tf.setDoubleBuffered(true);
    }

    private String formatMoney(double v) {
        return String.format("%,.0f VND", v);
    }

    private String formatDate(Object d) {
        if (d == null) return "—";
        try {
            return SDF.format(d);
        } catch (Exception e) {
            return d.toString();
        }
    }

    private Date toDate(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Date) return (Date) obj;
        try {
            return SDF.parse(obj.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private Date stripTime(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    private Date endOfDay(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.set(Calendar.HOUR_OF_DAY, 23);
        c.set(Calendar.MINUTE, 59);
        c.set(Calendar.SECOND, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTime();
    }

    private JButton createActionButton(String text, Color accentColor, Color fg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg = getModel().isRollover()
                        ? new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 80)
                        : new Color(255, 255, 255, 28);

                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

                g2.setColor(getModel().isRollover()
                        ? new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 160)
                        : new Color(255, 255, 255, 75));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

                g2.dispose();
                super.paintComponent(g);
            }
        };

        btn.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 18, 8, 18));
        return btn;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SCROLLBAR
    // ════════════════════════════════════════════════════════════════════════════
    static class BlueScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(100, 150, 220, 160);
            trackColor = new Color(0, 0, 0, 25);
        }

        @Override protected JButton createDecreaseButton(int orientation) { return zeroBtn(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroBtn(); }

        private JButton zeroBtn() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            g2.dispose();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new ThongKeGUI().setVisible(true);
        });
    }
}

