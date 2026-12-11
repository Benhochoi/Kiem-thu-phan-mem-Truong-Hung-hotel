package data.GUI;

import data.*;
import java.awt.*;
import java.io.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * TraPhongGUI – Trả Phòng & Xuất Hóa Đơn PDF
 * Giao diện Blue Glass đồng bộ với QuanLyGUI / ThuePhongGUI.
 */
public class TraPhongGUI extends JFrame {

    // ─── Blue Glass Theme ─────────────────────────────────────────────────────
    private static final Color GRAD_TOP        = new Color(100, 180, 255);
    private static final Color GRAD_BOTTOM     = new Color(20, 110, 210);

    private static final Color TOPBAR_BG       = new Color(18, 60, 130);
    private static final Color TOPBAR_BORDER   = new Color(255, 255, 255, 60);

    private static final Color GLASS_FILL      = new Color(255, 255, 255, 32);
    private static final Color GLASS_BORDER    = new Color(255, 255, 255, 80);
    private static final Color GLASS_HOVER     = new Color(255, 255, 255, 58);

    private static final Color TEXT_PRIMARY    = Color.WHITE;
    private static final Color TEXT_MUTED      = new Color(220, 235, 255, 205);
    private static final Color TEXT_DIM        = new Color(150, 180, 220);
    private static final Color TEXT_DARK       = new Color(30, 50, 80);

    private static final Color INPUT_BG        = Color.WHITE;
    private static final Color INPUT_BORDER    = new Color(210, 225, 245);
    private static final Color INPUT_READONLY  = new Color(235, 244, 255);

    private static final Color ACCENT          = new Color(225, 240, 255);
    private static final Color SUCCESS         = new Color(80, 220, 160);
    private static final Color DANGER          = new Color(255, 100, 110);
    private static final Color INFO            = new Color(90, 185, 255);

    private static final double GIA_SAN_BAY = 200_000;
    private static final double GIA_AN_TRUA = 150_000;
    private static final double GIA_DO_AN   = 100_000;

    private JComboBox<String> cbHoaDon;
    private JComboBox<String> cbMaNhanVien;

    private JTextField txtMaKH;
    private JTextField txtMaNVHoaDon;
    private JTextField txtMaPhong;
    private JTextField txtLoaiPhong;
    private JTextField txtGiaPhong;
    private JTextField txtNgayNhan;
    private JTextField txtNgayTra;
    private JTextField txtTienCoc;
    private JTextField txtPhuThu;
    private JTextField txtTongTien;

    private JCheckBox chkSanBay;
    private JCheckBox chkAnTrua;
    private JCheckBox chkDoAnUong;
    private JLabel lblStatus;

    private final List<String> danhSachMaHoaDon = new ArrayList<>();
    private final List<String> danhSachMaNhanVien = new ArrayList<>();
    private boolean dangCapNhatCombo = false;

    // ─── Hàng hóa sử dụng khi trả phòng ───────────────────────────────────────
    private static class HangHoaItem {
        final String maHangHoa;
        final String tenHangHoa;
        final double dongiaBan;
        int soLuong;
        int tonKho;

        HangHoaItem(String maHangHoa, String tenHangHoa, double dongiaBan, int soLuong, int tonKho) {
            this.maHangHoa = maHangHoa;
            this.tenHangHoa = tenHangHoa;
            this.dongiaBan = dongiaBan;
            this.soLuong = soLuong;
            this.tonKho = tonKho;
        }

        double thanhTien() {
            return dongiaBan * soLuong;
        }
    }

    private final List<HangHoaItem> danhSachHangHoaDaSuDung = new ArrayList<>();
    private double tienHangHoaDaChon = 0;
    private DefaultTableModel modelHangHoaChon;
    private JTable tblHangHoaChon;
    private JLabel lblTongHangHoa;

    private String vaiTro;
    private Image logoImage;

    public TraPhongGUI(String vaiTro) {
    this();
    this.vaiTro = vaiTro;
}

    public TraPhongGUI() {
        try {
            logoImage = new ImageIcon(getClass().getResource("/images/logo1.png")).getImage();
        } catch (Exception ignored) {
            logoImage = null;
        }
        setTitle("Trường Hưng Hotel — Trả Phòng");
        setSize(980, 820);
        setMinimumSize(new Dimension(820, 700));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        setContentPane(createMainContent());

        loadNhanVienTuCSDL();
        loadHoaDonTuCSDL();
        cauHinhGoiyHoaDon();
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

                g2.setColor(new Color(255, 255, 255, 28));
                g2.fillOval(-160, 130, 360, 360);
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fillOval(getWidth() - 280, getHeight() - 250, 380, 380);

                g2.dispose();
            }
        };
        root.setOpaque(false);
        root.add(createHeader(), BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 24, 16, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 14, 0);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.weighty = 0;
        content.add(createHoaDonSelector(), gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0.46;
        gbc.insets = new Insets(0, 0, 14, 8);
        content.add(createPhongInfoCard(), gbc);

        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 0.54;
        gbc.insets = new Insets(0, 8, 14, 0);
        content.add(createDichVuCard(), gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 14, 0);
        content.add(createSummaryCard(), gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 0, 0, 0);
        content.add(createButtonRow(), gbc);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new BlueScrollBarUI());

        root.add(scroll, BorderLayout.CENTER);
        return root;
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

    // ════════════════════════════════════════════════════════════════════════════
    // HEADER
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(TOPBAR_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TOPBAR_BORDER),
                new EmptyBorder(10, 24, 14, 24)
        ));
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
                    g2.setFont(new Font("SansSerif", Font.BOLD, 24));
                    FontMetrics fm = g2.getFontMetrics();
                    String s = "P";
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

        JLabel title = new JLabel("Trả Phòng");
        title.setFont(new Font("Serif", Font.BOLD, 22));
        title.setForeground(TEXT_PRIMARY);

        JLabel sub = new JLabel("Hoàn tất lưu trú, cập nhật hóa đơn và chuyển phòng về trạng thái trống");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(TEXT_MUTED);

        textArea.add(title);
        textArea.add(Box.createVerticalStrut(2));
        textArea.add(sub);

        left.add(icon);
        left.add(textArea);
        header.add(left, BorderLayout.WEST);

        lblStatus = new JLabel("Chưa chọn hóa đơn");
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblStatus.setForeground(TEXT_PRIMARY);
        lblStatus.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 90), 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        lblStatus.setBackground(new Color(255, 255, 255, 25));
        lblStatus.setOpaque(true);
        header.add(lblStatus, BorderLayout.EAST);

        return header;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SELECTOR
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createHoaDonSelector() {
        JPanel panel = createGlassPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 10, 10);

        JLabel lblHoaDon = createSmallLabel("Gõ / Chọn Hóa Đơn Cần Trả:");
        lblHoaDon.setPreferredSize(new Dimension(190, 24));
        g.gridx = 0;
        g.gridy = 0;
        g.weightx = 0;
        panel.add(lblHoaDon, g);

        cbHoaDon = new JComboBox<>();
        cbHoaDon.setEditable(true);
        styleComboBox(cbHoaDon);
        g.gridx = 1;
        g.gridy = 0;
        g.weightx = 1.0;
        panel.add(cbHoaDon, g);

        JButton btnReload = createActionButton("↻  Tải từ CSDL", INFO, Color.WHITE);
        btnReload.setPreferredSize(new Dimension(140, 36));
        btnReload.addActionListener(e -> {
            loadNhanVienTuCSDL();
            loadHoaDonTuCSDL();
            CustomDialog.showInfo(this,
                    "Đã cập nhật danh sách hóa đơn và nhân viên từ cơ sở dữ liệu.",
                    "Cập nhật CSDL");
        });

        g.gridx = 2;
        g.gridy = 0;
        g.weightx = 0;
        g.insets = new Insets(0, 0, 10, 0);
        panel.add(btnReload, g);

        JLabel lblNV = createSmallLabel("Mã Nhân Viên Xử Lý:");
        lblNV.setPreferredSize(new Dimension(190, 24));
        g.gridx = 0;
        g.gridy = 1;
        g.weightx = 0;
        g.insets = new Insets(0, 0, 0, 10);
        panel.add(lblNV, g);

        cbMaNhanVien = new JComboBox<>();
        styleComboBox(cbMaNhanVien);
        g.gridx = 1;
        g.gridy = 1;
        g.weightx = 1.0;
        panel.add(cbMaNhanVien, g);

        JLabel note = new JLabel("Nhấn Enter sau khi gõ mã hóa đơn để chọn kết quả gần đúng nhất.");
        note.setFont(new Font("SansSerif", Font.PLAIN, 10));
        note.setForeground(TEXT_MUTED);
        g.gridx = 2;
        g.gridy = 1;
        g.weightx = 0;
        g.insets = new Insets(0, 0, 0, 0);
        panel.add(note, g);

        return panel;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // INFO CARDS
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createPhongInfoCard() {
        JPanel card = createGlassPanel(new GridBagLayout());
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 12, 0);

        addCardSectionTitle(card, g, 0, "CHI TIẾT HÓA ĐƠN / PHÒNG");

        txtMaKH       = addCardField(card, g, 1, "Mã Khách Hàng", true);
        txtMaNVHoaDon = addCardField(card, g, 2, "Mã Nhân Viên", true);
        txtMaPhong    = addCardField(card, g, 3, "Mã Phòng", true);
        txtLoaiPhong  = addCardField(card, g, 4, "Loại Phòng", true);
        txtGiaPhong   = addCardField(card, g, 5, "Giá Phòng / Đêm", true);
        txtGiaPhong.setForeground(new Color(30, 90, 170));
        txtNgayNhan   = addCardField(card, g, 6, "Ngày Nhận", true);
        txtNgayTra    = addCardField(card, g, 7, "Ngày Trả HĐ", true);
        txtTienCoc    = addCardField(card, g, 8, "Tiền Cọc", true);
        txtTienCoc.setForeground(new Color(180, 100, 20));
        txtPhuThu     = addCardField(card, g, 9, "Phụ Thu", true);
        txtPhuThu.setForeground(new Color(180, 40, 40));

        return card;
    }
    private JPanel createDichVuCard() {
        JPanel card = createGlassPanel(new GridBagLayout());
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 10, 0);
        g.weightx = 1.0;

        addCardSectionTitle(card, g, 0, "DỊCH VỤ ĐÃ ĐĂNG KÝ");

        chkSanBay   = addReadonlyCheck(card, g, 1, "✈  Đưa Đón Sân Bay", "+200,000 VND");
        chkAnTrua   = addReadonlyCheck(card, g, 2, "🍽  Ăn Trưa Buffet", "+150,000 VND");
        chkDoAnUong = addReadonlyCheck(card, g, 3, "🍷  Đồ Ăn / Nước Uống", "+100,000 VND");

        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 2;
        g.insets = new Insets(4, 0, 8, 0);
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(255, 255, 255, 65));
        sep.setBackground(new Color(255, 255, 255, 65));
        card.add(sep, g);

        addCardSectionTitle(card, g, 5, "HÀNG HÓA / MINIBAR ĐÃ SỬ DỤNG");

        JPanel toolRow = new JPanel(new BorderLayout(8, 0));
        toolRow.setOpaque(false);

        JTextField txtTimHangHoa = new JTextField();
        txtTimHangHoa.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txtTimHangHoa.setForeground(TEXT_DARK);
        txtTimHangHoa.setCaretColor(TEXT_DARK);
        txtTimHangHoa.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        txtTimHangHoa.setToolTipText("Nhập mã hoặc tên hàng hóa rồi bấm Thêm");

        JButton btnThemHH = createActionButton("+ Thêm hàng", SUCCESS, Color.WHITE);
        btnThemHH.setPreferredSize(new Dimension(120, 32));

        toolRow.add(txtTimHangHoa, BorderLayout.CENTER);
        toolRow.add(btnThemHH, BorderLayout.EAST);

        g.gridx = 0;
        g.gridy = 6;
        g.gridwidth = 2;
        g.insets = new Insets(0, 0, 8, 0);
        card.add(toolRow, g);

        modelHangHoaChon = new DefaultTableModel(
                new Object[]{"Mã", "Tên hàng", "SL", "Đơn giá", "Thành tiền"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblHangHoaChon = new JTable(modelHangHoaChon);
        tblHangHoaChon.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tblHangHoaChon.setRowHeight(26);
        tblHangHoaChon.setForeground(TEXT_DARK);
        tblHangHoaChon.setBackground(new Color(255, 255, 255, 232));
        tblHangHoaChon.setSelectionBackground(new Color(60, 140, 240));
        tblHangHoaChon.setSelectionForeground(Color.WHITE);
        tblHangHoaChon.setShowGrid(true);
        tblHangHoaChon.setGridColor(new Color(220, 232, 248));
        tblHangHoaChon.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        tblHangHoaChon.getTableHeader().setForeground(TEXT_DARK);
        tblHangHoaChon.getTableHeader().setBackground(new Color(235, 245, 255));
        tblHangHoaChon.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tblHangHoaChon.getColumnModel().getColumn(0).setPreferredWidth(70);
        tblHangHoaChon.getColumnModel().getColumn(1).setPreferredWidth(145);
        tblHangHoaChon.getColumnModel().getColumn(2).setPreferredWidth(42);
        tblHangHoaChon.getColumnModel().getColumn(3).setPreferredWidth(88);
        tblHangHoaChon.getColumnModel().getColumn(4).setPreferredWidth(105);

        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        tblHangHoaChon.getColumnModel().getColumn(2).setCellRenderer(center);

        JScrollPane scrollHH = new JScrollPane(tblHangHoaChon);
        scrollHH.setPreferredSize(new Dimension(0, 150));
        scrollHH.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1, true));
        scrollHH.getViewport().setBackground(new Color(255, 255, 255, 232));
        scrollHH.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        scrollHH.getHorizontalScrollBar().setUI(new BlueScrollBarUI());

        g.gridx = 0;
        g.gridy = 7;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1.0;
        g.insets = new Insets(0, 0, 8, 0);
        card.add(scrollHH, g);

        JButton btnSuaSL = createActionButton("Sửa SL", INFO, Color.WHITE);
        JButton btnXoaHH = createActionButton("Xóa hàng", DANGER, Color.WHITE);

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftButtons.setOpaque(false);
        leftButtons.add(btnSuaSL);
        leftButtons.add(btnXoaHH);

        lblTongHangHoa = new JLabel("Hàng hóa: 0 VND");
        lblTongHangHoa.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTongHangHoa.setForeground(new Color(255, 240, 140));
        lblTongHangHoa.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel bottomRow = new JPanel(new BorderLayout(8, 0));
        bottomRow.setOpaque(false);
        bottomRow.add(leftButtons, BorderLayout.WEST);
        bottomRow.add(lblTongHangHoa, BorderLayout.EAST);

        g.gridx = 0;
        g.gridy = 8;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weighty = 0;
        g.insets = new Insets(0, 0, 0, 0);
        card.add(bottomRow, g);

        Runnable openDialog = () -> hienThiDialogChonHangHoa(txtTimHangHoa.getText().trim());
        btnThemHH.addActionListener(e -> openDialog.run());
        txtTimHangHoa.addActionListener(e -> openDialog.run());

        btnXoaHH.addActionListener(e -> {
            int row = tblHangHoaChon.getSelectedRow();
            if (row < 0) {
                CustomDialog.showInfo(this, "Vui lòng chọn hàng hóa cần xóa!", "Chưa chọn");
                return;
            }
            int modelRow = tblHangHoaChon.convertRowIndexToModel(row);
            danhSachHangHoaDaSuDung.remove(modelRow);
            capNhatBangHangHoa();
        });

        btnSuaSL.addActionListener(e -> suaSoLuongHangHoaDangChon());

        return card;
    }

    private JCheckBox addReadonlyCheck(JPanel panel, GridBagConstraints g, int row, String label, String cost) {
        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 2;

        JPanel rowPanel = new JPanel(new BorderLayout(8, 0)) {
            @Override
            protected void paintComponent(Graphics gr) {
                Graphics2D g2 = (Graphics2D) gr.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 215));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(INPUT_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        rowPanel.setOpaque(false);
        rowPanel.setBorder(new EmptyBorder(9, 10, 9, 10));

        JCheckBox cb = new JCheckBox(label);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cb.setForeground(TEXT_DARK);
        cb.setOpaque(false);
        cb.setEnabled(false);
        cb.setFocusPainted(false);

        JLabel costLbl = new JLabel(cost);
        costLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        costLbl.setForeground(new Color(30, 90, 170));

        rowPanel.add(cb, BorderLayout.CENTER);
        rowPanel.add(costLbl, BorderLayout.EAST);
        panel.add(rowPanel, g);

        g.gridwidth = 1;
        return cb;
    }

    private JPanel createSummaryCard() {
        JPanel card = new JPanel(new BorderLayout(20, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(new Color(255, 255, 255, 46));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(new Color(255, 255, 255, 120));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);

                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel lbl = new JLabel("TỔNG TIỀN THANH TOÁN");
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(TEXT_PRIMARY);

        txtTongTien = new JTextField("—");
        txtTongTien.setEditable(false);
        txtTongTien.setOpaque(false);
        txtTongTien.setForeground(Color.WHITE);
        txtTongTien.setFont(new Font("Serif", Font.BOLD, 25));
        txtTongTien.setBorder(null);
        txtTongTien.setHorizontalAlignment(JTextField.RIGHT);

        card.add(lbl, BorderLayout.WEST);
        card.add(txtTongTien, BorderLayout.EAST);

        return card;
    }

    private JPanel createButtonRow() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panel.setOpaque(false);

        JButton btnBack = createActionButton("←  Trở Về", ACCENT, new Color(30, 60, 110));
        JButton btnTra  = createActionButton("✓  Thanh Toán & Xuất Hóa Đơn", SUCCESS, Color.WHITE);
        btnTra.setFont(new Font("SansSerif", Font.BOLD, 13));

        btnBack.addActionListener(e -> {
            try {
                new MenuGUI(vaiTro).setVisible(true);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            dispose();
        });

        // Chỉ có một nút chính: thanh toán thành công rồi mới xuất hóa đơn.
        // Không cho in hóa đơn trước khi thanh toán để tránh sai nghiệp vụ.
        btnTra.addActionListener(e -> xuLyTraPhong());

        panel.add(btnBack);
        panel.add(btnTra);

        return panel;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // AUTOCOMPLETE HÓA ĐƠN
    // ════════════════════════════════════════════════════════════════════════════
    private void cauHinhGoiyHoaDon() {
        JTextField editor = getComboEditorTextField();
        if (editor == null) return;

        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { goiYHoaDonTheoText(); }
            @Override public void removeUpdate(DocumentEvent e) { goiYHoaDonTheoText(); }
            @Override public void changedUpdate(DocumentEvent e) { goiYHoaDonTheoText(); }
        });

        editor.addActionListener(e -> chonHoaDonGanDungNhat());

        cbHoaDon.addActionListener(e -> {
            if (dangCapNhatCombo) return;
            Object selected = cbHoaDon.getSelectedItem();
            if (selected != null) {
                String maHD = selected.toString().trim();
                if (!maHD.isEmpty() && danhSachMaHoaDon.contains(maHD)) {
                    loadChiTietHoaDon(maHD);
                }
            }
        });
    }

    private void goiYHoaDonTheoText() {
        if (dangCapNhatCombo) return;

        JTextField editor = getComboEditorTextField();
        if (editor == null) return;

        SwingUtilities.invokeLater(() -> {
            if (dangCapNhatCombo) return;

            String typed = editor.getText().trim();
            List<String> suggestions = layGoiYHoaDon(typed);

            dangCapNhatCombo = true;
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();

            for (String item : suggestions) {
                model.addElement(item);
            }

            cbHoaDon.setModel(model);
            cbHoaDon.setSelectedItem(typed);
            editor.setText(typed);
            editor.setCaretPosition(editor.getText().length());

            dangCapNhatCombo = false;

            if (editor.hasFocus() && model.getSize() > 0) {
                cbHoaDon.showPopup();
            }

            if (danhSachMaHoaDon.contains(typed)) {
                loadChiTietHoaDon(typed);
            }
        });
    }

    private void chonHoaDonGanDungNhat() {
        JTextField editor = getComboEditorTextField();
        if (editor == null) return;

        String typed = editor.getText().trim();
        String best = timMaHoaDonGanDungNhat(typed);

        if (best == null) {
            showError("Không tìm thấy hóa đơn gần đúng với: " + typed);
            return;
        }

        dangCapNhatCombo = true;
        cbHoaDon.setSelectedItem(best);
        editor.setText(best);
        dangCapNhatCombo = false;

        loadChiTietHoaDon(best);
    }

    private List<String> layGoiYHoaDon(String input) {
        String keyword = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        List<String> copy = new ArrayList<>(danhSachMaHoaDon);

        if (keyword.isEmpty()) {
            return copy;
        }

        copy.sort(Comparator.comparingInt(ma -> scoreHoaDon(ma, keyword)));

        List<String> result = new ArrayList<>();
        for (String ma : copy) {
            String low = ma.toLowerCase(Locale.ROOT);
            if (low.contains(keyword) || scoreHoaDon(ma, keyword) < 1000 + Math.max(3, keyword.length())) {
                result.add(ma);
            }
            if (result.size() >= 12) break;
        }

        return result.isEmpty() ? copy.subList(0, Math.min(8, copy.size())) : result;
    }

    private String timMaHoaDonGanDungNhat(String input) {
        if (danhSachMaHoaDon.isEmpty()) return null;

        String keyword = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        if (keyword.isEmpty()) {
            return danhSachMaHoaDon.get(0);
        }

        return danhSachMaHoaDon.stream()
                .min(Comparator.comparingInt(ma -> scoreHoaDon(ma, keyword)))
                .orElse(null);
    }

    private int scoreHoaDon(String ma, String keyword) {
        String low = ma.toLowerCase(Locale.ROOT);

        if (low.equals(keyword)) return 0;
        if (low.startsWith(keyword)) return 10 + Math.abs(low.length() - keyword.length());
        if (low.contains(keyword)) return 100 + low.indexOf(keyword);

        return 1000 + levenshtein(low, keyword);
    }

    private int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }

        return dp[a.length()][b.length()];
    }

    private JTextField getComboEditorTextField() {
        if (cbHoaDon == null || cbHoaDon.getEditor() == null) return null;
        Component comp = cbHoaDon.getEditor().getEditorComponent();
        return comp instanceof JTextField ? (JTextField) comp : null;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // DATA LOGIC
    // ════════════════════════════════════════════════════════════════════════════
    private void loadNhanVienTuCSDL() {
        danhSachMaNhanVien.clear();
        cbMaNhanVien.removeAllItems();

        String sql = "SELECT MaNhanVien FROM NhanVien ORDER BY MaNhanVien";

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String maNV = rs.getString("MaNhanVien");
                if (maNV != null && !maNV.trim().isEmpty()) {
                    danhSachMaNhanVien.add(maNV.trim());
                    cbMaNhanVien.addItem(maNV.trim());
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            showError("Lỗi tải danh sách nhân viên từ CSDL:\n" + e.getMessage());
        }

        if (cbMaNhanVien.getItemCount() == 0) {
            lblStatus.setText("Chưa có nhân viên");
            lblStatus.setForeground(TEXT_MUTED);
        }
    }

    private void loadHoaDonTuCSDL() {
        // Tự bù hóa đơn tạm cho các phiếu đang thuê cũ nếu trước đây đặt/nhận phòng chưa sinh hóa đơn.
        dongBoHoaDonTamChoPhieuDangThue();

        danhSachMaHoaDon.clear();
        Set<String> unique = new LinkedHashSet<>();

        for (HoaDon hd : HoaDon.xemDanhSachHoaDon()) {
            if (hd == null || hd.getMaHoaDon() == null) continue;

            boolean chuaThanhToan = HoaDon.CHUA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan()));
            boolean phieuDangThue = HoaDon.phieuThueDangThue(hd.getMaPhieuThue());

            // Hóa đơn tạo lúc đặt phòng chỉ hiện ở màn Trả phòng khi phiếu thuê đã chuyển sang DANG_THUE.
            // Hóa đơn cũ không có MaPhieuThue vẫn được hiển thị nếu chưa có ngày trả.
            boolean hoaDonCuChuaTra = (hd.getMaPhieuThue() == null || hd.getMaPhieuThue().trim().isEmpty()) && hd.getNgayTraPhong() == null;

            if (chuaThanhToan && (phieuDangThue || hoaDonCuChuaTra)) {
                unique.add(hd.getMaHoaDon().trim());
            }
        }

        danhSachMaHoaDon.addAll(unique);

        dangCapNhatCombo = true;
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        for (String maHD : danhSachMaHoaDon) model.addElement(maHD);
        cbHoaDon.setModel(model);
        dangCapNhatCombo = false;

        if (!danhSachMaHoaDon.isEmpty()) {
            cbHoaDon.setSelectedItem(danhSachMaHoaDon.get(0));
            loadChiTietHoaDon(danhSachMaHoaDon.get(0));
        } else {
            clearThongTinHoaDon();
            lblStatus.setText("Không có hóa đơn CHUA_THANH_TOAN của phiếu đang thuê");
            lblStatus.setForeground(TEXT_MUTED);
        }
    }

    private void dongBoHoaDonTamChoPhieuDangThue() {
        String sql = "SELECT pt.MaPhieuThue, pt.MaKhachHang, pt.MaPhong, pt.MaNhanVien, "
                + "pt.NgayNhanPhong, pt.NgayTraDuKien, ISNULL(pt.TienCoc,0) AS TienCoc "
                + "FROM dbo.PhieuThue pt LEFT JOIN dbo.HoaDon hd ON hd.MaPhieuThue=pt.MaPhieuThue "
                + "WHERE hd.MaHoaDon IS NULL AND pt.TrangThai IN (N'DANG_THUE', N'Đang thuê')";

        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            HoaDon.ensureHoaDonSchema(con);
            PhieuThue.ensureChiTietSchema(con);
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    java.sql.Date ngayNhan = rs.getDate("NgayNhanPhong");
                    java.sql.Date ngayTraDuKien = rs.getDate("NgayTraDuKien");
                    double giaPhong = PhieuThue.layTongDonGiaPhong(con, rs.getString("MaPhieuThue"), rs.getString("MaPhong"));
                    double tienCoc = rs.getDouble("TienCoc");

                    long soDem = 1;
                    if (ngayNhan != null && ngayTraDuKien != null) {
                        try {
                            soDem = Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(
                                    ngayNhan.toLocalDate(),
                                    ngayTraDuKien.toLocalDate()
                            ));
                        } catch (Exception ignored) {
                            soDem = 1;
                        }
                    }

                    double tienPhong = giaPhong * soDem;

                    HoaDon.taoHoaDonTamChoPhieuThue(
                            con,
                            HoaDon.taoMaHoaDonMoi(con),
                            rs.getString("MaPhieuThue"),
                            rs.getString("MaKhachHang"),
                            rs.getString("MaPhong"),
                            rs.getString("MaNhanVien"),
                            ngayNhan,
                            ngayTraDuKien,
                            tienPhong,
                            0,
                            tienCoc
                    );
                }

                con.commit();
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Không đồng bộ được hóa đơn tạm cho phiếu đang thuê: " + e.getMessage());
        }
    }

    private HoaDon layHoaDonDangChon(boolean showMessage) {
        String maHD = null;

        Object selected = cbHoaDon.getSelectedItem();
        if (selected != null) {
            maHD = selected.toString().trim();
        }

        JTextField editor = getComboEditorTextField();
        if (editor != null && !editor.getText().trim().isEmpty()) {
            maHD = editor.getText().trim();
        }

        if (maHD == null || maHD.isEmpty()) {
            if (showMessage) showError("Vui lòng nhập hoặc chọn mã hóa đơn!");
            return null;
        }

        if (!danhSachMaHoaDon.contains(maHD)) {
            String best = timMaHoaDonGanDungNhat(maHD);
            if (best != null) {
                maHD = best;
                dangCapNhatCombo = true;
                cbHoaDon.setSelectedItem(best);
                if (editor != null) editor.setText(best);
                dangCapNhatCombo = false;
            }
        }

        HoaDon hd = HoaDon.timHoaDon(maHD);

        if (hd == null && showMessage) {
            showError("Không tìm thấy hóa đơn trong CSDL: " + maHD);
        }

        return hd;
    }

    private void loadChiTietHoaDon(String maHD) {
        if (maHD == null || maHD.trim().isEmpty()) return;

        HoaDon hd = HoaDon.timHoaDon(maHD.trim());

        if (hd == null) {
            lblStatus.setText("Không tìm thấy: " + maHD);
            lblStatus.setForeground(TEXT_MUTED);
            return;
        }

        KhachHang kh = hd.getKhachHang();
        Phong phong = hd.getPhong();

        resetHangHoaDaChon();

        txtMaKH.setText(kh == null ? hd.getMaKhachHang() : kh.getMaKhachHang());
        txtMaNVHoaDon.setText(hd.getMaNhanVien() == null ? "—" : hd.getMaNhanVien());
        String danhSachPhong = PhieuThue.layDanhSachPhongHienThi(hd.getMaPhieuThue(), hd.getMaPhong());
        txtMaPhong.setText(danhSachPhong);
        txtLoaiPhong.setText(danhSachPhong.contains(",") ? "Nhiều phòng" : (phong == null ? "—" : phong.getLoaiPhong()));
        txtGiaPhong.setText(String.format(Locale.US, "%,.0f VND / đêm", layTongGiaPhongMotDem(hd)));

        txtNgayNhan.setText(formatDate(hd.getNgayNhanPhong()));
        txtNgayTra.setText(hd.getNgayTraPhong() == null ? "Chưa trả" : formatDate(hd.getNgayTraPhong()));
        txtTienCoc.setText(hd.getTienCoc() > 0
                ? String.format(Locale.US, "%,.0f VND", hd.getTienCoc())
                : "0 VND");
        txtPhuThu.setText(hd.getPhuThu() > 0
                ? String.format(Locale.US, "%,.0f VND", hd.getPhuThu())
                : "0 VND");

        if (hd.getMaNhanVien() != null && !hd.getMaNhanVien().trim().isEmpty()) {
            cbMaNhanVien.setSelectedItem(hd.getMaNhanVien().trim());
        }

        boolean coSanBay   = hasDichVu(hd, "san_bay", GIA_SAN_BAY);
        boolean coAnTrua   = hasDichVu(hd, "an_trua", GIA_AN_TRUA);
        boolean coDoAnUong = hasDichVu(hd, "do_an", GIA_DO_AN);

        chkSanBay.setSelected(coSanBay);
        chkAnTrua.setSelected(coAnTrua);
        chkDoAnUong.setSelected(coDoAnUong);

        double tongTien = tinhTongTienThuc(hd);
        txtTongTien.setText(String.format(Locale.US, "%,.0f VND", tongTien));

        lblStatus.setText("● Đang xử lý: " + hd.getMaHoaDon() + " - " + HoaDon.hienThiTrangThaiThanhToan(hd.getTrangThaiThanhToan()));
        lblStatus.setForeground(TEXT_PRIMARY);
        lblStatus.setBackground(new Color(255, 255, 255, 25));
    }

    private void xuLyTraPhong() {
        HoaDon hd = layHoaDonDangChon(true);
        if (hd == null) return;

        if (!HoaDon.CHUA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan()))) {
            showError("Hóa đơn này không ở trạng thái CHUA_THANH_TOAN nên không thể thanh toán/trả phòng.");
            return;
        }

        if (hd.getMaPhieuThue() != null && !hd.getMaPhieuThue().trim().isEmpty() && !HoaDon.phieuThueDangThue(hd.getMaPhieuThue())) {
            showError("Phiếu thuê của hóa đơn này chưa ở trạng thái DANG_THUE. Hãy nhận phòng trước rồi mới trả phòng/thanh toán.");
            return;
        }

        Phong phong = hd.getPhong();
        if (phong == null) {
            showError("Không tìm thấy phòng của hóa đơn: " + hd.getMaPhong());
            return;
        }

        Object nvSelected = cbMaNhanVien.getSelectedItem();
        String maNV = nvSelected == null ? "" : nvSelected.toString().trim();

        if (maNV.isEmpty()) {
            showError("Vui lòng chọn Mã Nhân Viên xử lý trả phòng!");
            return;
        }

        if (!tonTaiNhanVien(maNV)) {
            showError("Mã nhân viên không tồn tại trong CSDL: " + maNV);
            loadNhanVienTuCSDL();
            return;
        }

        double tongTien = tinhTongTienThuc(hd);
        double tienHHThem = tinhTongHangHoaDaChon();

        CheckoutConfirmDialog confirmDialog = new CheckoutConfirmDialog(
                this,
                hd.getMaHoaDon(),
                txtMaKH.getText(),
                txtMaPhong.getText(),
                maNV,
                String.format(Locale.US, "%,.0f VND", tienHHThem),
                String.format(Locale.US, "%,.0f VND", tongTien)
        );
        confirmDialog.setVisible(true);

        if (!confirmDialog.isConfirmed()) return;

        // Lưu lại hàng hóa đang chọn trước khi load lại danh sách hóa đơn,
        // vì sau khi thanh toán hóa đơn sẽ chuyển sang DA_THANH_TOAN và biến mất khỏi combo trả phòng.
        List<HangHoaItem> hangHoaLucThanhToan = new ArrayList<>(danhSachHangHoaDaSuDung);
        double tienHangHoaLucThanhToan = tinhTienHangHoaTheoPhieu(hd.getMaPhieuThue()) + tinhTongHangHoaDaChon();

        if (capNhatTraPhongTrongCSDL(hd, maNV, tongTien)) {
            lblStatus.setText("✓ Đã thanh toán: " + hd.getMaHoaDon());
            lblStatus.setForeground(SUCCESS);

            CustomDialog.showSuccess(this,
                    "Thanh toán và trả phòng thành công!\n"
                            + "Các phòng " + txtMaPhong.getText() + " đã được cập nhật về trạng thái Trống.\n"
                            + "Hàng hóa thêm: " + String.format(Locale.US, "%,.0f VND", tienHHThem) + "\n"
                            + "Tổng tiền: " + String.format(Locale.US, "%,.0f VND", tongTien)
                            + "\n\nHệ thống sẽ mở giao diện hóa đơn để in / lưu PDF.");

            HoaDon hdDaThanhToan = HoaDon.timHoaDon(hd.getMaHoaDon());

            if (hdDaThanhToan != null
                    && HoaDon.DA_THANH_TOAN.equals(
                        HoaDon.chuanHoaTrangThaiThanhToan(hdDaThanhToan.getTrangThaiThanhToan())
                    )) {

                xuatHoaDonPDF(hdDaThanhToan, hangHoaLucThanhToan, tienHangHoaLucThanhToan);

            } else {
                showError("Đã thanh toán nhưng chưa lấy lại được hóa đơn đã thanh toán để in.");
            }

            loadHoaDonTuCSDL();
        }
    }

    private boolean capNhatTraPhongTrongCSDL(HoaDon hd, String maNV, double tongTien) {
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            con.setAutoCommit(false);
            try {
                java.sql.Date ngayTra = java.sql.Date.valueOf(LocalDate.now());
                double tienPhong = tinhTienPhongThuc(hd);
                double tienDichVu = hd.getTienDichVu();
                double tienHangHoa = tinhTienHangHoaTheoPhieu(hd.getMaPhieuThue()) + tinhTongHangHoaDaChon();
                double phuThu = hd.getPhuThu();
                double giamGia = hd.getGiamGia();
                double tienCoc = hd.getTienCoc();
                double tongThanhToan = Math.max(0, tienPhong + tienDichVu + tienHangHoa + phuThu - giamGia - tienCoc);

                boolean rowHD = HoaDon.capNhatHoaDonThanhToan(
                        con,
                        hd.getMaHoaDon(),
                        maNV,
                        ngayTra,
                        tienPhong,
                        tienDichVu,
                        tienHangHoa,
                        phuThu,
                        giamGia,
                        tienCoc,
                        tongThanhToan,
                        "Tien mat"
                );

                List<String> rooms = PhieuThue.layDanhSachPhong(con, hd.getMaPhieuThue(), hd.getMaPhong());
                if (rooms.isEmpty()) {
                    con.rollback();
                    showError("Không tìm thấy phòng trong phiếu thuê.");
                    return false;
                }
                PhieuThue.capNhatTinhTrangPhong(con, rooms, "Trống");

                if (hd.getMaPhieuThue() != null && !hd.getMaPhieuThue().trim().isEmpty()) {
                    capNhatPhieuThueDaTra(con, hd.getMaPhieuThue(), ngayTra);
                }

                if (!rowHD) {
                    con.rollback();
                    showError("Không cập nhật được hóa đơn.");
                    return false;
                }

                if (!truTonKhoHangHoa(con, danhSachHangHoaDaSuDung)) {
                    con.rollback();
                    return false;
                }

                con.commit();
                return true;
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showError("Lỗi SQL khi trả phòng:\n" + e.getMessage());
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            showError("Lỗi khi trả phòng:\n" + e.getMessage());
            return false;
        }
    }

    private void capNhatPhieuThueDaTra(Connection con, String maPhieuThue, java.sql.Date ngayTra) throws SQLException {
        String sql;
        if (columnExists(con, "PhieuThue", "NgayTraThucTe")) {
            sql = "UPDATE dbo.PhieuThue SET TrangThai=N'DA_TRA', NgayTraThucTe=? WHERE MaPhieuThue=?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setDate(1, ngayTra);
                ps.setString(2, maPhieuThue);
                ps.executeUpdate();
            }
        } else {
            sql = "UPDATE dbo.PhieuThue SET TrangThai=N'DA_TRA' WHERE MaPhieuThue=?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, maPhieuThue);
                ps.executeUpdate();
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════════
    // XUẤT HÓA ĐƠN PDF / HTML
    // ════════════════════════════════════════════════════════════════════════════
    private void xuatHoaDonPDF(HoaDon hd) {
        double tienHangHoa = tinhTienHangHoaTheoPhieu(hd.getMaPhieuThue()) + tinhTongHangHoaDaChon();
        xuatHoaDonPDF(hd, new ArrayList<>(danhSachHangHoaDaSuDung), tienHangHoa);
    }

    private void xuatHoaDonPDF(HoaDon hd, List<HangHoaItem> hangHoaList, double tienHangHoa) {
        KhachHang kh = hd.getKhachHang();
        Phong phong = hd.getPhong();

        if (phong == null) {
            showError("Không tìm thấy thông tin phòng của hóa đơn!");
            return;
        }

        boolean coSanBay   = hasDichVu(hd, "san_bay", GIA_SAN_BAY);
        boolean coAnTrua   = hasDichVu(hd, "an_trua", GIA_AN_TRUA);
        boolean coDoAnUong = hasDichVu(hd, "do_an", GIA_DO_AN);

        double tienPhong = tinhTienPhongThuc(hd);
        double tienDichVu = hd.getTienDichVu();

        // Sau khi thanh toán, ưu tiên lấy tổng tiền đã chốt trong CSDL.
        // Nếu chưa có dữ liệu thì fallback về công thức tính hiện tại.
        double tongTien = hd.getTongTien() > 0 ? hd.getTongTien() : tinhTongTienThuc(hd);

        String ngayNhan = formatDate(hd.getNgayNhanPhong());
        String ngayTra = hd.getNgayTraPhong() == null
                ? new SimpleDateFormat("dd/MM/yyyy").format(new Date())
                : formatDate(hd.getNgayTraPhong());

        String tenKH = kh == null ? hd.getMaKhachHang() : kh.getMaKhachHang();
        if (kh != null) {
            try {
                if (kh.getHoTen() != null && !kh.getHoTen().trim().isEmpty()) {
                    tenKH = kh.getHoTen();
                }
            } catch (Exception ignored) {}
        }

        String maHD = hd.getMaHoaDon();

        File dir = new File(System.getProperty("user.home") + File.separator + "HoaDon");
        if (!dir.exists()) {
            dir.mkdirs();
        }

        File outFile = new File(dir, "HoaDon_" + maHD + ".html");

        String danhSachPhongHienThi = PhieuThue.layDanhSachPhongHienThi(hd.getMaPhieuThue(), hd.getMaPhong());

        String html = buildHoaDonHTML(
                maHD,
                hd.getMaKhachHang(),
                tenKH,
                hd.getMaNhanVien(),
                danhSachPhongHienThi,
                danhSachPhongHienThi.contains(",") ? "Nhiều phòng" : phong.getLoaiPhong(),
                tienPhong,
                ngayNhan,
                ngayTra,
                coSanBay,
                coAnTrua,
                coDoAnUong,
                tienDichVu,
                tienHangHoa,
                hangHoaList == null ? new ArrayList<HangHoaItem>() : new ArrayList<>(hangHoaList),
                tongTien
        );

        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(outFile), "UTF-8"))) {
            pw.print(html);
        } catch (IOException ex) {
            showError("Lỗi tạo file hóa đơn:\n" + ex.getMessage());
            return;
        }

        try {
            Desktop.getDesktop().browse(outFile.toURI());
            CustomDialog.showInfo(this,
                    "Đã mở giao diện hóa đơn trong trình duyệt.\n"
                            + "Bấm nút In / Lưu PDF hoặc nhấn Ctrl + P để xuất PDF.\n\n"
                            + "File hóa đơn HTML được lưu tại:\n" + outFile.getAbsolutePath(),
                    "Xuất Hóa Đơn");
        } catch (Exception ex) {
            showError("Không thể mở trình duyệt. File đã lưu tại:\n" + outFile.getAbsolutePath());
        }
    }

    private String buildHoaDonHTML(
            String maHD, String maKH, String tenKH, String maNV,
            String maPhong, String loaiPhong,
            double tienPhong, String ngayNhan, String ngayTra,
            boolean coSanBay, boolean coAnTrua, boolean coDoAnUong,
            double tienDichVu, double tienHangHoa, List<HangHoaItem> hangHoaList,
            double tongTien) {

        StringBuilder sb = new StringBuilder();

        sb.append("<!DOCTYPE html><html lang='vi'><head><meta charset='UTF-8'>");
        sb.append("<title>Hóa Đơn ").append(maHD).append("</title>");
        sb.append("<style>");
        sb.append("@media print { .no-print { display:none; } body { margin:0; } }");
        sb.append("* { box-sizing: border-box; margin:0; padding:0; }");
        sb.append("body { font-family: 'Times New Roman', Times, serif; background:#eef6ff; color:#1e3250; }");
        sb.append(".invoice { max-width:700px; margin:30px auto; background:#fff; border:1px solid #8dbdf5; border-radius:6px; overflow:hidden; box-shadow:0 18px 45px rgba(20,80,160,.18); }");
        sb.append(".header { background:#123c82; color:#e8f3ff; padding:32px 40px; text-align:center; }");
        sb.append(".header h1 { font-size:28px; letter-spacing:3px; color:#fff; }");
        sb.append(".header p { font-size:12px; color:#cfe5ff; margin-top:4px; }");
        sb.append(".badge { display:inline-block; background:rgba(255,255,255,.12); color:#fff; border:1px solid rgba(255,255,255,.35); padding:4px 16px; border-radius:4px; font-size:13px; margin-top:10px; letter-spacing:1px; }");
        sb.append(".section { padding:28px 40px; border-bottom:1px solid #dbeaff; }");
        sb.append(".section-title { font-size:10px; letter-spacing:2px; color:#1e63b8; text-transform:uppercase; padding-bottom:8px; border-bottom:1px solid #dbeaff; margin-bottom:16px; font-weight:bold; }");
        sb.append(".row { display:flex; justify-content:space-between; margin-bottom:10px; font-size:14px; }");
        sb.append(".row .label { color:#5f7390; }");
        sb.append(".row .value { font-weight:bold; color:#1e3250; }");
        sb.append(".dv-row { display:flex; align-items:center; gap:10px; padding:8px 0; border-bottom:1px dashed #dbeaff; font-size:14px; }");
        sb.append(".dv-row:last-child { border-bottom:none; }");
        sb.append(".dv-check { color:#2aa66a; font-size:16px; }");
        sb.append(".dv-cross { color:#b8c5d6; font-size:16px; }");
        sb.append(".dv-name { flex:1; }");
        sb.append(".dv-price { color:#1e63b8; font-weight:bold; }");
        sb.append(".total-section { background:#f2f8ff; padding:24px 40px; }");
        sb.append(".total-row { display:flex; justify-content:space-between; margin-bottom:8px; font-size:13px; color:#506985; }");
        sb.append(".grand-total { display:flex; justify-content:space-between; align-items:center; border-top:2px solid #4aa3ff; padding-top:16px; margin-top:8px; }");
        sb.append(".grand-total .label { font-size:14px; letter-spacing:1px; color:#123c82; font-weight:bold; }");
        sb.append(".grand-total .amount { font-size:26px; font-weight:bold; color:#0b5ec7; }");
        sb.append(".footer { background:#123c82; color:#cfe5ff; text-align:center; padding:16px; font-size:11px; }");
        sb.append(".print-btn { display:block; text-align:center; margin:20px auto; }");
        sb.append(".print-btn button { background:#218cff; color:#fff; border:none; padding:12px 40px; font-size:14px; font-weight:bold; cursor:pointer; border-radius:6px; }");
        sb.append("</style></head><body>");

        sb.append("<div class='invoice'>");
        sb.append("<div class='header'>");
        sb.append("<h1>TRƯỜNG HƯNG HOTEL</h1>");
        sb.append("<p>Dịch vụ lưu trú & nghỉ dưỡng</p>");
        sb.append("<div class='badge'>HÓA ĐƠN THANH TOÁN — ").append(escapeHtml(maHD)).append("</div>");
        sb.append("</div>");

        sb.append("<div class='section'>");
        sb.append("<div class='section-title'>THÔNG TIN KHÁCH HÀNG</div>");
        appendHtmlRow(sb, "Mã Khách Hàng", maKH);
        appendHtmlRow(sb, "Họ Tên", tenKH);
        appendHtmlRow(sb, "Mã Nhân Viên", maNV);
        appendHtmlRow(sb, "Ngày In Hóa Đơn", new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()));
        sb.append("</div>");

        sb.append("<div class='section'>");
        sb.append("<div class='section-title'>CHI TIẾT PHÒNG</div>");
        appendHtmlRow(sb, "Mã Phòng", maPhong);
        appendHtmlRow(sb, "Loại Phòng", loaiPhong);
        appendHtmlRow(sb, "Ngày Nhận Phòng", ngayNhan);
        appendHtmlRow(sb, "Ngày Trả Phòng", ngayTra);
        appendHtmlRow(sb, "Tiền Phòng", String.format(Locale.US, "%,.0f VND", tienPhong));
        sb.append("</div>");

        sb.append("<div class='section'>");
        sb.append("<div class='section-title'>DỊCH VỤ ĐÃ ĐĂNG KÝ</div>");
        appendDichVuRow(sb, coSanBay, "✈ Đưa Đón Sân Bay", GIA_SAN_BAY);
        appendDichVuRow(sb, coAnTrua, "🍽 Ăn Trưa Buffet", GIA_AN_TRUA);
        appendDichVuRow(sb, coDoAnUong, "🍷 Đồ Ăn / Nước Uống", GIA_DO_AN);
        sb.append("</div>");

        if (hangHoaList != null && !hangHoaList.isEmpty()) {
            sb.append("<div class='section'>");
            sb.append("<div class='section-title'>HÀNG HÓA / MINIBAR ĐÃ SỬ DỤNG</div>");
            for (HangHoaItem hh : hangHoaList) {
                sb.append("<div class='dv-row'>");
                sb.append("<span class='dv-check'>&#10003;</span>");
                sb.append("<span class='dv-name'>")
                        .append(escapeHtml(hh.tenHangHoa))
                        .append(" x").append(hh.soLuong)
                        .append("</span>");
                sb.append("<span class='dv-price'>")
                        .append(String.format(Locale.US, "%,.0f VND", hh.thanhTien()))
                        .append("</span>");
                sb.append("</div>");
            }
            sb.append("</div>");
        }

        sb.append("<div class='total-section'>");
        sb.append("<div class='total-row'><span>Tiền Phòng</span><span>")
                .append(String.format(Locale.US, "%,.0f VND", tienPhong)).append("</span></div>");
        sb.append("<div class='total-row'><span>Tổng Dịch Vụ</span><span>")
                .append(String.format(Locale.US, "%,.0f VND", tienDichVu)).append("</span></div>");
        if (tienHangHoa > 0) {
            sb.append("<div class='total-row'><span>Hàng Hóa / Minibar</span><span>")
                    .append(String.format(Locale.US, "%,.0f VND", tienHangHoa)).append("</span></div>");
        }
        sb.append("<div class='grand-total'>");
        sb.append("<span class='label'>TỔNG TIỀN THANH TOÁN</span>");
        sb.append("<span class='amount'>").append(String.format(Locale.US, "%,.0f VND", tongTien)).append("</span>");
        sb.append("</div></div>");

        sb.append("<div class='footer'>Cảm ơn quý khách đã lưu trú tại Trường Hưng Hotel — Hẹn gặp lại!</div>");
        sb.append("</div>");

        sb.append("<div class='print-btn no-print'>");
        sb.append("<button onclick='window.print()'>🖨 In / Lưu PDF (Ctrl+P)</button>");
        sb.append("</div>");

        sb.append("</body></html>");
        return sb.toString();
    }

    private void appendHtmlRow(StringBuilder sb, String label, String value) {
        sb.append("<div class='row'><span class='label'>")
                .append(escapeHtml(label))
                .append("</span><span class='value'>")
                .append(escapeHtml(value == null ? "—" : value))
                .append("</span></div>");
    }

    private void appendDichVuRow(StringBuilder sb, boolean co, String name, double gia) {
        sb.append("<div class='dv-row'>");

        if (co) {
            sb.append("<span class='dv-check'>&#10003;</span>");
        } else {
            sb.append("<span class='dv-cross'>&#10007;</span>");
        }

        sb.append("<span class='dv-name'>").append(escapeHtml(name)).append("</span>");

        if (co) {
            sb.append("<span class='dv-price'>+")
                    .append(String.format(Locale.US, "%,.0f VND", gia))
                    .append("</span>");
        } else {
            sb.append("<span style='color:#b8c5d6;font-size:13px'>Không sử dụng</span>");
        }

        sb.append("</div>");
    }

    // ════════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ════════════════════════════════════════════════════════════════════════════
    private JLabel createSmallLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(TEXT_MUTED);
        return lbl;
    }

    private void styleComboBox(JComboBox<String> cb) {
        cb.setOpaque(true);
        cb.setBackground(INPUT_BG);
        cb.setForeground(TEXT_DARK);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cb.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1));
        cb.setPreferredSize(new Dimension(0, 36));
        cb.setDoubleBuffered(true);

        if (cb.isEditable()) {
            Component editor = cb.getEditor().getEditorComponent();
            if (editor instanceof JTextField) {
                JTextField tf = (JTextField) editor;
                tf.setOpaque(true);
                tf.setBackground(Color.WHITE);
                tf.setForeground(TEXT_DARK);
                tf.setCaretColor(TEXT_DARK);
                tf.setBorder(new EmptyBorder(4, 8, 4, 8));
                tf.setDoubleBuffered(true);
            }
        }

        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                           int idx, boolean sel, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, idx, sel, hasFocus);
                setBackground(sel ? new Color(60, 140, 240) : Color.WHITE);
                setForeground(sel ? Color.WHITE : TEXT_DARK);
                setBorder(new EmptyBorder(4, 10, 4, 10));
                return this;
            }
        });
    }

    private void addCardSectionTitle(JPanel p, GridBagConstraints g, int row, String text) {
        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 2;

        JPanel wrap = new JPanel(new BorderLayout(8, 0));
        wrap.setOpaque(false);

        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 10));
        lbl.setForeground(TEXT_PRIMARY);
        lbl.setBorder(new EmptyBorder(0, 0, 8, 0));

        JSeparator line = new JSeparator();
        line.setForeground(new Color(255, 255, 255, 70));
        line.setBackground(new Color(255, 255, 255, 70));

        wrap.add(lbl, BorderLayout.WEST);
        wrap.add(line, BorderLayout.CENTER);

        p.add(wrap, g);
        g.gridwidth = 1;
    }

    private JTextField addCardField(JPanel p, GridBagConstraints g, int row, String label, boolean readonly) {
        g.gridx = 0;
        g.gridy = row;
        g.weightx = 0;
        g.insets = new Insets(0, 0, 8, 8);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(TEXT_MUTED);
        lbl.setPreferredSize(new Dimension(120, 20));
        p.add(lbl, g);

        g.gridx = 1;
        g.weightx = 1.0;
        g.insets = new Insets(0, 0, 8, 0);

        JTextField f = new JTextField("—");
        f.setEditable(!readonly);
        f.setOpaque(true);
        f.setBackground(readonly ? INPUT_READONLY : INPUT_BG);
        f.setForeground(TEXT_DARK);
        f.setCaretColor(TEXT_DARK);
        f.setDisabledTextColor(TEXT_DARK);
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
        f.setPreferredSize(new Dimension(0, 32));
        f.setDoubleBuffered(true);

        p.add(f, g);
        return f;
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
        btn.setBorder(new EmptyBorder(9, 18, 9, 18));
        return btn;
    }


    private JButton createDialogSolidButton(String text, Color bgColor, Color fg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color fill;
                Color border;
                if (!isEnabled()) {
                    fill = new Color(205, 218, 235);
                    border = new Color(175, 195, 220);
                } else if (getModel().isPressed()) {
                    fill = bgColor.darker();
                    border = bgColor.darker();
                } else if (getModel().isRollover()) {
                    fill = bgColor.brighter();
                    border = bgColor;
                } else {
                    fill = bgColor;
                    border = bgColor.darker();
                }

                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };

        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(9, 18, 9, 18));
        return btn;
    }

    private String formatDate(Date d) {
        return d == null ? "—" : new SimpleDateFormat("dd/MM/yyyy").format(d);
    }

    private boolean hasDichVu(HoaDon hd, String key, double gia) {
        try {
            double total = hd.getTienDichVu();
            long t = Math.round(total);

            if (key.equals("san_bay")) {
                return t == 200000 || t == 300000 || t == 350000 || t == 450000;
            }

            if (key.equals("an_trua")) {
                return t == 150000 || t == 250000 || t == 350000 || t == 450000;
            }

            if (key.equals("do_an")) {
                return t == 100000 || t == 250000 || t == 300000 || t == 450000;
            }
        } catch (Exception ignored) {}

        return false;
    }

    private double tinhTongTienThuc(HoaDon hd) {
        if (hd == null) return 0;

        if (HoaDon.DA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan())) && hd.getTongTien() > 0) {
            return hd.getTongTien();
        }

        double tienPhong = tinhTienPhongThuc(hd);
        double tienDichVu = hd.getTienDichVu();
        double tienHangHoa = tinhTienHangHoaTheoPhieu(hd.getMaPhieuThue()) + tinhTongHangHoaDaChon();
        double phuThu = hd.getPhuThu();
        double giamGia = hd.getGiamGia();
        double tienCoc = hd.getTienCoc();
        return Math.max(0, tienPhong + tienDichVu + tienHangHoa + phuThu - giamGia - tienCoc);
    }

    private double layTongGiaPhongMotDem(HoaDon hd) {
        if (hd == null) return 0;
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            return PhieuThue.layTongDonGiaPhong(con, hd.getMaPhieuThue(), hd.getMaPhong());
        } catch (Exception e) {
            Phong p = hd.getPhong();
            return p == null ? 0 : p.getGiaPhong();
        }
    }

    private double tinhTienPhongThuc(HoaDon hd) {
        if (hd == null) return 0;
        if (HoaDon.DA_THANH_TOAN.equals(HoaDon.chuanHoaTrangThaiThanhToan(hd.getTrangThaiThanhToan())) && hd.getTienPhong() > 0) return hd.getTienPhong();
        double giaMotDem = layTongGiaPhongMotDem(hd);
        if (giaMotDem <= 0 && hd.getTienPhong() > 0) return hd.getTienPhong();
        try {
            if (hd.getNgayNhanPhong() == null) return Math.max(0, hd.getTienPhong());
            long soDem = java.time.temporal.ChronoUnit.DAYS.between(hd.getNgayNhanPhong().toLocalDate(), LocalDate.now());
            return giaMotDem * Math.max(1, soDem);
        } catch (Exception e) {
            return Math.max(0, hd.getTienPhong());
        }
    }

    private double tinhTienHangHoaTheoPhieu(String maPhieuThue) {
        if (maPhieuThue == null || maPhieuThue.trim().isEmpty()) return 0;
        String[] sqls = {
                "SELECT ISNULL(SUM(ThanhTien),0) FROM dbo.SuDungHangHoa WHERE MaPhieuThue=?",
                "SELECT ISNULL(SUM(SoLuong * DonGiaBanTaiThoiDiem),0) FROM dbo.SuDungHangHoa WHERE MaPhieuThue=?"
        };
        for (String sql : sqls) {
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, maPhieuThue.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getDouble(1);
                }
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private boolean columnExists(Connection con, String tableName, String columnName) {
        String sql = "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA='dbo' AND TABLE_NAME=? AND COLUMN_NAME=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }

    private boolean tonTaiNhanVien(String maNV) {
        if (maNV == null || maNV.trim().isEmpty()) return false;

        String sql = "SELECT 1 FROM NhanVien WHERE MaNhanVien=?";

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, maNV.trim());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean isPhongTrong(String tinhTrang) {
        if (tinhTrang == null) return false;

        String normalized = Normalizer.normalize(tinhTrang.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);

        return normalized.equals("trong")
                || normalized.equals("phong trong")
                || normalized.equals("available");
    }

    private void clearThongTinHoaDon() {
        txtMaKH.setText("—");
        txtMaNVHoaDon.setText("—");
        txtMaPhong.setText("—");
        txtLoaiPhong.setText("—");
        txtGiaPhong.setText("—");
        txtNgayNhan.setText("—");
        txtNgayTra.setText("—");
        txtTienCoc.setText("—");
        txtPhuThu.setText("—");
        txtTongTien.setText("—");

        chkSanBay.setSelected(false);
        chkAnTrua.setSelected(false);
        chkDoAnUong.setSelected(false);
        resetHangHoaDaChon();
    }

    // ════════════════════════════════════════════════════════════════════════════
    // HÀNG HÓA – LOGIC
    // ════════════════════════════════════════════════════════════════════════════
    private double tinhTongHangHoaDaChon() {
        return tienHangHoaDaChon;
    }

    private void resetHangHoaDaChon() {
        danhSachHangHoaDaSuDung.clear();
        tienHangHoaDaChon = 0;
        if (modelHangHoaChon != null) modelHangHoaChon.setRowCount(0);
        if (lblTongHangHoa != null) lblTongHangHoa.setText("Hàng hóa: 0 VND");
    }

    private void capNhatBangHangHoa() {
        if (modelHangHoaChon == null) return;

        modelHangHoaChon.setRowCount(0);
        tienHangHoaDaChon = 0;

        for (HangHoaItem hh : danhSachHangHoaDaSuDung) {
            double thanhTien = hh.thanhTien();
            tienHangHoaDaChon += thanhTien;
            modelHangHoaChon.addRow(new Object[]{
                    hh.maHangHoa,
                    hh.tenHangHoa,
                    hh.soLuong,
                    String.format(Locale.US, "%,.0f", hh.dongiaBan),
                    String.format(Locale.US, "%,.0f VND", thanhTien)
            });
        }

        if (lblTongHangHoa != null) {
            lblTongHangHoa.setText(String.format(Locale.US, "Hàng hóa: %,.0f VND", tienHangHoaDaChon));
        }

        HoaDon hd = layHoaDonDangChon(false);
        if (hd != null && txtTongTien != null) {
            txtTongTien.setText(String.format(Locale.US, "%,.0f VND", tinhTongTienThuc(hd)));
        }
    }

    private void suaSoLuongHangHoaDangChon() {
        if (tblHangHoaChon == null) return;

        int row = tblHangHoaChon.getSelectedRow();
        if (row < 0) {
            CustomDialog.showInfo(this, "Vui lòng chọn hàng hóa cần sửa số lượng!", "Chưa chọn");
            return;
        }

        int modelRow = tblHangHoaChon.convertRowIndexToModel(row);
        HangHoaItem item = danhSachHangHoaDaSuDung.get(modelRow);
        int tonKho = layTonKho(item.maHangHoa);
        int max = Math.max(item.soLuong, tonKho);

        JSpinner spn = new JSpinner(new SpinnerNumberModel(item.soLuong, 1, Math.max(1, max), 1));
        int rs = JOptionPane.showConfirmDialog(
                this,
                spn,
                "Sửa số lượng - " + item.tenHangHoa,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (rs == JOptionPane.OK_OPTION) {
            int slMoi = (Integer) spn.getValue();
            if (tonKho > 0 && slMoi > tonKho) {
                CustomDialog.showInfo(this,
                        "Số lượng vượt tồn kho!\nTồn kho hiện tại: " + tonKho,
                        "Không đủ hàng");
                return;
            }
            item.soLuong = slMoi;
            item.tonKho = tonKho;
            capNhatBangHangHoa();
        }
    }

    private int layTonKho(String maHangHoa) {
        if (maHangHoa == null || maHangHoa.trim().isEmpty()) return 0;

        String sql = "SELECT SoLuong FROM HangHoa WHERE MaHangHoa = ?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maHangHoa.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("SoLuong");
            }
        } catch (Exception e) {
            System.err.println("layTonKho: " + e.getMessage());
        }
        return 0;
    }

    private List<HangHoaItem> timHangHoaTuCSDL(String keyword) {
        List<HangHoaItem> result = new ArrayList<>();
        String sql = "SELECT MaHangHoa, TenHangHoa, DonGiaBan, SoLuong FROM HangHoa "
                + "WHERE (MaHangHoa LIKE ? OR TenHangHoa LIKE ?) AND SoLuong > 0 "
                + "ORDER BY TenHangHoa";

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, like);
            ps.setString(2, like);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new HangHoaItem(
                            rs.getString("MaHangHoa"),
                            rs.getString("TenHangHoa"),
                            rs.getDouble("DonGiaBan"),
                            1,
                            rs.getInt("SoLuong")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("timHangHoaTuCSDL: " + e.getMessage());
        }

        return result;
    }

    private void hienThiDialogChonHangHoa(String keyword) {
        List<HangHoaItem> items = timHangHoaTuCSDL(keyword);

        JDialog dialog = new JDialog(this, "Chọn hàng hóa sử dụng", true);
        dialog.setSize(620, 460);
        dialog.setMinimumSize(new Dimension(560, 400));
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));
        ((JPanel) dialog.getContentPane()).setBorder(new EmptyBorder(14, 16, 14, 16));
        dialog.getContentPane().setBackground(new Color(240, 247, 255));

        JPanel searchPanel = new JPanel(new BorderLayout(8, 0));
        searchPanel.setBackground(new Color(240, 247, 255));

        JTextField txtSearch = new JTextField(keyword == null ? "" : keyword);
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        JButton btnSearch = createDialogSolidButton("Tìm", INFO, Color.WHITE);
        btnSearch.setPreferredSize(new Dimension(80, 32));

        searchPanel.add(new JLabel("Tìm hàng:"), BorderLayout.WEST);
        searchPanel.add(txtSearch, BorderLayout.CENTER);
        searchPanel.add(btnSearch, BorderLayout.EAST);

        DefaultTableModel modelResult = new DefaultTableModel(
                new Object[]{"Mã", "Tên hàng", "Giá bán", "Tồn"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tblResult = new JTable(modelResult);
        tblResult.setRowHeight(28);
        tblResult.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tblResult.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblResult.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        tblResult.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tblResult.getColumnModel().getColumn(0).setPreferredWidth(80);
        tblResult.getColumnModel().getColumn(1).setPreferredWidth(240);
        tblResult.getColumnModel().getColumn(2).setPreferredWidth(100);
        tblResult.getColumnModel().getColumn(3).setPreferredWidth(60);

        JScrollPane scrollResult = new JScrollPane(tblResult);
        scrollResult.getVerticalScrollBar().setUI(new BlueScrollBarUI());
        scrollResult.setBorder(BorderFactory.createLineBorder(INPUT_BORDER, 1, true));

        final java.util.concurrent.atomic.AtomicReference<List<HangHoaItem>> refItems =
                new java.util.concurrent.atomic.AtomicReference<>(items);
        Runnable renderItems = () -> {
            modelResult.setRowCount(0);
            for (HangHoaItem hh : refItems.get()) {
                modelResult.addRow(new Object[]{
                        hh.maHangHoa,
                        hh.tenHangHoa,
                        String.format(Locale.US, "%,.0f VND", hh.dongiaBan),
                        hh.tonKho
                });
            }
            if (modelResult.getRowCount() > 0) tblResult.setRowSelectionInterval(0, 0);
        };
        renderItems.run();

        JPanel qtyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        qtyPanel.setBackground(new Color(240, 247, 255));
        qtyPanel.add(new JLabel("Số lượng:"));
        JSpinner spnSoLuong = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        spnSoLuong.setPreferredSize(new Dimension(80, 30));
        qtyPanel.add(spnSoLuong);

        JLabel lblHint = new JLabel("Chọn hàng trong bảng, nhập số lượng rồi bấm Thêm vào hóa đơn.");
        lblHint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblHint.setForeground(new Color(80, 105, 135));
        qtyPanel.add(lblHint);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setBackground(new Color(240, 247, 255));
        center.add(scrollResult, BorderLayout.CENTER);
        center.add(qtyPanel, BorderLayout.SOUTH);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setBackground(new Color(240, 247, 255));
        JButton btnCancel = new JButton("Hủy");
        btnCancel.setFocusPainted(false);
        JButton btnAdd = createDialogSolidButton("+ Thêm vào hóa đơn", SUCCESS, Color.WHITE);
        btnPanel.add(btnCancel);
        btnPanel.add(btnAdd);

        dialog.add(searchPanel, BorderLayout.NORTH);
        dialog.add(center, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        Runnable doSearch = () -> {
            refItems.set(timHangHoaTuCSDL(txtSearch.getText().trim()));
            renderItems.run();
            if (refItems.get().isEmpty()) {
                CustomDialog.showInfo(dialog,
                        "Không tìm thấy hàng hóa phù hợp hoặc bảng HangHoa chưa có dữ liệu.",
                        "Không có dữ liệu");
            }
        };
        btnSearch.addActionListener(e -> doSearch.run());
        txtSearch.addActionListener(e -> doSearch.run());

        btnAdd.addActionListener(e -> {
            int row = tblResult.getSelectedRow();
            if (row < 0 || row >= refItems.get().size()) {
                CustomDialog.showInfo(dialog, "Vui lòng chọn một hàng hóa!", "Chưa chọn");
                return;
            }

            int modelRow = tblResult.convertRowIndexToModel(row);
            HangHoaItem selected = refItems.get().get(modelRow);
            int slThem = (Integer) spnSoLuong.getValue();
            int tonKho = selected.tonKho > 0 ? selected.tonKho : layTonKho(selected.maHangHoa);

            HangHoaItem existing = null;
            int daChon = 0;
            for (HangHoaItem item : danhSachHangHoaDaSuDung) {
                if (item.maHangHoa.equalsIgnoreCase(selected.maHangHoa)) {
                    existing = item;
                    daChon = item.soLuong;
                    break;
                }
            }

            if (tonKho > 0 && daChon + slThem > tonKho) {
                CustomDialog.showInfo(dialog,
                        "Số lượng vượt tồn kho!\n"
                                + "Tồn kho: " + tonKho + "\n"
                                + "Đã chọn: " + daChon + "\n"
                                + "Muốn thêm: " + slThem,
                        "Không đủ hàng");
                return;
            }

            if (existing != null) {
                existing.soLuong += slThem;
                existing.tonKho = tonKho;
            } else {
                danhSachHangHoaDaSuDung.add(new HangHoaItem(
                        selected.maHangHoa,
                        selected.tenHangHoa,
                        selected.dongiaBan,
                        slThem,
                        tonKho
                ));
            }

            capNhatBangHangHoa();
            dialog.dispose();
        });

        btnCancel.addActionListener(e -> dialog.dispose());

        if (items.isEmpty()) {
            CustomDialog.showInfo(dialog,
                    "Không tìm thấy hàng hóa phù hợp hoặc bảng HangHoa chưa có dữ liệu.",
                    "Không có dữ liệu");
        }

        dialog.setVisible(true);
    }

    private boolean truTonKhoHangHoa(Connection con, List<HangHoaItem> list) throws SQLException {
        if (list == null || list.isEmpty()) return true;

        String sql = "UPDATE HangHoa SET SoLuong = SoLuong - ? WHERE MaHangHoa = ? AND SoLuong >= ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (HangHoaItem hh : list) {
                ps.setInt(1, hh.soLuong);
                ps.setString(2, hh.maHangHoa);
                ps.setInt(3, hh.soLuong);
                ps.addBatch();
            }

            int[] rows = ps.executeBatch();
            for (int i = 0; i < rows.length; i++) {
                if (rows[i] <= 0 && rows[i] != java.sql.Statement.SUCCESS_NO_INFO) {
                    showError("Không đủ tồn kho để trừ hàng hóa: " + list.get(i).tenHangHoa);
                    return false;
                }
            }
        }

        return true;
    }

    private String escapeHtml(String s) {
        if (s == null) return "";

        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void showError(String msg) {
        CustomDialog.showError(this, msg);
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
        SwingUtilities.invokeLater(() -> new TraPhongGUI().setVisible(true));
    }
}

