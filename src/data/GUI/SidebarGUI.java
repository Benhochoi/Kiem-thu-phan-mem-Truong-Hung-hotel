package data.GUI;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * SidebarGUI – sidebar điều hướng bên trái của QuanLyGUI.
 * Chứa header, danh sách menu theo role, nút Quay Lại và footer.
 */
public class SidebarGUI extends JPanel {

    // ── Theme colors ────────────────────────────────────────────────────────────
    private static final Color SIDEBAR_TOP       = new Color(90, 170, 255);
    private static final Color SIDEBAR_BOTTOM    = new Color(45, 120, 220);
    private static final Color SIDEBAR_GOLD      = Color.WHITE;
    private static final Color SIDEBAR_GOLD_SOFT = new Color(225, 240, 255);
    private static final Color SIDEBAR_TEXT      = Color.WHITE;
    private static final Color SIDEBAR_MUTED     = new Color(220, 235, 255, 190);
    private static final Color SIDEBAR_HOVER     = new Color(255, 255, 255, 35);
    private static final Color SIDEBAR_ACTIVE    = new Color(255, 255, 255, 55);
    private static final Color SIDEBAR_BORDER    = new Color(255, 255, 255, 95);
    private static final Color SIDEBAR_DIVIDER   = new Color(255, 255, 255, 75);

    private final QuanLyContext ctx;
    private Image logoImage;

    public SidebarGUI(QuanLyContext ctx) {
        this.ctx = ctx;
        try {
            logoImage = new ImageIcon(getClass().getResource("/images/logo1.png")).getImage();
        } catch (Exception ignored) {
            logoImage = null;
        }
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(true);
        setPreferredSize(new Dimension(280, 0));
        setBorder(new EmptyBorder(18, 16, 16, 16));
        buildUI();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gp = new GradientPaint(0, 0, SIDEBAR_TOP, 0, getHeight(), SIDEBAR_BOTTOM);
        g2.setPaint(gp);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(new Color(255, 255, 255, 10));
        g2.fillOval(-130, 150, 280, 280);
        g2.setColor(new Color(255, 255, 255, 18));
        g2.fillOval(getWidth() - 190, getHeight() - 190, 260, 260);
        g2.setColor(new Color(255, 255, 255, 25));
        g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
        g2.dispose();
    }

    private void buildUI() {
        add(createSidebarHeader());
        add(Box.createVerticalStrut(18));

        add(makeCatLabel("ĐIỀU HƯỚNG"));
        add(Box.createVerticalStrut(8));

        ButtonGroup navGroup = new ButtonGroup();

        // ── Trang Chủ ────────────────────────────────────────────────────────────
        JToggleButton btnTrangChu = createNavBtn("⌂  Trang Chủ");
        btnTrangChu.setSelected(true);
        navGroup.add(btnTrangChu);
        btnTrangChu.addActionListener(e -> {
            btnTrangChu.setSelected(true);
            ctx.setCurrentTable("");
            ctx.showDashboard();
            ctx.setStatus("Đang ở Trang Chủ.");
            repaint();
        });
        add(btnTrangChu);

        add(Box.createVerticalStrut(18));
        add(makeCatLabel("QUẢN LÝ"));
        add(Box.createVerticalStrut(8));

        // ── Menu items theo role ─────────────────────────────────────────────────
        boolean isAdmin  = "ADMIN".equalsIgnoreCase(ctx.getRole());
        boolean isQuanLy = "QUAN_LY".equalsIgnoreCase(ctx.getRole());
        boolean isLeTan  = "LE_TAN".equalsIgnoreCase(ctx.getRole())
                        || "NHANVIEN".equalsIgnoreCase(ctx.getRole());

        if (isAdmin || isQuanLy) {
            String[][] navItems = {
                {"▣  Phòng",        "Phong"},
                {"▤  Phiếu Thuê",   "PhieuThue"},
                {"♟  Khách Hàng",   "KhachHang"},
                {"⚇  Nhân Viên",    "NhanVien"},
                {"⊞  Nhà Cung Cấp", "NhaCungCap"},
                {"▦  Hàng Hóa",     "HangHoa"},
                {"⊡  Hóa Đơn",      "HoaDon"},
            };
            for (String[] item : navItems) {
                if (!ctx.canAccessTable(item[1])) continue;
                JToggleButton btn = createNavButton(item[0], item[1]);
                navGroup.add(btn);
                add(btn);
                add(Box.createVerticalStrut(6));
            }
            if (isAdmin) {
                JToggleButton btnTK = createNavButton("◎  Tài Khoản", "TaiKhoan");
                navGroup.add(btnTK);
                add(btnTK);
                add(Box.createVerticalStrut(6));
            }
        } else if (isLeTan) {
            String[][] nvItems = {
                {"▣  Phòng",        "Phong"},
                {"▤  Phiếu Thuê",   "PhieuThue"},
                {"♟  Khách Hàng",   "KhachHang"},
                {"⊞  Nhà Cung Cấp", "NhaCungCap"},
                {"▦  Hàng Hóa",     "HangHoa"},
                {"⊡  Hóa Đơn",      "HoaDon"},
            };
            for (String[] item : nvItems) {
                if (!ctx.canAccessTable(item[1])) continue;
                JToggleButton btn = createNavButton(item[0], item[1]);
                navGroup.add(btn);
                add(btn);
                add(Box.createVerticalStrut(6));
            }
        } else {
            JToggleButton btn = createNavButton("♟  Khách Hàng", "KhachHang");
            navGroup.add(btn);
            add(btn);
            add(Box.createVerticalStrut(6));
        }

        add(Box.createVerticalGlue());
        add(createBackButton());
        add(Box.createVerticalStrut(14));
        add(createSidebarFooter());
        add(Box.createVerticalStrut(4));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SIDEBAR HEADER
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createSidebarHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(6, 2, 6, 2));
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel logo = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

                if (logoImage != null) {
                    // Vẽ ảnh logo bo góc mượt mà
                    java.awt.Shape clip = new java.awt.geom.RoundRectangle2D.Float(0, 0, 48, 48, 14, 14);
                    g2.setClip(clip);
                    g2.drawImage(logoImage, 0, 0, 48, 48, null);
                    g2.setClip(null);

                    g2.setColor(new Color(255, 255, 255, 80));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(0, 0, 47, 47, 14, 14);
                } else {
                    g2.setColor(new Color(196, 158, 102, 35));
                    g2.fillRoundRect(0, 0, 48, 48, 14, 14);
                    g2.setColor(SIDEBAR_GOLD);
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.drawRoundRect(1, 1, 46, 46, 14, 14);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 28));
                    FontMetrics fm = g2.getFontMetrics();
                    String text = "H";
                    int x = (48 - fm.stringWidth(text)) / 2;
                    int y = (48 + fm.getAscent() - fm.getDescent()) / 2;
                    g2.setColor(SIDEBAR_GOLD_SOFT);
                    g2.drawString(text, x, y);
                }
                g2.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(48, 48));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("TRUONG HUNG");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));

        JLabel subtitle = new JLabel("HOTEL");
        subtitle.setForeground(SIDEBAR_GOLD_SOFT);
        subtitle.setFont(new Font("SansSerif", Font.BOLD, 12));

        JLabel desc = new JLabel("MANAGEMENT SYSTEM");
        desc.setForeground(SIDEBAR_MUTED);
        desc.setFont(new Font("SansSerif", Font.PLAIN, 10));

        info.add(title);
        info.add(Box.createVerticalStrut(2));
        info.add(subtitle);
        info.add(Box.createVerticalStrut(2));
        info.add(desc);

        header.add(logo, BorderLayout.WEST);
        header.add(info, BorderLayout.CENTER);
        return header;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // SIDEBAR FOOTER
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel createSidebarFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(new EmptyBorder(8, 4, 0, 4));
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel badge = new JLabel("STABLE");
        badge.setOpaque(true);
        badge.setBackground(new Color(196, 158, 102, 45));
        badge.setForeground(SIDEBAR_GOLD_SOFT);
        badge.setFont(new Font("SansSerif", Font.BOLD, 10));
        badge.setBorder(new EmptyBorder(4, 8, 4, 8));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel copy1 = new JLabel("© 2026 Truong Hung Hotel");
        copy1.setForeground(SIDEBAR_TEXT);
        copy1.setFont(new Font("SansSerif", Font.BOLD, 11));
        copy1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel copy2 = new JLabel("Premium Admin v2.0");
        copy2.setForeground(SIDEBAR_MUTED);
        copy2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        copy2.setAlignmentX(Component.LEFT_ALIGNMENT);

        footer.add(badge);
        footer.add(Box.createVerticalStrut(8));
        footer.add(copy1);
        footer.add(Box.createVerticalStrut(2));
        footer.add(copy2);
        return footer;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // NÚT ĐIỀU HƯỚNG
    // ════════════════════════════════════════════════════════════════════════════
    /** Nút nav đặc biệt (Trang Chủ) – font Bold ngay từ đầu */
    private JToggleButton createNavBtn(String label) {
        JToggleButton btn = new JToggleButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (isSelected()) {
                    g2.setColor(SIDEBAR_ACTIVE);
                    g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 14, 14);
                    g2.setColor(SIDEBAR_BORDER);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(4, 2, getWidth() - 9, getHeight() - 5, 14, 14);
                    g2.setColor(SIDEBAR_GOLD);
                    g2.fillRoundRect(6, 8, 4, getHeight() - 16, 4, 4);
                } else if (getModel().isRollover()) {
                    g2.setColor(SIDEBAR_HOVER);
                    g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 14, 14);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        applyNavBtnStyle(btn, true);
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setForeground(SIDEBAR_GOLD_SOFT); }
            public void mouseExited(MouseEvent e)  { btn.setForeground(SIDEBAR_TEXT); }
        });
        return btn;
    }

    /** Nút nav thường (các mục quản lý) */
    private JToggleButton createNavButton(String label, String tableKey) {
        JToggleButton btn = new JToggleButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (isSelected()) {
                    g2.setColor(SIDEBAR_ACTIVE);
                    g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 14, 14);
                    g2.setColor(SIDEBAR_BORDER);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(4, 2, getWidth() - 9, getHeight() - 5, 14, 14);
                    g2.setColor(SIDEBAR_GOLD);
                    g2.fillRoundRect(6, 8, 4, getHeight() - 16, 4, 4);
                } else if (getModel().isRollover()) {
                    g2.setColor(SIDEBAR_HOVER);
                    g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 14, 14);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        applyNavBtnStyle(btn, false);

        btn.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) {
                btn.setForeground(SIDEBAR_TEXT);
                btn.setFont(new Font("SansSerif", Font.BOLD, 15));
            } else {
                btn.setForeground(SIDEBAR_MUTED);
                btn.setFont(new Font("SansSerif", Font.PLAIN, 15));
            }
        });

        btn.addActionListener(e -> {
            if (!ctx.canAccessTable(tableKey)) {
                CustomDialog.showInfo(ctx.getFrame(),
                    "Bạn không có quyền truy cập mục này!",
                    "Không Đủ Quyền");
                return;
            }
            ctx.setCurrentTable(tableKey);
            ctx.reloadCurrent();
            ctx.showTableView();
            ctx.setStatus("Đang xem: " + label.replaceAll("^[^a-zA-ZÀ-ỹ]+\\s*", ""));
        });

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                if (!btn.isSelected()) btn.setForeground(SIDEBAR_GOLD_SOFT);
            }
            public void mouseExited(MouseEvent e) {
                if (!btn.isSelected()) btn.setForeground(SIDEBAR_MUTED);
            }
        });
        return btn;
    }

    private void applyNavBtnStyle(JToggleButton btn, boolean isBold) {
        btn.setFont(new Font("SansSerif", isBold ? Font.BOLD : Font.PLAIN, 15));
        btn.setForeground(isBold ? SIDEBAR_TEXT : SIDEBAR_MUTED);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setVerticalAlignment(SwingConstants.CENTER);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setPreferredSize(new Dimension(240, 44));
        btn.setBorder(new EmptyBorder(0, 18, 0, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    // ════════════════════════════════════════════════════════════════════════════
    // NÚT QUAY LẠI
    // ════════════════════════════════════════════════════════════════════════════
    private JButton createBackButton() {
        JButton btnBack = new JButton("← Quay Lại") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover()
                    ? new Color(196, 158, 102, 50) : new Color(255, 255, 255, 18));
                g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 14, 14);
                g2.setColor(getModel().isRollover()
                    ? SIDEBAR_BORDER : new Color(255, 255, 255, 45));
                g2.drawRoundRect(4, 2, getWidth() - 9, getHeight() - 5, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnBack.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnBack.setForeground(SIDEBAR_TEXT);
        btnBack.setFocusPainted(false);
        btnBack.setContentAreaFilled(false);
        btnBack.setBorderPainted(false);
        btnBack.setOpaque(false);
        btnBack.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnBack.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnBack.setPreferredSize(new Dimension(240, 42));
        btnBack.setBorder(new EmptyBorder(0, 18, 0, 10));
        btnBack.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnBack.addActionListener(e -> {
            ctx.getFrame().dispose();
            new MenuGUI(ctx.getRole()).setVisible(true);
        });
        return btnBack;
    }

    // ════════════════════════════════════════════════════════════════════════════
    // CATEGORY LABEL
    // ════════════════════════════════════════════════════════════════════════════
    private JPanel makeCatLabel(String text) {
        JPanel wrap = new JPanel(new BorderLayout(8, 0));
        wrap.setOpaque(false);
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        wrap.setPreferredSize(new Dimension(240, 22));
        wrap.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(SIDEBAR_MUTED);
        lbl.setBorder(new EmptyBorder(0, 4, 0, 0));

        JSeparator line = new JSeparator();
        line.setForeground(SIDEBAR_DIVIDER);
        line.setBackground(SIDEBAR_DIVIDER);

        wrap.add(lbl, BorderLayout.WEST);
        wrap.add(line, BorderLayout.CENTER);
        return wrap;
    }
}
