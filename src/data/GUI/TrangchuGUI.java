package data.GUI;


import data.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.sql.*;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;


/**
 * TrangchuGUI – Dashboard tổng quan hệ thống quản lý nhà nghỉ / khách sạn.
 * Dữ liệu thực được tải từ SQL Server qua quanlynhanghi_khachsan.getConnection().
 */
public class TrangchuGUI extends JPanel {


    // ─── Màu sắc ────────────────────────────────────────────────────────────
    private static final Color BG_MAIN      = new Color(0xF4, 0xF6, 0xFA);
    private static final Color BG_WHITE     = Color.WHITE;
    private static final Color BG_HEADER    = new Color(0x1E, 0x3A, 0x5F);   // xanh navy đậm
    private static final Color BG_BANNER    = new Color(0x3A, 0x7B, 0xD5);   // xanh nhạt banner
    private static final Color BG_BANNER2   = new Color(0x6A, 0xA8, 0xE8);
    private static final Color BLUE_PRIMARY = new Color(0x1E, 0x6F, 0xD9);
    private static final Color BLUE_LIGHT   = new Color(0xE8, 0xF2, 0xFF);
    private static final Color GREEN        = new Color(0x27, 0xAE, 0x60);
    private static final Color GREEN_LIGHT  = new Color(0xD4, 0xF5, 0xE3);
    private static final Color ORANGE       = new Color(0xF3, 0x9C, 0x12);
    private static final Color ORANGE_LIGHT = new Color(0xFE, 0xF3, 0xDC);
    private static final Color RED          = new Color(0xE7, 0x4C, 0x3C);
    private static final Color RED_LIGHT    = new Color(0xFD, 0xE8, 0xE7);
    private static final Color TEXT_DARK    = new Color(0x1A, 0x1A, 0x2E);
    private static final Color TEXT_MID     = new Color(0x55, 0x65, 0x80);
    private static final Color TEXT_MUTED   = new Color(0x95, 0xA0, 0xB8);
    private static final Color BORDER_COLOR = new Color(0xE8, 0xEC, 0xF5);
    private static final Color BADGE_BLUE   = new Color(0x4A, 0x90, 0xD9);
    // ─── Font ───────────────────────────────────────────────────────────────
    private static final Font FONT_TITLE  = new Font("SansSerif", Font.BOLD,   22);
    private static final Font FONT_H2     = new Font("SansSerif", Font.BOLD,   15);
    private static final Font FONT_H3     = new Font("SansSerif", Font.BOLD,   13);
    private static final Font FONT_BODY   = new Font("SansSerif", Font.PLAIN,  12);
    private static final Font FONT_SMALL  = new Font("SansSerif", Font.PLAIN,  11);
    private static final Font FONT_NUM_LG = new Font("SansSerif", Font.BOLD,   30);
    private static final Font FONT_NUM_SM = new Font("SansSerif", Font.BOLD,   14);


    // ─── Dữ liệu thực từ SQL ────────────────────────────────────────────────
    private int    soPhongDangThue  = 0;
    private int    tongSoPhong      = 0;
    private int    soPhongTrong     = 0;
    private double doanhThuThang    = 0;
    private int    soNhanVien       = 0;


    // Hoạt động gần đây: {loại, tên KH, phòng, giờ}
    private final List<Object[]> dataHoatDong = new ArrayList<>();


    // Đặt phòng sắp tới: {dayStr, tên KH, loại phòng (mã phòng)}
    private final List<String[]> datHoaDon    = new ArrayList<>();


    private Image bannerImage;
    private String vaitro;


    // ─── Constructor ────────────────────────────────────────────────────────
    public TrangchuGUI() {
        this("USER");
    }

    public TrangchuGUI(String vaitro) {
    this.vaitro = vaitro;


    setLayout(new BorderLayout());
    setBackground(BG_MAIN);


    ImageIcon icon = new ImageIcon("/images/trangchu.png");
    bannerImage = icon.getImage();


    loadDataFromDB();
    buildUI();
    }


    // ════════════════════════════════════════════════════════════════════════
    // LOAD DỮ LIỆU TỪ SQL
    // ════════════════════════════════════════════════════════════════════════
    private void loadDataFromDB() {
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            if (con == null) {
                // Vẫn hiển thị dashboard với dữ liệu mặc định khi CSDL chưa kết nối được.
                return;
            }


            // ── 1. Số phòng đang thuê / tổng / trống ────────────────────
            try (Statement st = con.createStatement()) {
                ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Phong");
                if (rs.next()) tongSoPhong = rs.getInt(1);


                rs = st.executeQuery(
                    "SELECT COUNT(*) FROM Phong WHERE TinhTrang = N'Đang thuê'"
                );
                if (rs.next()) soPhongDangThue = rs.getInt(1);


                soPhongTrong = tongSoPhong - soPhongDangThue;
            }


            // ── 2. Doanh thu tháng hiện tại ─────────────────────────────
            try (PreparedStatement ps = con.prepareStatement(
                "SELECT ISNULL(SUM(TongTien),0) FROM HoaDon " +
                "WHERE TrangThaiThanhToan=N'DA_THANH_TOAN' " +
                "AND MONTH(NgayTraPhong)=MONTH(GETDATE()) " +
                "AND YEAR(NgayTraPhong)=YEAR(GETDATE())"
            )) {
                ResultSet rs = ps.executeQuery();
                if (rs.next()) doanhThuThang = rs.getDouble(1);
            }


            // ── 3. Số nhân viên ──────────────────────────────────────────
            try (Statement st = con.createStatement()) {
                ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM NhanVien");
                if (rs.next()) soNhanVien = rs.getInt(1);
            }


            // ── 4. Hoạt động gần đây (10 hóa đơn mới nhất) ──────────────
            dataHoatDong.clear();
            try (Statement st = con.createStatement()) {
                ResultSet rs = st.executeQuery(
                    "SELECT TOP 10 hd.MaHoaDon, kh.HoTen, hd.MaPhong, " +
                    "       hd.NgayNhanPhong, hd.NgayTraPhong " +
                    "FROM HoaDon hd " +
                    "JOIN KhachHang kh ON hd.MaKhachHang = kh.MaKhachHang " +
                    "ORDER BY hd.NgayNhanPhong DESC"
                );
                SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm");
                while (rs.next()) {
                    Timestamp ngayTra = rs.getTimestamp("NgayTraPhong");
                    Timestamp ngayNhan = rs.getTimestamp("NgayNhanPhong");
                    String loai = (ngayTra == null) ? "Check-in" : "Check-out";
                    String gio  = (ngayNhan != null)
                        ? sdfTime.format(new java.util.Date(ngayNhan.getTime()))
                        : "--:--";
                    dataHoatDong.add(new Object[]{
                        loai,
                        rs.getString("HoTen"),
                        rs.getString("MaPhong"),
                        loai.equals("Check-in") ? BLUE_PRIMARY : ORANGE
                    });
                }
            }


            // ── 5. Đặt phòng sắp tới (hóa đơn chưa trả phòng) ───────────
            datHoaDon.clear();
            try (Statement st = con.createStatement()) {
                ResultSet rs = st.executeQuery(
                    "SELECT TOP 9 pt.MaPhieuThue, pt.MaPhong, kh.HoTen, pt.NgayNhanPhong " +
                    "FROM PhieuThue pt " +
                    "JOIN KhachHang kh ON pt.MaKhachHang = kh.MaKhachHang " +
                    "WHERE pt.TrangThai IN (N'DA_DAT', N'DANG_THUE') " +
                    "AND pt.NgayNhanPhong >= CAST(GETDATE() AS DATE) " +
                    "ORDER BY pt.NgayNhanPhong ASC"
                );
                SimpleDateFormat sdfDay = new SimpleDateFormat("E\ndd", new Locale("vi","VN"));
                while (rs.next()) {
                    Timestamp nn = rs.getTimestamp("NgayNhanPhong");
                    String dayStr = (nn != null)
                        ? sdfDay.format(new java.util.Date(nn.getTime())).toUpperCase()
                        : "?\n?";
                    datHoaDon.add(new String[]{
                        dayStr,
                        rs.getString("HoTen"),
                        "Phòng " + PhieuThue.layDanhSachPhongHienThi(rs.getString("MaPhieuThue"), rs.getString("MaPhong"))
                    });
                }
            }


        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


    private void buildUI() {
        // Scroll toàn bộ nội dung
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(BG_MAIN);
        content.setBorder(new EmptyBorder(0, 0, 24, 0));


        content.add(createTopBar());
        content.add(Box.createVerticalStrut(20));
        content.add(wrap(createBannerPanel()));
        content.add(Box.createVerticalStrut(18));
        content.add(wrap(createCardRow()));
        content.add(Box.createVerticalStrut(18));
        content.add(wrap(createBottomRow()));


        JScrollPane scroll = new JScrollPane(
                content,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(BG_MAIN);
        scroll.getViewport().setBackground(BG_MAIN);
        scroll.getHorizontalScrollBar().setPreferredSize(
                new Dimension(0, 0)
        );
        add(scroll, BorderLayout.CENTER);
    }


    // ════════════════════════════════════════════════════════════════════════
    // TOP BAR – "Hệ Thống Quản Lý" + ngày + 2 nút
    // ════════════════════════════════════════════════════════════════════════
    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(BG_WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
            new EmptyBorder(14, 28, 14, 28)
        ));


        // Tiêu đề + ngày
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(BG_WHITE);


        JLabel lblTitle = new JLabel("Tổng Quan Hệ Thống");
        lblTitle.setFont(FONT_TITLE);
        lblTitle.setForeground(TEXT_DARK);


        JLabel lblSub = new JLabel("Hệ thống quản lý nhà nghỉ / khách sạn – Chúc bạn một ngày làm việc hiệu quả.");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblSub.setForeground(TEXT_DARK);
       
        left.add(lblTitle);
        left.add(Box.createVerticalStrut(3));
        left.add(lblSub);
        // 2 nút
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setBackground(BG_WHITE);
JButton btnRefresh = outlineBtn("↻  Làm mới dữ liệu");
JButton btnDat     = outlineBtn("＋  Đặt phòng mới");


btnRefresh.addActionListener(e -> {
    loadDataFromDB();
    removeAll();
    buildUI();
    revalidate();
    repaint();
});


btnDat.addActionListener(e -> {
    ThuePhongGUI thuePhongGUI = new ThuePhongGUI(vaitro);
    thuePhongGUI.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
    thuePhongGUI.setVisible(true);


    Window currentWindow = SwingUtilities.getWindowAncestor(this);
    if (currentWindow != null) {
        currentWindow.dispose();
    }
});


btnDat.setBackground(BLUE_PRIMARY);
btnDat.setForeground(Color.WHITE);
btnDat.setBorder(new EmptyBorder(8, 18, 8, 18));


        right.add(btnRefresh);
        right.add(btnDat);


        bar.add(left,  BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }


    private JPanel createBannerPanel() {
        String imagePath = "/images/trangchu.png";


        JPanel banner = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);


                int w = getWidth();
                int h = getHeight();
                g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, 20, 20));


                try {
                    java.net.URL imgURL = getClass().getResource(imagePath);
                    if (imgURL != null) {
                        Image image = new ImageIcon(imgURL).getImage();
                        g2.drawImage(image, 0, 0, w, h, this);
                    } else {
                        LinearGradientPaint lgp = new LinearGradientPaint(
                                new Point2D.Float(0, 0), new Point2D.Float(w, 0),
                                new float[]{0f, 1f}, new Color[]{BG_BANNER, BG_BANNER2}
                        );
                        g2.setPaint(lgp);
                        g2.fillRect(0, 0, w, h);
                    }
                } catch (Exception e) {
                    g2.setColor(BG_BANNER);
                    g2.fillRect(0, 0, w, h);
                }
                g2.dispose();
            }
        };
       
        banner.setLayout(new BorderLayout());
        banner.setPreferredSize(new Dimension(0, 140));
        banner.setOpaque(false);


        // Phần ruột chứa chữ "Chào mừng trở lại..."
        JPanel left = new JPanel(new GridLayout(2, 1, 0, 5));
        left.setOpaque(false);
        left.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 0));



        // Phần hiển thị ngày giờ bên phải Banner
        JPanel right = new JPanel(new GridLayout(2, 1, 0, 2));
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(25, 0, 25, 30));


        JLabel lblTime = new JLabel("00:00:00", SwingConstants.RIGHT);
        lblTime.setFont(new Font("Segoe UI", Font.BOLD, 26));
        lblTime.setForeground(Color.WHITE);


        JLabel lblDate = new JLabel("Thứ Hai, 01/01/2026", SwingConstants.RIGHT);
        lblDate.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblDate.setForeground(new Color(230, 240, 255));


        right.add(lblTime);
        right.add(lblDate);


        banner.add(left, BorderLayout.WEST);
        banner.add(right, BorderLayout.EAST);


        javax.swing.Timer timer = new javax.swing.Timer(1000, e -> {
            Calendar cal = Calendar.getInstance();
            lblTime.setText(new SimpleDateFormat("HH:mm:ss").format(cal.getTime()));
            lblDate.setText(new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("vi", "VN")).format(cal.getTime()));
        });
        timer.start();


        return banner;
    }


    // ════════════════════════════════════════════════════════════════════════
    // 4 CARD THỐNG KÊ
    // ════════════════════════════════════════════════════════════════════════
    private JPanel createCardRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 10, 0));
        row.setBackground(BG_MAIN);


        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi","VN"));
        String dtStr  = nf.format((long)(doanhThuThang / 1_000_000)) + " tr.đ";
        String trongBadge = soPhongTrong > 0 ? "Sẵn sàng" : "Hết phòng";


        row.add(makeStatCard("Phòng đang thuê",
            String.valueOf(soPhongDangThue), "/" + tongSoPhong,
            "▲ " + soPhongDangThue + " phòng",
            BLUE_PRIMARY, BLUE_LIGHT, "📋"));
        row.add(makeStatCard("Phòng trống",
            String.valueOf(soPhongTrong), "",
            trongBadge,
            GREEN, GREEN_LIGHT, "🛏"));
        row.add(makeStatCard("Doanh thu tháng",
            dtStr, "",
            "Tháng " + (Calendar.getInstance().get(Calendar.MONTH)+1),
            ORANGE, ORANGE_LIGHT, "💰"));
        row.add(makeStatCard("Nhân viên",
            String.valueOf(soNhanVien), "",
            soNhanVien + " người",
            RED, RED_LIGHT, "👤"));


        return row;
    }


    private JPanel makeStatCard(String title, String num, String unit,
                                 String badge, Color accent, Color accentLight, String icon) {
        JPanel card = new RoundedPanel(14, BG_WHITE);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(18, 18, 18, 18));


        // Top: icon + tiêu đề
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG_WHITE);


        JPanel iconBox = new JPanel();
        iconBox.setBackground(accentLight);
        iconBox.setPreferredSize(new Dimension(36, 36));
        iconBox.setLayout(new GridBagLayout());
        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("SansSerif", Font.PLAIN, 16));
        iconBox.add(iconLbl);
        iconBox.setBorder(new EmptyBorder(4, 4, 4, 4));
        // Rounded icon box
        JPanel iconWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accentLight);
                g2.fillRoundRect(0, 0, 36, 36, 10, 10);
                g2.dispose();
            }
        };
        iconWrap.setBackground(BG_WHITE);
        iconWrap.setPreferredSize(new Dimension(36, 36));
        iconWrap.add(iconLbl);


        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(FONT_SMALL);
        lblTitle.setForeground(TEXT_MID);


        top.add(iconWrap, BorderLayout.WEST);
        top.add(lblTitle, BorderLayout.SOUTH);


        // Số lớn
        JPanel numPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        numPanel.setBackground(BG_WHITE);
        JLabel lblNum = new JLabel(num);
        lblNum.setFont(FONT_NUM_LG);
        lblNum.setForeground(TEXT_DARK);
        numPanel.add(lblNum);
        if (!unit.isEmpty()) {
            JLabel lblUnit = new JLabel(" " + unit);
            lblUnit.setFont(FONT_BODY);
            lblUnit.setForeground(TEXT_MUTED);
            numPanel.add(lblUnit);
        }


        // Badge trạng thái
        JLabel lblBadge = new JLabel(badge);
        lblBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblBadge.setForeground(accent);
        lblBadge.setOpaque(true);
        lblBadge.setBackground(accentLight);
        lblBadge.setBorder(new EmptyBorder(3, 8, 3, 8));


        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBackground(BG_WHITE);
        center.add(Box.createVerticalStrut(10));
        center.add(numPanel);
        center.add(Box.createVerticalStrut(6));
        center.add(lblBadge);


        card.add(top,    BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        return card;
    }


    // ════════════════════════════════════════════════════════════════════════
    // BOTTOM ROW – Hoạt Động Gần Đây (trái) + Đặt Phòng Sắp Tới (phải)
    // ════════════════════════════════════════════════════════════════════════
    private JPanel createBottomRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 10, 0));
        row.setBackground(BG_MAIN);
        row.add(createHoatDongPanel());
        row.add(createDatPhongPanel());
        return row;
    }


    // ── Hoạt động gần đây ──────────────────────────────────────────────────
    private JPanel createHoatDongPanel() {
        JPanel card = new RoundedPanel(14, BG_WHITE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));


        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_WHITE);
        JLabel title = new JLabel("Hoạt động gần đây");
        title.setFont(FONT_H2);
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);


        // Bảng hoạt động
        String[] cols = {"LOẠI", "KHÁCH HÀNG", "PHÒNG"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Object[] row : dataHoatDong) {
            model.addRow(new Object[]{row[0], row[1], row[2]});
        }
        if (dataHoatDong.isEmpty()) {
            model.addRow(new Object[]{"—", "Chưa có dữ liệu", "—"});
        }
        JTable table = new JTable(model);
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_DARK);
        table.setRowHeight(36);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(BG_WHITE);
        table.setSelectionBackground(BLUE_LIGHT);
        table.setSelectionForeground(TEXT_DARK);
        table.setFocusable(false);


        JTableHeader th = table.getTableHeader();
        th.setBackground(BG_MAIN);
        th.setForeground(TEXT_MUTED);
        th.setFont(new Font("SansSerif", Font.BOLD, 10));
        th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        th.setReorderingAllowed(false);
        ((DefaultTableCellRenderer) th.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);


        // Renderer cột LOẠI với màu badge
        table.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean focus, int row, int col) {
                JLabel lbl = new JLabel(" " + val + " ");
                lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
                Color c = "Check-in".equals(val) ? BLUE_PRIMARY : ORANGE;
                Color bg = "Check-in".equals(val) ? BLUE_LIGHT : ORANGE_LIGHT;
                lbl.setForeground(c);
                lbl.setOpaque(true);
                lbl.setBackground(sel ? BLUE_LIGHT : BG_WHITE);
                lbl.setBorder(new EmptyBorder(4, 8, 4, 8));
                // wrap in colored pill
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
                cell.setBackground(sel ? BLUE_LIGHT : BG_WHITE);
                JLabel pill = new JLabel(val.toString()) {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(bg);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                        g2.dispose();
                        super.paintComponent(g);
                    }
                };
                pill.setFont(new Font("SansSerif", Font.BOLD, 11));
                pill.setForeground(c);
                pill.setOpaque(false);
                pill.setBorder(new EmptyBorder(3, 8, 3, 8));
                cell.add(pill);
                return cell;
            }
        });


        // Renderer chung
        DefaultTableCellRenderer cr = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                setBackground(sel ? BLUE_LIGHT : (row % 2 == 0 ? BG_WHITE : new Color(0xF9, 0xFB, 0xFF)));
                setForeground(col == 3 ? TEXT_MUTED : TEXT_DARK);
                setFont(col == 3 ? FONT_SMALL : FONT_BODY);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.getColumnModel().getColumn(1).setCellRenderer(cr);
        table.getColumnModel().getColumn(2).setCellRenderer(cr);


        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);


        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scroll.setBackground(BG_WHITE);
        scroll.getViewport().setBackground(BG_WHITE);


        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }


    // ── Đặt phòng sắp tới ──────────────────────────────────────────────────
    private JPanel createDatPhongPanel() {
        JPanel card = new RoundedPanel(14, BG_WHITE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));


        // Header với badge số lượng
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_WHITE);


        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        headerLeft.setBackground(BG_WHITE);
        JLabel title = new JLabel("Lịch đặt phòng");
        title.setFont(FONT_H2);
        title.setForeground(TEXT_DARK);
        // Badge số lượng từ DB
        JLabel countBadge = new JLabel("  " + datHoaDon.size() + "  ");
        countBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        countBadge.setForeground(Color.WHITE);
        countBadge.setOpaque(true);
        countBadge.setBackground(RED);
        countBadge.setBorder(new EmptyBorder(2, 6, 2, 6));
        headerLeft.add(title);
        headerLeft.add(countBadge);
        header.add(headerLeft, BorderLayout.WEST);


        // Danh sách đặt phòng từ DB
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(BG_WHITE);


        if (datHoaDon.isEmpty()) {
            JLabel empty = new JLabel("Không có đặt phòng sắp tới", SwingConstants.CENTER);
            empty.setForeground(TEXT_MUTED);
            empty.setFont(FONT_BODY);
            empty.setBorder(new EmptyBorder(20, 0, 20, 0));
            listPanel.add(empty);
        } else {
            for (int i = 0; i < datHoaDon.size(); i++) {
                String[] row = datHoaDon.get(i);
                listPanel.add(createBookingRow(row[0], row[1], row[2]));
                if (i < datHoaDon.size() - 1) {
                    JSeparator sep = new JSeparator();
                    sep.setForeground(BORDER_COLOR);
                    sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                    listPanel.add(sep);
                }
            }
        }


        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scroll.setBackground(BG_WHITE);
        scroll.getViewport().setBackground(BG_WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(12);


        card.add(header,  BorderLayout.NORTH);
        card.add(scroll,  BorderLayout.CENTER);
        return card;
    }


    private JPanel createBookingRow(String dayStr, String name, String room) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(BG_WHITE);
        row.setBorder(new EmptyBorder(10, 6, 10, 10));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));


        // Ô ngày (vuông xanh)
        String[] parts = dayStr.split("\n");
        JPanel dayBox = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_BANNER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(parts[0], (getWidth() - fm.stringWidth(parts[0])) / 2, 14);
                g2.setFont(new Font("SansSerif", Font.BOLD, 15));
                fm = g2.getFontMetrics();
                g2.drawString(parts[1], (getWidth() - fm.stringWidth(parts[1])) / 2, 30);
                g2.dispose();
            }
        };
        dayBox.setPreferredSize(new Dimension(44, 38));
        dayBox.setOpaque(false);


        // Tên + phòng
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(BG_WHITE);
        JLabel lblName = new JLabel(name);
        lblName.setFont(FONT_H3);
        lblName.setForeground(TEXT_DARK);
        JLabel lblRoom = new JLabel(room);
        lblRoom.setFont(FONT_SMALL);
        lblRoom.setForeground(TEXT_MUTED);
        info.add(lblName);
        info.add(Box.createVerticalStrut(2));
        info.add(lblRoom);


        // Checkbox trạng thái
        JCheckBox chk = new JCheckBox();
        chk.setBackground(BG_WHITE);
        chk.setFocusPainted(false);


        row.add(dayBox, BorderLayout.WEST);
        row.add(info,   BorderLayout.CENTER);
        row.add(chk,    BorderLayout.EAST);


        // Hover highlight
        row.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                row.setBackground(new Color(0xF0, 0xF5, 0xFF));
                info.setBackground(new Color(0xF0, 0xF5, 0xFF));
                chk.setBackground(new Color(0xF0, 0xF5, 0xFF));
            }
            @Override public void mouseExited(MouseEvent e) {
                row.setBackground(BG_WHITE);
                info.setBackground(BG_WHITE);
                chk.setBackground(BG_WHITE);
            }
        });


        return row;
    }


    // ════════════════════════════════════════════════════════════════════════
    // HELPER COMPONENTS
    // ════════════════════════════════════════════════════════════════════════


    /** Bọc panel trong một wrapper có padding ngang */
    private JPanel wrap(JPanel inner) {
        JPanel w = new JPanel(new BorderLayout());
        w.setBackground(BG_MAIN);
        w.setBorder(new EmptyBorder(0, 12, 0, 12));
        w.add(inner);
        return w;
    }


    private JButton outlineBtn(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BODY);
        btn.setForeground(TEXT_MID);
        btn.setBackground(BG_WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
            new EmptyBorder(8, 16, 8, 16)
        ));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }


    private JLabel linkLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_SMALL);
        lbl.setForeground(BLUE_PRIMARY);
        lbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return lbl;
    }


    // ════════════════════════════════════════════════════════════════════════
    // RoundedPanel – JPanel với góc bo tròn và shadow nhẹ
    // ════════════════════════════════════════════════════════════════════════
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bg;


        RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            this.bg = bg;
            setOpaque(false);
        }


        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Shadow
            g2.setColor(new Color(0, 0, 0, 12));
            g2.fillRoundRect(2, 3, getWidth() - 4, getHeight() - 2, radius, radius);
            // Background
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 2, radius, radius);
            // Border
            g2.setColor(BORDER_COLOR);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 3, getHeight() - 3, radius, radius);
            g2.dispose();
        }
    }


    // ════════════════════════════════════════════════════════════════════════
    // MAIN – chạy standalone để test
    // ════════════════════════════════════════════════════════════════════════
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Trang Chủ – Quản Lý Nhà Nghỉ");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(960, 720);
            frame.setLocationRelativeTo(null);
            frame.add(new TrangchuGUI("Admin"));
            frame.setVisible(true);
        });
    }
}



