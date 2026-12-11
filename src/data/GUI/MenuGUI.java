package data.GUI;

import data.*;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class MenuGUI extends JFrame {

    // ── Bảng màu (khớp với LoginForm) ────────────────────────────────────────
    private static final Color BLUE_MAIN  = new Color(30, 144, 255);
    private static final Color BLUE_LIGHT = new Color(100, 190, 255);
    private static final Color BLUE_DARK  = new Color(10, 100, 200);

    private static final Color TEXT_MUTED = new Color(160, 165, 175);
    private static final Color TEXT_WHITE = new Color(240, 238, 230);

    private String vaiTro;
    private JPanel cardQuanLy;
    private JPanel cardThuePhong;
    private JPanel cardTraPhong;
    private JPanel cardHoaDon;

    // Biến phục vụ chức năng chữ chạy ngang
    private Timer marqueeTimer;
    private String marqueeText = "  ✦ Chào mừng đến với khách sạn — Kính chúc quý khách một ngày làm việc hiệu quả và tràn đầy năng lượng!✦    ";

    public MenuGUI(String vaiTro) {
        this();
        this.vaiTro = vaiTro;
        phanQuyen();
    }

    public MenuGUI() {
        setTitle("Hệ thống quản lý — Khách sạn Trường Hưng");
        setUndecorated(true);
        setSize(620, 520);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                GradientPaint gp = new GradientPaint(
                        0, 0, BLUE_LIGHT,
                        getWidth(), getHeight(), BLUE_DARK
                );
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);

                g2.setColor(new Color(255, 255, 255, 70));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 20, 20);

                // Shine
                g2.setPaint(new GradientPaint(
                        0, 0, new Color(255, 255, 255, 14),
                        0, 160, new Color(255, 255, 255, 0)
                ));
                g2.fillRoundRect(0, 0, getWidth(), 160, 22, 22);

                // Divider
                int dy = 148;
                g2.setPaint(new GradientPaint(
                        60, dy, new Color(255, 255, 255, 0),
                        getWidth() / 2f, dy, new Color(255, 255, 255, 160)
                ));
                g2.setStroke(new BasicStroke(0.8f));
                g2.drawLine(60, dy, getWidth() / 2 - 10, dy);

                g2.setPaint(new GradientPaint(
                        getWidth() / 2f + 10, dy, new Color(255, 255, 255, 160),
                        getWidth() - 60, dy, new Color(255, 255, 255, 0)
                ));
                g2.drawLine(getWidth() / 2 + 10, dy, getWidth() - 60, dy);

                g2.dispose();
            }
        };
        root.setOpaque(false);

        // Kéo cửa sổ
        final int[] drag = {0, 0};
        root.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                drag[0] = e.getX();
                drag[1] = e.getY();
            }
        });

        root.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                setLocation(e.getXOnScreen() - drag[0], e.getYOnScreen() - drag[1]);
            }
        });

        int W = 620;

        // Nút đóng
        JButton btnClose = makeIconBtn("X");
        btnClose.setBounds(W - 44, 14, 28, 28);
        btnClose.addActionListener(e -> confirmLogout());
        root.add(btnClose);

        // Header
        JLabel ico = new JLabel("✦", SwingConstants.CENTER);
        ico.setFont(new Font("Serif", Font.PLAIN, 30));
        ico.setForeground(Color.WHITE);
        ico.setBounds(0, 30, W, 40);
        root.add(ico);

        JLabel lblHotel = new JLabel("TRƯỜNG HƯNG", SwingConstants.CENTER);
        lblHotel.setFont(new Font("Segoe UI", Font.BOLD, 34));
        lblHotel.setForeground(Color.WHITE);
        lblHotel.setBounds(0, 70, W, 34);
        root.add(lblHotel);

        JLabel lblSub = new JLabel("HOTEL & RESORT MANAGEMENT", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSub.setForeground(new Color(255, 255, 255, 210));
        lblSub.setBounds(0, 102, W, 18);
        root.add(lblSub);

        JLabel lblTitle = new JLabel("CHỌN CHỨC NĂNG", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(255, 255, 255, 220));
        lblTitle.setBounds(0, 162, W, 20);
        root.add(lblTitle);

        // ── 4 card nút chức năng ─────────────────────────────────────────────
        String[][] cards = {
                {"⊞", "QUẢN LÝ HỆ THỐNG", "Phòng, nhân viên, dịch vụ"},
                {"▦", "THUÊ PHÒNG", "Nhận đặt và check-in"},
                {"↩", "TRẢ PHÒNG", "Check-out khách hàng"},
                {"▤", "THỐNG KÊ", "Doanh thu, khách hàng"}
        };

        Runnable[] actions = {
                () -> {
                    new QuanLyGUI(vaiTro).setVisible(true);
                    dispose();
                },
                () -> {
                    new ThuePhongGUI(vaiTro).setVisible(true);
                    dispose();
                },
                () -> {
                    new TraPhongGUI(vaiTro).setVisible(true);
                    dispose();
                },
                () -> {
                    if (!canOpenThongKe()) {
                        JOptionPane.showMessageDialog(
                                MenuGUI.this,
                                "Bạn không có quyền sử dụng chức năng Thống kê!",
                                "Không đủ quyền",
                                JOptionPane.WARNING_MESSAGE
                        );
                        return;
                    }

                    new ThongKeGUI(vaiTro).setVisible(true);
                    dispose();
                }
        };

        int cardW = 240;
        int cardH = 100;
        int gapX = 16;
        int gapY = 14;
        int startX = (W - 2 * cardW - gapX) / 2;
        int startY = 194;

        for (int i = 0; i < 4; i++) {
            final int idx = i;

            int col = i % 2;
            int row = i / 2;
            int x = startX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);

            JPanel card = makeCard(cards[i][0], cards[i][1], cards[i][2]);
            card.setBounds(x, y, cardW, cardH);

            if (i == 0) cardQuanLy = card;
            if (i == 1) cardThuePhong = card;
            if (i == 2) cardTraPhong = card;
            if (i == 3) cardHoaDon = card;

            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (card.isEnabled()) {
                        actions[idx].run();
                    } else {
                        JOptionPane.showMessageDialog(
                                MenuGUI.this,
                                "Bạn không có quyền sử dụng chức năng này!"
                        );
                    }
                }
            });

            root.add(card);
        }

        // Nút đăng xuất
        JButton btnLogout = makeGhostBtn("ĐĂNG XUẤT");
        btnLogout.setBounds((W - 200) / 2, 438, 200, 36);
        btnLogout.addActionListener(e -> confirmLogout());
        root.add(btnLogout);

        // Version
        JLabel ver = new JLabel("v2.0  •  © 2026 Trường Hưng", SwingConstants.CENTER);
        ver.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        ver.setForeground(new Color(255, 255, 255, 170));
        ver.setBounds(0, 488, W, 18);
        root.add(ver);

        // Dòng chữ chạy ngang
        JLabel lblMarquee = new JLabel(marqueeText);
        lblMarquee.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lblMarquee.setForeground(TEXT_WHITE);
        lblMarquee.setBounds(20, 115, 950, 30);

        marqueeTimer = new Timer(150, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String text = lblMarquee.getText();
                lblMarquee.setText(text.substring(1) + text.charAt(0));
            }
        });
        marqueeTimer.start();

        root.add(lblMarquee);

        setContentPane(root);
        phanQuyen();
        setVisible(true);
    }

    private boolean isRole(String roleName) {
        return vaiTro != null && vaiTro.trim().equalsIgnoreCase(roleName);
    }

    private boolean canOpenThongKe() {
        // Chỉ ADMIN được vào Thống kê.
        // QUAN_LY, NHANVIEN, LE_TAN đều bị chặn theo yêu cầu.
        return isRole("ADMIN");
    }

    private void phanQuyen() {
        // Mặc định khóa Thống kê trước, chỉ ADMIN mới mở lại.
        if (cardHoaDon != null) {
            cardHoaDon.setEnabled(false);
            cardHoaDon.setVisible(false);
        }

        if (isRole("ADMIN")) {
            cardQuanLy.setEnabled(true);
            cardThuePhong.setEnabled(true);
            cardTraPhong.setEnabled(true);

            cardHoaDon.setEnabled(true);
            cardHoaDon.setVisible(true);
        } else if (isRole("QUAN_LY")) {
            cardQuanLy.setEnabled(true);
            cardThuePhong.setEnabled(true);
            cardTraPhong.setEnabled(true);

            cardHoaDon.setEnabled(false);
            cardHoaDon.setVisible(false);
        } else if (isRole("NHANVIEN") || isRole("LE_TAN")) {
            cardQuanLy.setEnabled(true);
            cardThuePhong.setEnabled(true);
            cardTraPhong.setEnabled(true);

            cardHoaDon.setEnabled(false);
            cardHoaDon.setVisible(false);
        } else if (isRole("KHACHHANG")) {
            cardQuanLy.setEnabled(false);
            cardThuePhong.setEnabled(true);
            cardTraPhong.setEnabled(false);

            cardHoaDon.setEnabled(false);
            cardHoaDon.setVisible(false);
        } else {
            // Role lạ/null: chỉ cho thuê phòng, không cho vào thống kê.
            cardQuanLy.setEnabled(false);
            cardThuePhong.setEnabled(true);
            cardTraPhong.setEnabled(false);

            cardHoaDon.setEnabled(false);
            cardHoaDon.setVisible(false);
        }

        repaint();
        revalidate();
    }

    private void confirmLogout() {
        boolean confirm = CustomDialog.showConfirm(
                this,
                "Bạn có chắc chắn muốn đăng xuất?",
                "Xác nhận đăng xuất"
        );

        if (confirm) {
            new LoginForm().setVisible(true);
            dispose();
        }
    }

    private JPanel makeCard(String icon, String title, String sub) {
        final boolean[] hover = {false};

        JPanel p = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg = hover[0]
                        ? new Color(255, 255, 255, 70)
                        : new Color(255, 255, 255, 40);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

                Color bdr = hover[0]
                        ? new Color(255, 255, 255, 180)
                        : new Color(255, 255, 255, 90);
                g2.setColor(bdr);
                g2.setStroke(new BasicStroke(hover[0] ? 1.2f : 0.8f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

                if (hover[0]) {
                    g2.setPaint(new GradientPaint(
                            0, 0, new Color(255, 255, 255, 8),
                            0, getHeight(), new Color(255, 255, 255, 0)
                    ));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight() / 2, 12, 12);
                }

                // Icon
                g2.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 34));
                g2.setColor(Color.WHITE);
                g2.drawString(icon, 18, 38);

                // Title
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(Color.WHITE);
                g2.drawString(title, 18, 60);

                // Sub
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 16));
                g2.setColor(new Color(255, 255, 255, 180));
                g2.drawString(sub, 18, 78);

                // Arrow
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                g2.setColor(hover[0] ? Color.WHITE : new Color(70, 70, 85));
                g2.drawString("→", getWidth() - 28, 38);

                g2.dispose();
            }
        };

        p.setOpaque(false);
        p.setCursor(new Cursor(Cursor.HAND_CURSOR));

        p.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover[0] = true;
                p.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover[0] = false;
                p.repaint();
            }
        });

        return p;
    }

    private JButton makeGhostBtn(String text) {
        final boolean[] h = {false};

        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(new Color(
                        BLUE_MAIN.getRed(),
                        BLUE_MAIN.getGreen(),
                        BLUE_MAIN.getBlue(),
                        h[0] ? 30 : 0
                ));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

                g2.setColor(new Color(
                        BLUE_MAIN.getRed(),
                        BLUE_MAIN.getGreen(),
                        BLUE_MAIN.getBlue(),
                        h[0] ? 200 : 80
                ));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
                g2.setColor(Color.WHITE);

                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(
                        getText(),
                        (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2
                );

                g2.dispose();
            }
        };

        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                h[0] = true;
                btn.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                h[0] = false;
                btn.repaint();
            }
        });

        return btn;
    }

    private JButton makeIconBtn(String icon) {
        final boolean[] h = {false};

        JButton btn = new JButton(icon) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (h[0]) {
                    g2.setColor(new Color(200, 60, 60, 180));
                    g2.fillOval(0, 0, getWidth(), getHeight());
                }

                g2.setFont(new Font("Segoe UI", Font.BOLD, 24));
                g2.setColor(h[0] ? Color.WHITE : TEXT_MUTED);

                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(
                        getText(),
                        (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2
                );

                g2.dispose();
            }
        };

        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                h[0] = true;
                btn.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                h[0] = false;
                btn.repaint();
            }
        });

        return btn;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MenuGUI().setVisible(true));
    }
}