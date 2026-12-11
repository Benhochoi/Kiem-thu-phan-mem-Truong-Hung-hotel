package data.GUI;


import data.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;


public class ThuePhongGUI extends JFrame {


    // ─── Blue Glass Theme - giống các màn hình trước ──────────────────────────
    private static final Color GRAD_TOP        = new Color(100, 180, 255);
    private static final Color GRAD_BOTTOM     = new Color(20, 110, 210);


    private static final Color TOPBAR_BG       = new Color(18, 60, 130);
    private static final Color TOPBAR_BORDER   = new Color(255, 255, 255, 60);


    private static final Color GLASS_FILL      = new Color(255, 255, 255, 32);
    private static final Color GLASS_BORDER    = new Color(255, 255, 255, 80);
    private static final Color GLASS_HOVER     = new Color(255, 255, 255, 58);


    private static final Color TEXT_PRIMARY    = Color.WHITE;
    private static final Color TEXT_MUTED      = new Color(220, 235, 255, 200);
    private static final Color TEXT_DIM        = new Color(150, 180, 220);
    private static final Color TEXT_DARK       = new Color(30, 50, 80);


    private static final Color INPUT_BG        = Color.WHITE;
    private static final Color INPUT_BORDER    = new Color(210, 225, 245);
    private static final Color INPUT_READONLY  = new Color(235, 244, 255);


    private static final Color ACCENT          = new Color(225, 240, 255);
    private static final Color SUCCESS         = new Color(80, 220, 160);
    private static final Color DANGER          = new Color(255, 100, 110);
    private static final Color INFO            = new Color(90, 185, 255);


    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");


    // ── Model dịch vụ phụ load từ DB ──────────────────────────────────────────
    /** Lưu thông tin 1 dịch vụ phụ đọc từ bảng DichVuPhu */
    private static class DichVuInfo {
        String maDV;
        String tenDV;
        double donGia;
        JCheckBox checkbox;
        DichVuInfo(String ma, String ten, double gia) {
            this.maDV   = ma;
            this.tenDV  = ten;
            this.donGia = gia;
        }
    }

    /** Danh sách dịch vụ phụ được load từ DB */
    private final List<DichVuInfo> dsDichVu = new ArrayList<>();


    private JPanel pnlPhongGrid;
    private JScrollPane scrollPhong;
    private final Set<String> dsMaPhongDaChon = new LinkedHashSet<>();
    private final Map<String, JToggleButton> nutPhongMap = new LinkedHashMap<>();
    private JComboBox<String> cbMaNhanVien;
    private JComboBox<String> cbLoaiPhong;
    private JTextField txtMaKH;
    private JTextField txtNgayDen;
    private JTextField txtNgayDi;
    private JTextField txtLoaiPhong;
    private JTextField txtGiaPhong;
    private JTextField txtSoDem;
    private JTextField txtTongTien;
    private JTextField txtSoNguoi;
    private JTextField txtTienCoc;   // ← THÊM MỚI: ô nhập tiền cọc


    private String vaiTro;
    private boolean dangTaiDanhSachPhong = false;
    private boolean dangTaiLoaiPhong = false;
    private Image logoImage;


    public ThuePhongGUI(String vaiTro) {
    this();
    this.vaiTro = vaiTro;
}


    public ThuePhongGUI() {
        try {
            logoImage = new ImageIcon(getClass().getResource("/images/logo1.png")).getImage();
        } catch (Exception ignored) {
            logoImage = null;
        }
        setTitle("Truong Hung Hotel — Thuê Phòng");
        setSize(1120, 760);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);


        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}


        // ⚠ PHẢI load dịch vụ phụ TRƯỚC khi build form
        // vì createServicePanel() bên trong createFormCard() cần dsDichVu đã có dữ liệu
        loadDichVuPhu();


        setContentPane(createMainContent());


        loadNhanVien();
        loadLoaiPhong();


        attachDateAndRoomUpdater(txtNgayDen);
        attachDateAndRoomUpdater(txtNgayDi);
        loadPhong();
        updateTotal();
    }


    // ════════════════════════════════════════════════════════════════════════════
    // MAIN LAYOUT
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createMainContent() {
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


                // hiệu ứng nền nhẹ giống glass dashboard
                g2.setColor(new Color(255, 255, 255, 30));
                g2.fillOval(-160, 120, 360, 360);
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillOval(getWidth() - 260, getHeight() - 240, 360, 360);


                g2.dispose();
            }
        };
        root.setOpaque(false);


        root.add(createHeader("Thuê Phòng", "Đặt phòng, chọn ngày đến - ngày đi và đăng ký dịch vụ"), BorderLayout.NORTH);


        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(16, 24, 16, 24));


        JPanel formCard = createFormCard();


        JScrollPane scrollPane = new JScrollPane(formCard);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        scrollPane.getHorizontalScrollBar().setUI(new BlueScrollBarUI());


        wrapper.add(scrollPane, BorderLayout.CENTER);
        root.add(wrapper, BorderLayout.CENTER);


        JPanel bottomPanel = createButtonPanel();
        bottomPanel.setBorder(new EmptyBorder(12, 24, 18, 24));
        bottomPanel.setOpaque(false);
        root.add(bottomPanel, BorderLayout.SOUTH);


        return root;
    }


    private JPanel createFormCard() {
        JPanel formCard = new JPanel(new GridBagLayout()) {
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
        formCard.setOpaque(false);
        formCard.setBorder(new EmptyBorder(24, 32, 24, 32));


        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 16, 0);


        addSectionLabel(formCard, gbc, 0, "THÔNG TIN KHÁCH HÀNG");


        addFormRow(formCard, gbc, 1, "Mã Khách Hàng *");
        txtMaKH = createStyledTextField("Nhập mã KH...");
        addFormField(formCard, gbc, 1, txtMaKH);


        addFormRow(formCard, gbc, 2, "Mã Nhân Viên *");
        cbMaNhanVien = createStyledComboBox();
        addFormField(formCard, gbc, 2, cbMaNhanVien);


        addSectionLabel(formCard, gbc, 3, "THỜI GIAN THUÊ");


        addFormRow(formCard, gbc, 4, "Ngày Đến *");
        txtNgayDen = createStyledTextField("");
        txtNgayDen.setText(LocalDate.now().format(DATE_FMT));
        addFormField(formCard, gbc, 4, txtNgayDen);


        addFormRow(formCard, gbc, 5, "Ngày Đi *");
        txtNgayDi = createStyledTextField("");
        txtNgayDi.setText(LocalDate.now().plusDays(1).format(DATE_FMT));
        addFormField(formCard, gbc, 5, txtNgayDi);


        addFormRow(formCard, gbc, 6, "Số Đêm");
        txtSoDem = createStyledTextField("");
        setReadOnlyField(txtSoDem, INFO);
        addFormField(formCard, gbc, 6, txtSoDem);


        addSectionLabel(formCard, gbc, 7, "THÔNG TIN PHÒNG");


        addFormRow(formCard, gbc, 8, "Loại Phòng");
        cbLoaiPhong = createStyledComboBox();
        cbLoaiPhong.addActionListener(e -> {
            if (!dangTaiLoaiPhong) {
                loadPhong();
            }
        });
        addFormField(formCard, gbc, 8, cbLoaiPhong);


        addFormRow(formCard, gbc, 9, "Phòng Còn Trống *");
        pnlPhongGrid = new JPanel(new GridLayout(0, 3, 8, 8));
        pnlPhongGrid.setOpaque(false);
        pnlPhongGrid.setBorder(new EmptyBorder(8, 8, 8, 8));


        JPanel phongWrap = new JPanel(new BorderLayout(0, 8));
        phongWrap.setOpaque(false);


        JLabel lblHuongDanPhong = new JLabel("Chọn loại phòng ở trên, sau đó bấm trực tiếp vào mã phòng còn trống để chọn hoặc bỏ chọn.");
        lblHuongDanPhong.setFont(new Font("SansSerif", Font.ITALIC, 11));
        lblHuongDanPhong.setForeground(new Color(235, 245, 255));
        phongWrap.add(lblHuongDanPhong, BorderLayout.NORTH);


        scrollPhong = new JScrollPane(pnlPhongGrid);
        scrollPhong.setPreferredSize(new Dimension(0, 170));
        scrollPhong.setBorder(BorderFactory.createLineBorder(INPUT_BORDER));
        scrollPhong.setOpaque(false);
        scrollPhong.getViewport().setOpaque(false);
        scrollPhong.getVerticalScrollBar().setUnitIncrement(16);
        scrollPhong.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        phongWrap.add(scrollPhong, BorderLayout.CENTER);
        addFormField(formCard, gbc, 9, phongWrap);


        addFormRow(formCard, gbc, 10, "Phòng Đã Chọn");
        txtLoaiPhong = createStyledTextField("");
        setReadOnlyField(txtLoaiPhong, TEXT_DARK);
        addFormField(formCard, gbc, 10, txtLoaiPhong);


        addFormRow(formCard, gbc, 11, "Tổng Giá / Đêm");
        txtGiaPhong = createStyledTextField("");
        setReadOnlyField(txtGiaPhong, new Color(30, 90, 170));
        addFormField(formCard, gbc, 11, txtGiaPhong);


        addSectionLabel(formCard, gbc, 12, "DỊCH VỤ PHỤ");
        // Panel dịch vụ sẽ được build sau khi dsDichVu được load (xem loadDichVuPhu)
        JPanel servicePanel = createServicePanel();
        gbc.gridx = 0;
        gbc.gridy = 13;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        formCard.add(servicePanel, gbc);
        gbc.gridwidth = 1;


        addSectionLabel(formCard, gbc, 14, "TỔNG CỘNG");


        addFormRow(formCard, gbc, 15, "Số Người *");
        txtSoNguoi = createStyledTextField("");
        txtSoNguoi.setText("1");
        addFormField(formCard, gbc, 15, txtSoNguoi);


        // ── TIỀN CỌC ─────────────────────────────────────────────────────────
        addFormRow(formCard, gbc, 16, "Tiền Cọc (VND)");
        txtTienCoc = createStyledTextField("0");
        txtTienCoc.setToolTipText("Nhập số tiền cọc khách đã đặt cọc (VD: 500000)");
        addFormField(formCard, gbc, 16, txtTienCoc);


        addFormRow(formCard, gbc, 17, "Tổng Tiền Dự Tính");
        txtTongTien = createStyledTextField("0 VND");
        setReadOnlyField(txtTongTien, new Color(10, 80, 170));
        txtTongTien.setFont(new Font("SansSerif", Font.BOLD, 15));
        addFormField(formCard, gbc, 17, txtTongTien);


        return formCard;
    }


    // ════════════════════════════════════════════════════════════════════════════
    // HEADER
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(TOPBAR_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createMatteBorder(0, 0, 1, 0, TOPBAR_BORDER),
        new EmptyBorder(10, 24, 14, 24)
    ));
        header.setPreferredSize(new Dimension(0, 90));


        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setBackground(TOPBAR_BG);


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
                    g2.setFont(new Font("SansSerif", Font.BOLD, 24));
                    FontMetrics fm = g2.getFontMetrics();
                    String s = "T";
                    int x = (42 - fm.stringWidth(s)) / 2;
                    int y = (42 + fm.getAscent() - fm.getDescent()) / 2;
                    g2.drawString(s, x, y);
                }
                g2.dispose();
            }
        };
        icon.setPreferredSize(new Dimension(42, 42));


        JPanel textArea = new JPanel();
        textArea.setLayout(new BoxLayout(textArea, BoxLayout.Y_AXIS));
        textArea.setBackground(TOPBAR_BG);


        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Serif", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_PRIMARY);


        JLabel lblSubtitle = new JLabel(subtitle);
        lblSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSubtitle.setForeground(TEXT_MUTED);


        textArea.add(lblTitle);
        textArea.add(Box.createVerticalStrut(2));
        textArea.add(lblSubtitle);


        titleRow.add(icon);
        titleRow.add(textArea);
        header.add(titleRow, BorderLayout.WEST);


        JLabel rightLabel = new JLabel("TRUONG HUNG HOTEL");
        rightLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        rightLabel.setForeground(new Color(225, 240, 255));
        header.add(rightLabel, BorderLayout.EAST);


        return header;
    }


    // ════════════════════════════════════════════════════════════════════════════
    // LOAD DỊCH VỤ PHỤ TỪ DB
    // ════════════════════════════════════════════════════════════════════════════
    /**
     * Load dịch vụ phụ từ bảng DichVuPhu. Nếu bảng chưa tồn tại sẽ tạo + insert dữ liệu mẫu
     * rồi tạo lại checkboxes. Gọi TRƯỚC khi build form.
     */
    private void loadDichVuPhu() {
        dsDichVu.clear();
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            // Đảm bảo bảng DichVuPhu tồn tại
            ensureDichVuSchema(con);

            String sql = "SELECT MaDichVu, TenDichVu, DonGia FROM dbo.DichVuPhu "
                       + "WHERE TrangThai = N'Hoat dong' ORDER BY MaDichVu";
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DichVuInfo dv = new DichVuInfo(
                            rs.getString("MaDichVu"),
                            rs.getString("TenDichVu"),
                            rs.getDouble("DonGia")
                    );
                    dsDichVu.add(dv);
                }
            }
        } catch (Exception e) {
            System.err.println("[DichVuPhu] Không load được dịch vụ phụ: " + e.getMessage());
        }
    }


    /**
     * Tạo bảng DichVuPhu và ChiTietDichVuPhieuThue nếu chưa có, đồng thời insert dữ liệu mẫu.
     */
    static void ensureDichVuSchema(Connection con) throws SQLException {
        String createDV =
            "IF OBJECT_ID('dbo.DichVuPhu','U') IS NULL BEGIN "
          + "CREATE TABLE dbo.DichVuPhu ("
          + "MaDichVu   VARCHAR(10)   NOT NULL PRIMARY KEY, "
          + "TenDichVu  NVARCHAR(100) NOT NULL, "
          + "DonGia     DECIMAL(18,2) NOT NULL DEFAULT 0, "
          + "MoTa       NVARCHAR(255) NULL, "
          + "TrangThai  NVARCHAR(20)  NOT NULL DEFAULT N'Hoat dong', "
          + "CONSTRAINT CK_DVP_DonGia CHECK (DonGia >= 0) "
          + "); "
          // Insert dữ liệu mẫu
          + "INSERT INTO dbo.DichVuPhu (MaDichVu, TenDichVu, DonGia, MoTa) VALUES "
          + "('DV001', N'Đưa Đón Sân Bay',      200000, N'Đưa / đón tại sân bay'), "
          + "('DV002', N'Ăn Trưa Buffet',        150000, N'Buffet trưa tại nhà hàng'), "
          + "('DV003', N'Đồ Ăn / Nước Uống',     100000, N'Minibar & đồ ăn phòng'); "
          + "END";

        String createCT =
            "IF OBJECT_ID('dbo.ChiTietDichVuPhieuThue','U') IS NULL BEGIN "
          + "CREATE TABLE dbo.ChiTietDichVuPhieuThue ("
          + "MaPhieuThue   VARCHAR(10)   NOT NULL, "
          + "MaDichVu      VARCHAR(10)   NOT NULL, "
          + "SoLuong       INT           NOT NULL DEFAULT 1, "
          + "DonGiaThoiDiem DECIMAL(18,2) NOT NULL DEFAULT 0, "
          + "CONSTRAINT PK_CTDVPT PRIMARY KEY (MaPhieuThue, MaDichVu), "
          + "CONSTRAINT FK_CTDVPT_PT  FOREIGN KEY (MaPhieuThue) REFERENCES dbo.PhieuThue(MaPhieuThue), "
          + "CONSTRAINT FK_CTDVPT_DV  FOREIGN KEY (MaDichVu)    REFERENCES dbo.DichVuPhu(MaDichVu), "
          + "CONSTRAINT CK_CTDVPT_SL CHECK (SoLuong > 0), "
          + "CONSTRAINT CK_CTDVPT_DG CHECK (DonGiaThoiDiem >= 0) "
          + "); END";

        try (Statement st = con.createStatement()) {
            st.execute(createDV);
            st.execute(createCT);
        }
    }


    // ════════════════════════════════════════════════════════════════════════════
    // SERVICE PANEL  (build động từ dsDichVu)
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createServicePanel() {
        // Số cột: tối thiểu 1, tối đa 3 mỗi hàng
        int cols = dsDichVu.isEmpty() ? 1 : Math.min(3, dsDichVu.size());
        JPanel panel = new JPanel(new GridLayout(0, cols, 12, 8));
        panel.setOpaque(false);

        if (dsDichVu.isEmpty()) {
            JLabel lblEmpty = new JLabel("(Chưa có dịch vụ phụ - kiểm tra bảng DichVuPhu)");
            lblEmpty.setFont(new Font("SansSerif", Font.ITALIC, 12));
            lblEmpty.setForeground(TEXT_MUTED);
            panel.add(lblEmpty);
            return panel;
        }

        ActionListener totalUpdater = e -> updateTotal();
        for (DichVuInfo dv : dsDichVu) {
            JCheckBox cb = createServiceCheckbox(dv.tenDV);
            cb.addActionListener(totalUpdater);
            dv.checkbox = cb;
            String priceStr = String.format(Locale.US, "%,.0f VND", dv.donGia);
            panel.add(wrapServiceCard(cb, priceStr));
        }
        return panel;
    }


    private JCheckBox createServiceCheckbox(String label) {
        JCheckBox cb = new JCheckBox(label);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cb.setForeground(TEXT_DARK);
        cb.setBackground(Color.WHITE);
        cb.setOpaque(false);
        cb.setFocusPainted(false);
        cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return cb;
    }


    private JPanel wrapServiceCard(JCheckBox cb, String price) {
        JPanel card = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);


                Color fill = getMousePosition() != null
                        ? new Color(255, 255, 255, 235)
                        : new Color(255, 255, 255, 215);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);


                g2.setColor(getMousePosition() != null ? new Color(90, 185, 255, 130) : INPUT_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10, 12, 10, 12));


        JLabel priceLabel = new JLabel("+ " + price);
        priceLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        priceLabel.setForeground(new Color(30, 90, 170));


        card.add(cb, BorderLayout.CENTER);
        card.add(priceLabel, BorderLayout.SOUTH);


        MouseAdapter repaintHover = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { card.repaint(); }
            @Override public void mouseExited(MouseEvent e)  { card.repaint(); }
        };
        card.addMouseListener(repaintHover);
        cb.addMouseListener(repaintHover);
        return card;
    }


    // ════════════════════════════════════════════════════════════════════════════
    // BUTTONS
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panel.setOpaque(false);


        JButton btnBack = createActionButton("← Trở Về", ACCENT, new Color(30, 60, 110));
        JButton btnThue = createActionButton("✓  Xác Nhận Thuê Phòng", SUCCESS, Color.WHITE);
        btnThue.setFont(new Font("SansSerif", Font.BOLD, 13));


        btnBack.addActionListener(e -> {
            try {
                MenuGUI menu = new MenuGUI(vaiTro);
                menu.setVisible(true);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            ThuePhongGUI.this.dispose();
        });


        btnThue.addActionListener(e -> handleConfirmThuePhong());


        panel.add(btnBack);
        panel.add(btnThue);
        return panel;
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
        btn.setBorder(new EmptyBorder(9, 24, 9, 24));
        return btn;
    }


    // ════════════════════════════════════════════════════════════════════════════
    // FORM HELPERS
    // ════════════════════════════════════════════════════════════════════════════
    private void addSectionLabel(JPanel p, GridBagConstraints g, int row, String text) {
        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 2;
        g.weightx = 1.0;
        g.insets = new Insets(row == 0 ? 0 : 14, 0, 8, 0);


        JPanel wrap = new JPanel(new BorderLayout(8, 0));
        wrap.setOpaque(false);


        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(TEXT_PRIMARY);
        lbl.setBorder(new EmptyBorder(0, 0, 6, 0));


        JSeparator line = new JSeparator();
        line.setForeground(new Color(255, 255, 255, 70));
        line.setBackground(new Color(255, 255, 255, 70));


        wrap.add(lbl, BorderLayout.WEST);
        wrap.add(line, BorderLayout.CENTER);
        p.add(wrap, g);


        g.gridwidth = 1;
        g.insets = new Insets(0, 0, 16, 0);
    }


    private void addFormRow(JPanel p, GridBagConstraints g, int row, String label) {
        g.gridx = 0;
        g.gridy = row;
        g.weightx = 0;
        g.insets = new Insets(0, 0, 16, 12);


        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(TEXT_MUTED);
        lbl.setPreferredSize(new Dimension(170, 20));
        p.add(lbl, g);
    }


    private void addFormField(JPanel p, GridBagConstraints g, int row, JComponent field) {
        g.gridx = 1;
        g.gridy = row;
        g.weightx = 1.0;
        g.insets = new Insets(0, 0, 16, 0);
        p.add(field, g);
    }


    private JTextField createStyledTextField(String hint) {
        JTextField f = new JTextField();


        // FIX: dùng nền trắng đặc, không dùng alpha để tránh lỗi chữ bị lặp/chồng
        f.setOpaque(true);
        f.setBackground(INPUT_BG);
        f.setForeground(TEXT_DARK);
        f.setCaretColor(TEXT_DARK);
        f.setDisabledTextColor(TEXT_DARK);
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        f.setPreferredSize(new Dimension(0, 36));
        f.setDoubleBuffered(true);


        if (hint != null && !hint.isEmpty()) {
            f.setText(hint);
            f.setForeground(TEXT_DIM);
            f.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    if (f.getText().equals(hint)) {
                        f.setText("");
                        f.setForeground(TEXT_DARK);
                    }
                }


                @Override
                public void focusLost(FocusEvent e) {
                    if (f.getText().trim().isEmpty()) {
                        f.setText(hint);
                        f.setForeground(TEXT_DIM);
                    }
                }
            });
        }
        return f;
    }


    private void setReadOnlyField(JTextField field, Color fg) {
        field.setEditable(false);
        field.setOpaque(true);
        field.setBackground(INPUT_READONLY);
        field.setForeground(fg);
    }


    private JComboBox<String> createStyledComboBox() {
        JComboBox<String> cb = new JComboBox<>();
        cb.setOpaque(true);
        cb.setBackground(INPUT_BG);
        cb.setForeground(TEXT_DARK);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cb.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        cb.setPreferredSize(new Dimension(0, 36));
        cb.setDoubleBuffered(true);


        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                           int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBackground(isSelected ? new Color(60, 140, 240) : Color.WHITE);
                setForeground(isSelected ? Color.WHITE : TEXT_DARK);
                setBorder(new EmptyBorder(4, 10, 4, 10));
                return this;
            }
        });
        return cb;
    }


    private void attachTotalUpdater(JTextField textField) {
        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateTotal(); }
            @Override public void removeUpdate(DocumentEvent e) { updateTotal(); }
            @Override public void changedUpdate(DocumentEvent e) { updateTotal(); }
        });
    }


    // ════════════════════════════════════════════════════════════════════════════
    // DATA
    // ════════════════════════════════════════════════════════════════════════════
    private void loadNhanVien() {
        cbMaNhanVien.removeAllItems();
        for (String maNV : HoaDon.layDanhSachMaNhanVien()) {
            cbMaNhanVien.addItem(maNV);
        }


        if (cbMaNhanVien.getItemCount() == 0) {
            CustomDialog.showInfo(this,
                    "Bảng NhanVien chưa có dữ liệu. Hãy thêm ít nhất 1 nhân viên trước khi thuê phòng.",
                    "Thiếu nhân viên");
        }
    }


    private void loadLoaiPhong() {
        if (cbLoaiPhong == null) return;
        Object selected = cbLoaiPhong.getSelectedItem();
        String selectedText = selected == null ? null : selected.toString();


        dangTaiLoaiPhong = true;
        cbLoaiPhong.removeAllItems();
        cbLoaiPhong.addItem("Tất cả loại phòng");


        Set<String> dsLoaiPhong = new LinkedHashSet<>();
        for (Phong p : Phong.xemDanhSachPhong()) {
            if (p.getLoaiPhong() != null && !p.getLoaiPhong().trim().isEmpty()) {
                dsLoaiPhong.add(p.getLoaiPhong().trim());
            }
        }
        for (String loai : dsLoaiPhong) {
            cbLoaiPhong.addItem(loai);
        }


        if (selectedText != null) {
            for (int i = 0; i < cbLoaiPhong.getItemCount(); i++) {
                if (selectedText.equals(cbLoaiPhong.getItemAt(i))) {
                    cbLoaiPhong.setSelectedIndex(i);
                    break;
                }
            }
        }
        dangTaiLoaiPhong = false;
    }


    private void loadPhong() {
        if (pnlPhongGrid == null) return;
        dangTaiDanhSachPhong = true;
        pnlPhongGrid.removeAll();
        nutPhongMap.clear();


        loaiBoPhongDaChonKhongConHopLe();


        LocalDate[] range = getSelectedDateRangeOrNull();
        String loaiDangChon = cbLoaiPhong == null || cbLoaiPhong.getSelectedItem() == null
                ? "Tất cả loại phòng"
                : cbLoaiPhong.getSelectedItem().toString();
        boolean hienTatCaLoai = loaiDangChon.equalsIgnoreCase("Tất cả loại phòng");


        int soPhongHienThi = 0;
        for (Phong p : Phong.xemDanhSachPhong()) {
            // Chỉ cho đặt các phòng đang trống. Phòng đã thuê/đã đặt/bảo trì/đang dọn sẽ không hiện lên.
            if (!Phong.isTrong(p.getTinhTrang())) continue;


            if (!hienTatCaLoai && !loaiDangChon.equalsIgnoreCase(p.getLoaiPhong() == null ? "" : p.getLoaiPhong().trim())) {
                continue;
            }


            boolean trungLich = range != null && phongBiTrungLich(p.getMaPhong(), range[0], range[1]);
            if (trungLich) continue;


            addPhongButton(p, dsMaPhongDaChon.contains(p.getMaPhong()));
            soPhongHienThi++;
        }


        if (soPhongHienThi == 0) {
            JLabel empty = new JLabel(hienTatCaLoai
                    ? "Không có phòng trống phù hợp trong khoảng ngày đã chọn."
                    : "Không còn phòng trống loại " + loaiDangChon + " trong khoảng ngày đã chọn.");
            empty.setFont(new Font("SansSerif", Font.ITALIC, 13));
            empty.setForeground(TEXT_PRIMARY);
            empty.setBorder(new EmptyBorder(12, 12, 12, 12));
            pnlPhongGrid.add(empty);
        }


        dangTaiDanhSachPhong = false;
        pnlPhongGrid.revalidate();
        pnlPhongGrid.repaint();
        updatePhongInfo();
    }


    private void loaiBoPhongDaChonKhongConHopLe() {
        if (dsMaPhongDaChon.isEmpty()) return;
        LocalDate[] range = getSelectedDateRangeOrNull();
        List<String> canXoa = new ArrayList<>();
        for (String maPhong : dsMaPhongDaChon) {
            Phong p = Phong.timPhong(maPhong);
            if (p == null || !Phong.isTrong(p.getTinhTrang())) {
                canXoa.add(maPhong);
                continue;
            }
            if (range != null && phongBiTrungLich(maPhong, range[0], range[1])) {
                canXoa.add(maPhong);
            }
        }
        dsMaPhongDaChon.removeAll(canXoa);
    }


    private void addPhongButton(Phong p, boolean selected) {
        String maPhong = p.getMaPhong();
        JToggleButton btn = new JToggleButton(
                "<html><div style='text-align:center;'>"
                        + "<b>" + maPhong + "</b><br>"
                        + safeHtml(p.getLoaiPhong()) + "<br>"
                        + String.format(Locale.US, "%,.0f VND", p.getGiaPhong())
                        + "</div></html>"
        ) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);


                boolean checked = isSelected();
                boolean hover = getModel().isRollover();
                Color fill = checked
                        ? new Color(210, 235, 255)
                        : (hover ? new Color(255, 255, 255, 235) : new Color(255, 255, 255, 215));
                Color border = checked
                        ? new Color(30, 120, 220)
                        : (hover ? new Color(90, 185, 255, 150) : INPUT_BORDER);


                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(border);
                g2.setStroke(new BasicStroke(checked ? 2f : 1f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };


        btn.setSelected(selected);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btn.setForeground(TEXT_DARK);
        btn.setHorizontalAlignment(SwingConstants.CENTER);
        btn.setPreferredSize(new Dimension(0, 62));
        btn.setBorder(new EmptyBorder(8, 8, 8, 8));
        btn.addActionListener(e -> setPhongDaChon(maPhong, btn.isSelected()));


        nutPhongMap.put(maPhong, btn);
        pnlPhongGrid.add(btn);
    }


    private String safeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }


    private void setPhongDaChon(String maPhong, boolean selected) {
        if (dangTaiDanhSachPhong || maPhong == null) return;
        if (selected) dsMaPhongDaChon.add(maPhong);
        else dsMaPhongDaChon.remove(maPhong);
        JToggleButton btn = nutPhongMap.get(maPhong);
        if (btn != null && btn.isSelected() != selected) btn.setSelected(selected);
        pnlPhongGrid.repaint();
        updatePhongInfo();
    }


    private List<String> getMaPhongDaChon() {
        return new ArrayList<>(dsMaPhongDaChon);
    }


    private void updatePhongInfo() {
        List<String> rooms = getMaPhongDaChon();
        if (rooms.isEmpty()) {
            txtLoaiPhong.setText(""); txtGiaPhong.setText(""); txtTongTien.setText("0 VND"); return;
        }
        StringBuilder loai = new StringBuilder();
        double tongGiaMotDem = 0;
        for (String maPhong : rooms) {
            Phong p = Phong.timPhong(maPhong);
            if (p == null) continue;
            if (loai.length() > 0) loai.append(", ");
            loai.append(maPhong).append(" - ").append(p.getLoaiPhong());
            tongGiaMotDem += p.getGiaPhong();
        }
        txtLoaiPhong.setText(loai.toString());
        txtGiaPhong.setText(String.format(Locale.US, "%,.0f VND / %d phòng", tongGiaMotDem, rooms.size()));
        updateTotal();
    }


    private void updateTotal() {
        try {
            // Luôn tính và hiển thị số đêm dù chưa chọn phòng
            long soDem = tinhSoDemChoHienThi();
            txtSoDem.setText(String.valueOf(soDem));

            List<String> rooms = getMaPhongDaChon();
            if (rooms.isEmpty()) {
                txtTongTien.setText("0 VND");
                return;
            }
            double giaMotDem = 0;
            for (String room : rooms) {
                Phong p = Phong.timPhong(room);
                if (p != null) giaMotDem += p.getGiaPhong();
            }
            double total = giaMotDem * soDem + tinhTienDichVu();
            txtTongTien.setText(String.format(Locale.US, "%,.0f VND (%d phòng)", total, rooms.size()));
        } catch (Exception e) {
            txtSoDem.setText("0");
            txtTongTien.setText("0 VND");
        }
    }


    // ════════════════════════════════════════════════════════════════════════════
    // CONFIRM
    // ════════════════════════════════════════════════════════════════════════════
    private void handleConfirmThuePhong() {
        String maKH = getCleanText(txtMaKH, "Nhập mã KH...");
        List<String> dsPhong = getMaPhongDaChon();
        String maNhanVien = (String) cbMaNhanVien.getSelectedItem();
        if (maKH.isEmpty()) { showError("Vui lòng nhập Mã Khách Hàng!"); return; }
        if (maNhanVien == null || maNhanVien.trim().isEmpty()) { showError("Vui lòng chọn Mã Nhân Viên!"); return; }
        if (dsPhong.isEmpty()) { showError("Vui lòng bấm chọn ít nhất một phòng còn trống trong danh sách."); return; }

        // ── Kiểm tra Số Người ────────────────────────────────────────────────
        int soNguoi;
        try {
            soNguoi = Integer.parseInt(txtSoNguoi.getText().trim());
            if (soNguoi < 1) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showError("Số Người phải là số nguyên dương (ví dụ: 1, 2, 3...)!");
            txtSoNguoi.requestFocus();
            return;
        }

        // ── Kiểm tra Tiền Cọc ────────────────────────────────────────────────
        BigDecimal tienCocBD;
        try {
            String cocText = txtTienCoc.getText().trim()
                    .replace(",", "").replace(".", "");
            if (cocText.isEmpty()) cocText = "0";
            tienCocBD = new BigDecimal(cocText);
            if (tienCocBD.signum() < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showError("Tiền Cọc phải là số nguyên không âm (VD: 500000)!");
            txtTienCoc.requestFocus();
            return;
        }

        LocalDate ngayDen, ngayDi;
        try { ngayDen=parseDateStrict(txtNgayDen.getText().trim(), "Ngày Đến"); ngayDi=parseDateStrict(txtNgayDi.getText().trim(), "Ngày Đi"); }
        catch (IllegalArgumentException ex) { showError(ex.getMessage()); return; }
        if (!ngayDi.isAfter(ngayDen)) { showError("Ngày đi phải lớn hơn ngày đến."); return; }
        if (!HoaDon.tonTaiMaKhachHang(maKH)) { showError("Không tìm thấy khách hàng có mã: " + maKH); return; }
        if (!HoaDon.tonTaiMaNhanVien(maNhanVien)) { showError("Không tồn tại nhân viên có mã: " + maNhanVien); return; }
        long soDem = Math.max(1, ChronoUnit.DAYS.between(ngayDen, ngayDi));
        double giaMotDem = 0;
        for (String maPhong : dsPhong) {
            Phong p = Phong.timPhong(maPhong);
            if (p == null) { showError("Không tìm thấy phòng: " + maPhong); return; }
            if (!Phong.isTrong(p.getTinhTrang())) {
                showError("Phòng " + maPhong + " không còn trống nên không thể đặt/thuê. Vui lòng tải lại danh sách phòng.");
                loadPhong();
                return;
            }
            giaMotDem += p.getGiaPhong();
        }
        double tienPhong   = giaMotDem * soDem;
        double tienDichVu  = tinhTienDichVu();
        double tongTienDuTinh = tienPhong + tienDichVu;
        String trangThaiPhieu = ngayDen.isAfter(LocalDate.now()) ? PhieuThue.DA_DAT : PhieuThue.DANG_THUE;

        // Danh sách dịch vụ được chọn
        List<DichVuInfo> dsDVChon = new ArrayList<>();
        for (DichVuInfo dv : dsDichVu) {
            if (dv.checkbox != null && dv.checkbox.isSelected()) dsDVChon.add(dv);
        }

        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Đảm bảo schema
                PhieuThue.ensureChiTietSchema(con);
                ensureDichVuSchema(con);

                // Kiểm tra trùng lịch
                for (String maPhong : dsPhong) {
                    if (PhieuThue.phongBiTrungLich(con, maPhong, null, ngayDen, ngayDi)) {
                        con.rollback();
                        showError("Phòng " + maPhong + " đã được đặt/thuê trong khoảng ngày đã chọn.");
                        loadPhong();
                        return;
                    }
                }

                String maPhieuThue = taoMaPhieuThueMoi(con);

                // INSERT PhieuThue – ghi TienCoc từ textbox
                String sqlInsert = "INSERT INTO dbo.PhieuThue "
                        + "(MaPhieuThue,MaKhachHang,MaPhong,MaNhanVien,NgayNhanPhong,NgayTraDuKien,SoNguoi,TienCoc,TrangThai) "
                        + "VALUES (?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = con.prepareStatement(sqlInsert)) {
                    ps.setString(1, maPhieuThue);
                    ps.setString(2, maKH);
                    ps.setString(3, dsPhong.get(0));
                    ps.setString(4, maNhanVien);
                    ps.setDate(5, java.sql.Date.valueOf(ngayDen));
                    ps.setDate(6, java.sql.Date.valueOf(ngayDi));
                    ps.setInt(7, soNguoi);
                    ps.setBigDecimal(8, tienCocBD);   // ← TIỀN CỌC từ textbox
                    ps.setString(9, trangThaiPhieu);
                    ps.executeUpdate();
                }

                // INSERT chi tiết phòng
                PhieuThue.themDanhSachPhong(con, maPhieuThue, dsPhong);

                // INSERT chi tiết dịch vụ phụ đã chọn
                if (!dsDVChon.isEmpty()) {
                    String sqlDV = "INSERT INTO dbo.ChiTietDichVuPhieuThue "
                                 + "(MaPhieuThue, MaDichVu, SoLuong, DonGiaThoiDiem) VALUES (?,?,1,?)";
                    try (PreparedStatement psDV = con.prepareStatement(sqlDV)) {
                        for (DichVuInfo dv : dsDVChon) {
                            psDV.setString(1, maPhieuThue);
                            psDV.setString(2, dv.maDV);
                            psDV.setBigDecimal(3, BigDecimal.valueOf(dv.donGia));
                            psDV.addBatch();
                        }
                        psDV.executeBatch();
                    }
                }

                // Nếu nhận phòng ngay: cập nhật tình trạng phòng & tạo hóa đơn tạm
                String maHoaDon = null;
                if (PhieuThue.DANG_THUE.equals(trangThaiPhieu)) {
                    PhieuThue.capNhatTinhTrangPhong(con, dsPhong, "Đang thuê");
                    maHoaDon = HoaDon.taoMaHoaDonMoi(con);
                    if (!HoaDon.taoHoaDonTamChoPhieuThue(con, maHoaDon, maPhieuThue, maKH,
                            dsPhong.get(0), maNhanVien,
                            java.sql.Date.valueOf(ngayDen), java.sql.Date.valueOf(ngayDi),
                            tienPhong, tienDichVu, tienCocBD.doubleValue()))
                        throw new SQLException("Không tạo được hóa đơn tạm.");
                }

                con.commit();

                // Thông báo thành công
                boolean isDatTruoc = PhieuThue.DA_DAT.equals(trangThaiPhieu);
                String strPhong = String.join(", ", dsPhong);
                String strNgayDen = ngayDen.format(DATE_FMT);
                String strNgayDi = ngayDi.format(DATE_FMT);
                String strSoDem = String.valueOf(soDem);
                String strTienPhong = String.format(Locale.US, "%,.0f VND", tienPhong);
                
                String strDichVu = "";
                if (!dsDVChon.isEmpty()) {
                    StringBuilder sbDV = new StringBuilder();
                    for (int i = 0; i < dsDVChon.size(); i++) {
                        if (i > 0) sbDV.append(", ");
                        sbDV.append(dsDVChon.get(i).tenDV);
                    }
                    sbDV.append(" (" + String.format(Locale.US, "%,.0f VND", tienDichVu) + ")");
                    strDichVu = sbDV.toString();
                }
                
                String strTienCoc = String.format(Locale.US, "%,.0f VND", tienCocBD.doubleValue());
                String strTongTien = String.format(Locale.US, "%,.0f VND", tongTienDuTinh);

                showBookingSuccess(isDatTruoc, maPhieuThue, strPhong, strNgayDen, strNgayDi, strSoDem,
                        strTienPhong, strDichVu, strTienCoc, strTongTien, maHoaDon);
                resetAfterSuccess();
                loadPhong();

            } catch (Exception ex) {
                con.rollback();
                ex.printStackTrace();
                showError("Không lưu được phiếu thuê.\n" + ex.getMessage());
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception e) {
            showError("Lỗi kết nối cơ sở dữ liệu: " + e.getMessage());
        }
    }


    private void attachDateAndRoomUpdater(JTextField textField) {
        textField.getDocument().addDocumentListener(new DocumentListener() {
            private void refresh() {
                updateTotal();
                SwingUtilities.invokeLater(() -> loadPhong());
            }


            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });
    }


    private LocalDate[] getSelectedDateRangeOrNull() {
        try {
            LocalDate ngayDen = LocalDate.parse(txtNgayDen.getText().trim(), DATE_FMT);
            LocalDate ngayDi = LocalDate.parse(txtNgayDi.getText().trim(), DATE_FMT);
            if (!ngayDi.isAfter(ngayDen)) return null;
            return new LocalDate[]{ngayDen, ngayDi};
        } catch (Exception e) {
            return null;
        }
    }


    private boolean phongBiTrungLich(String maPhong, LocalDate ngayDen, LocalDate ngayDi) {
        try (Connection con = quanlynhanghi_khachsan.getConnection()) { return phongBiTrungLich(con, maPhong, ngayDen, ngayDi); }
        catch (Exception e) { System.err.println("Không kiểm tra được lịch phòng: " + e.getMessage()); return false; }
    }


    private boolean phongBiTrungLich(Connection con, String maPhong, LocalDate ngayDen, LocalDate ngayDi) throws SQLException {
        return PhieuThue.phongBiTrungLich(con, maPhong, null, ngayDen, ngayDi);
    }


    private String taoMaPhieuThueMoi(Connection con) throws SQLException {
        String sql = "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaPhieuThue, 3, 20))), 0) + 1 "
                + "FROM PhieuThue WHERE MaPhieuThue LIKE 'PT%'";


        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = 1;
            if (rs.next()) {
                next = rs.getInt(1);
            }
            return String.format("PT%03d", next);
        }
    }


    private void resetAfterSuccess() {
        txtMaKH.setText("Nhập mã KH...");
        txtMaKH.setForeground(TEXT_DIM);
        txtNgayDen.setText(LocalDate.now().format(DATE_FMT));
        txtNgayDi.setText(LocalDate.now().plusDays(1).format(DATE_FMT));
        if (txtSoNguoi != null) txtSoNguoi.setText("1");
        if (txtTienCoc != null) txtTienCoc.setText("0");   // reset tiền cọc
        // Bỏ chọn tất cả dịch vụ phụ
        for (DichVuInfo dv : dsDichVu) {
            if (dv.checkbox != null) dv.checkbox.setSelected(false);
        }
        dsMaPhongDaChon.clear();
        for (JToggleButton btn : nutPhongMap.values()) {
            btn.setSelected(false);
        }
        if (pnlPhongGrid != null) {
            pnlPhongGrid.repaint();
        }
        updatePhongInfo();
        updateTotal();
    }


    private double tinhTienDichVu() {
        double total = 0;
        for (DichVuInfo dv : dsDichVu) {
            if (dv.checkbox != null && dv.checkbox.isSelected()) {
                total += dv.donGia;
            }
        }
        return total;
    }


    private long tinhSoDemChoHienThi() {
        try {
            LocalDate ngayDen = LocalDate.parse(txtNgayDen.getText().trim(), DATE_FMT);
            LocalDate ngayDi = LocalDate.parse(txtNgayDi.getText().trim(), DATE_FMT);
            long soDem = ChronoUnit.DAYS.between(ngayDen, ngayDi);
            return Math.max(1, soDem);
        } catch (Exception e) {
            return 1;
        }
    }


    private LocalDate parseDateStrict(String value, String fieldName) {
        try {
            return LocalDate.parse(value, DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    fieldName + " không hợp lệ. Định dạng đúng là yyyy-MM-dd, ví dụ: 2026-05-05.");
        }
    }


    private String getCleanText(JTextField field, String hint) {
        String value = field.getText() == null ? "" : field.getText().trim();
        if (value.equals(hint)) {
            return "";
        }
        return value;
    }


    private boolean isPhongTrong(String tinhTrang) {
        return Phong.isTrong(tinhTrang);
    }


    private void showError(String msg) {
        CustomDialog.showError(this, msg);
    }


    private void showSuccess(String msg) {
        CustomDialog.showSuccess(this, msg);
    }


    private void showBookingSuccess(boolean isDatTruoc, String maPhieuThue, String dsPhong, String ngayDen,
            String ngayDi, String soDem, String tienPhong, String dichVu, String tienCoc, String tongDuTinh,
            String maHoaDon) {
        BookingSuccessDialog dialog = new BookingSuccessDialog(this, isDatTruoc, maPhieuThue, dsPhong,
                ngayDen, ngayDi, soDem, tienPhong, dichVu, tienCoc, tongDuTinh, maHoaDon);
        dialog.setVisible(true);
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
        SwingUtilities.invokeLater(() -> new ThuePhongGUI().setVisible(true));
    }
}





