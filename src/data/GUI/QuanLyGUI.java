package data.GUI;


import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.*;


/**
 */
public class QuanLyGUI extends JFrame implements QuanLyContext {

    // ─── Theme ───────────────────────────────────────────────────────────────
    private static final Color GRAD_TOP    = new Color(100, 180, 255);
    private static final Color GRAD_BOTTOM = new Color(20,  110, 210);
    private static final Color TEXT_MUTED  = new Color(200, 225, 255, 180);
    private static final Color ACCENT_SOFT = new Color(220, 235, 255);

    // ─── State ───────────────────────────────────────────────────────────────
    private String currentTable = "";
    private String role;
    private JLabel statusLabel;

    // ─── CardLayout: Dashboard ↔ Bảng dữ liệu ────────────────────────────────
    private CardLayout cardLayout;
    private JPanel     mainPanel;
    private static final String CARD_DASHBOARD = "DASHBOARD";
    private static final String CARD_TABLE     = "TABLE";

    // ─── Cache các panel GUI theo tableKey ───────────────────────────────────
    /** Mỗi lần chuyển bảng lần đầu → tạo mới và cache lại để tái sử dụng. */
    private final Map<String, BaseTableGUI> tableGuiCache = new HashMap<>();

    /** Panel wrapper hiện đang chứa table GUI (nằm trong CARD_TABLE) */
    private JPanel tableCardPanel;


    // ════════════════════════════════════════════════════════════════════════════
    // PHÂN QUYỀN
    // ════════════════════════════════════════════════════════════════════════════
    private boolean isAdmin()  { return "ADMIN".equalsIgnoreCase(role); }
    private boolean isQuanLy() { return "QUAN_LY".equalsIgnoreCase(role); }
    private boolean isLeTan()  {
        return "LE_TAN".equalsIgnoreCase(role) || "NHANVIEN".equalsIgnoreCase(role);
    }

    private boolean isThongKe(String tableKey) {
        return "ThongKe".equals(tableKey) || "ThongKeDoanhThu".equals(tableKey);
    }

    @Override
    public boolean canAccessTable(String tableKey) {
        if ("TaiKhoan".equals(tableKey)) return isAdmin();
        if (isAdmin()) return true;
        if (isQuanLy()) return !isThongKe(tableKey);
        if (isLeTan()) return !"NhanVien".equals(tableKey) && !isThongKe(tableKey);
        return false;
    }

    @Override
    public boolean canModifyTable(String tableKey) {
        if (!canAccessTable(tableKey)) return false;
        if (isAdmin() || isQuanLy()) return true;
        if (isLeTan()) return "KhachHang".equals(tableKey) || "PhieuThue".equals(tableKey);
        return false;
    }

    @Override
    public String getRoleDisplayName() {
        if (isAdmin())  return "Quản trị viên";
        if (isQuanLy()) return "Quản lý";
        if ("LE_TAN".equalsIgnoreCase(role))   return "Lễ tân";
        if ("NHANVIEN".equalsIgnoreCase(role)) return "Nhân viên";
        return "Người dùng";
    }


    // ════════════════════════════════════════════════════════════════════════════
    // QUANLYCONTEXT
    // ════════════════════════════════════════════════════════════════════════════
    @Override public String getRole()         { return role; }
    @Override public String getCurrentTable() { return currentTable; }
    @Override public JFrame getFrame()        { return this; }

    @Override
    public void setCurrentTable(String tableKey) {
        this.currentTable = tableKey;
    }

    @Override
    public void setStatus(String msg) {
        statusLabel.setForeground(ACCENT_SOFT);
        statusLabel.setText("● " + msg);
        Timer t = new Timer(3000, e -> {
            statusLabel.setForeground(TEXT_MUTED);
            statusLabel.setText("● Sẵn sàng.");
        });
        t.setRepeats(false);
        t.start();
    }

    @Override
    public void showDashboard() {
        cardLayout.show(mainPanel, CARD_DASHBOARD);
    }

    @Override
    public void showTableView() {
        if (!currentTable.isEmpty()) {
            switchToTableGUI(currentTable);
        }
        cardLayout.show(mainPanel, CARD_TABLE);
    }

    /**
     * Reload bảng đang hiển thị: lấy GUI tương ứng từ cache và gọi reload().
     */
    @Override
    public void reloadCurrent() {
        if (!currentTable.isEmpty() && !canAccessTable(currentTable)) {
            JOptionPane.showMessageDialog(this,
                "Bạn không có quyền truy cập mục này!",
                "Không Đủ Quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!currentTable.isEmpty()) {
            BaseTableGUI gui = getOrCreateTableGUI(currentTable);
            if (gui != null) gui.reload();
        }
    }


    // ─── Constructor ─────────────────────────────────────────────────────────
    public QuanLyGUI(String role) {
        this.role = role;
        setTitle("TRUONG HUNG HOTEL — Hệ Thống Quản Lý");
        setSize(1300, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}
        setContentPane(createMainContent());
        setVisible(true);
        setStatus("Đang ở Trang Chủ.");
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
                g2.dispose();
            }
        };
        root.setOpaque(false);

        // ── Top bar ───────────────────────────────────────────────────────────
        root.add(new TopBarGUI(this), BorderLayout.NORTH);

        // ── Body ──────────────────────────────────────────────────────────────
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);

        // ── Sidebar ───────────────────────────────────────────────────────────
        body.add(new SidebarGUI(this), BorderLayout.WEST);

        // ── Main area ─────────────────────────────────────────────────────────
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setOpaque(false);

        cardLayout = new CardLayout();
        mainPanel  = new JPanel(cardLayout);
        mainPanel.setOpaque(false);

        // Card 1: Dashboard
        mainPanel.add(new TrangchuGUI(role), CARD_DASHBOARD);

        // Card 2: Table – container rỗng, sẽ được điền bởi switchToTableGUI()
        tableCardPanel = new JPanel(new BorderLayout());
        tableCardPanel.setOpaque(false);

        JScrollPane tableCardScroll = new JScrollPane(tableCardPanel);
        tableCardScroll.setBorder(null);
        tableCardScroll.setOpaque(false);
        tableCardScroll.getViewport().setOpaque(false);
        tableCardScroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        tableCardScroll.getHorizontalScrollBar().setUI(new DarkScrollBarUI());

        JPanel contentWrapper = new JPanel(new BorderLayout());
        contentWrapper.setOpaque(false);
        contentWrapper.setBorder(new EmptyBorder(16, 16, 16, 16));
        contentWrapper.add(tableCardScroll, BorderLayout.CENTER);

        mainPanel.add(contentWrapper, CARD_TABLE);

        cardLayout.show(mainPanel, CARD_DASHBOARD);
        mainArea.add(mainPanel, BorderLayout.CENTER);

        // ── Status bar ────────────────────────────────────────────────────────
        StatusBarGUI statusBarGUI = new StatusBarGUI();
        statusLabel = statusBarGUI.getStatusLabel();
        mainArea.add(statusBarGUI, BorderLayout.SOUTH);

        body.add(mainArea, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        return root;
    }


    // ════════════════════════════════════════════════════════════════════════════
    // CHUYỂN BẢNG – tạo hoặc lấy GUI từ cache, embed vào tableCardPanel
    // ════════════════════════════════════════════════════════════════════════════
    private void switchToTableGUI(String tableKey) {
        BaseTableGUI gui = getOrCreateTableGUI(tableKey);
        if (gui == null) return;

        tableCardPanel.removeAll();
        tableCardPanel.add(gui, BorderLayout.CENTER);
        tableCardPanel.revalidate();
        tableCardPanel.repaint();
    }

    /**
     * Lấy GUI từ cache; nếu chưa có thì tạo mới và cache lại.
     * Trả về null nếu không có class GUI cho tableKey này.
     */
    private BaseTableGUI getOrCreateTableGUI(String tableKey) {
        if (tableGuiCache.containsKey(tableKey)) {
            return tableGuiCache.get(tableKey);
        }

        BaseTableGUI gui;
        switch (tableKey) {
            case "NhanVien":   gui = new NhanVienGUI(this);   break;
            case "HangHoa":    gui = new HangHoaGUI(this);    break;
            case "KhachHang":  gui = new KhachHangGUI(this);  break;
            case "Phong":      gui = new PhongGUI(this);      break;
            case "NhaCungCap": gui = new NhaCungCapGUI(this); break;
            case "PhieuThue":  gui = new PhieuThueGUI(this);  break;
            case "HoaDon":     gui = new HoaDonGUI(this);     break;
            case "TaiKhoan":   gui = new TaiKhoanGUI(this);   break;
            default:           return null;
        }

        tableGuiCache.put(tableKey, gui);
        return gui;
    }
}
