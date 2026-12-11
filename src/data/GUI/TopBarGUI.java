package data.GUI;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * TopBarGUI – thanh tiêu đề trên cùng của cửa sổ QuanLyGUI.
 * Hiển thị logo, tên hệ thống và thông tin role người dùng.
 */
public class TopBarGUI extends JPanel {

    private static final Color TOPBAR_BG     = new Color(18, 60, 130);
    private static final Color TOPBAR_BORDER = new Color(255, 255, 255, 60);
    private static final Color SIDEBAR_GOLD        = Color.WHITE;
    private static final Color SIDEBAR_GOLD_SOFT   = new Color(225, 240, 255);
    private static final Color SIDEBAR_MUTED       = new Color(220, 235, 255, 190);
    private static final Color TEXT_PRIMARY        = Color.WHITE;

    private final QuanLyContext ctx;
    private Image logoImage;

    public TopBarGUI(QuanLyContext ctx) {
        this.ctx = ctx;
        try {
            logoImage = new ImageIcon(getClass().getResource("/images/logo1.png")).getImage();
        } catch (Exception ignored) {
            logoImage = null;
        }
        setLayout(new BorderLayout());
        setBackground(TOPBAR_BG);
        setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, TOPBAR_BORDER),
            new EmptyBorder(0, 20, 0, 20)
        ));
        setPreferredSize(new Dimension(0, 50));
        buildUI();
    }

    private void buildUI() {
        // ── BÊN TRÁI: Logo + Tên hệ thống ───────────────────────────────────────
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setBackground(TOPBAR_BG);

        JLabel logo = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

                if (logoImage != null) {
                    // Vẽ ảnh logo bo góc mượt mà
                    int w = getWidth();
                    int h = getHeight();
                    java.awt.Shape clip = new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 6, 6);
                    g2.setClip(clip);
                    g2.drawImage(logoImage, 0, 0, w, h, null);
                    g2.setClip(null);

                    g2.setColor(new Color(255, 255, 255, 80));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);
                } else {
                    int[] xp = {14, 24, 14, 4};
                    int[] yp = { 2, 12, 22, 12};
                    g2.setColor(SIDEBAR_GOLD);
                    g2.fillPolygon(xp, yp, 4);
                    g2.setColor(SIDEBAR_GOLD_SOFT);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawPolygon(xp, yp, 4);
                    int[] xi = {14, 20, 14, 8};
                    int[] yi = { 6, 12, 18, 12};
                    g2.setColor(new Color(255, 255, 255, 55));
                    g2.drawPolygon(xi, yi, 4);
                }
                g2.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(28, 28));

        JLabel sysTitle = new JLabel("TRƯỜNG HƯNG HOTEL");
        sysTitle.setFont(new Font("Serif", Font.BOLD, 15));
        sysTitle.setForeground(SIDEBAR_GOLD_SOFT);

        JSeparator sep = new JSeparator(JSeparator.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 18));
        sep.setForeground(new Color(196, 158, 102, 65));

        JLabel subtitle = new JLabel("Hệ Thống Quản Lý");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(SIDEBAR_MUTED);

        left.add(logo);
        left.add(sysTitle);
        left.add(sep);
        left.add(subtitle);
        add(left, BorderLayout.WEST);

        // ── BÊN PHẢI: Avatar + tên role ──────────────────────────────────────────
        final String safeRole = (ctx.getRole() == null || ctx.getRole().trim().isEmpty())
                ? "USER" : ctx.getRole();

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setBackground(TOPBAR_BG);

        JLabel avatar = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SIDEBAR_GOLD);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(1, 1, 30, 30);
                g2.setColor(new Color(22, 17, 12));
                g2.fillOval(2, 2, 28, 28);
                g2.setColor(SIDEBAR_GOLD_SOFT);
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                FontMetrics fm = g2.getFontMetrics();
                String initial = safeRole.substring(0, 1).toUpperCase();
                int tx = (32 - fm.stringWidth(initial)) / 2;
                int ty = (32 + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(initial, tx, ty);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(32, 32));

        JPanel userInfo = new JPanel();
        userInfo.setLayout(new BoxLayout(userInfo, BoxLayout.Y_AXIS));
        userInfo.setBackground(TOPBAR_BG);

        JLabel nameLabel = new JLabel(ctx.getRoleDisplayName());
        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        nameLabel.setForeground(TEXT_PRIMARY);

        JLabel roleLabel = new JLabel(ctx.getRoleDisplayName());
        roleLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
        roleLabel.setForeground(SIDEBAR_MUTED);

        userInfo.add(nameLabel);
        userInfo.add(roleLabel);

        right.add(userInfo);
        right.add(avatar);
        add(right, BorderLayout.EAST);
    }
}
