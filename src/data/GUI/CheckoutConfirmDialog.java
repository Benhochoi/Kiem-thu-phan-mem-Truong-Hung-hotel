package data.GUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.io.File;

public class CheckoutConfirmDialog extends JDialog {
    private Point initialClick;
    private boolean confirmed = false;

    public CheckoutConfirmDialog(
            Frame owner,
            String maHD,
            String maKH,
            String maPhong,
            String maNV,
            String hangHoaThem,
            String tongTien
    ) {
        super(owner, true);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0)); // transparent background

        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw white dialog background
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                
                // Draw border
                g2.setColor(new Color(210, 225, 245));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        mainPanel.setOpaque(false);
        mainPanel.setBorder(new EmptyBorder(1, 1, 1, 1));
        setContentPane(mainPanel);

        // ════════════════════════════════════════════════════════════════════════
        // TITLE BAR
        // ════════════════════════════════════════════════════════════════════════
        JPanel titleBar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Deep blue title bar
                g2.setColor(new Color(14, 79, 164));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 10, 16, 16);
                g2.fillRect(0, 10, getWidth(), getHeight() - 10);
                g2.dispose();
            }
        };
        titleBar.setOpaque(false);
        titleBar.setPreferredSize(new Dimension(880, 48));
        titleBar.setBorder(new EmptyBorder(0, 16, 0, 16));

        // Enable dragging
        titleBar.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                initialClick = e.getPoint();
            }
        });
        titleBar.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                int thisX = getX();
                int thisY = getY();
                int xMoved = e.getX() - initialClick.x;
                int yMoved = e.getY() - initialClick.y;
                setLocation(thisX + xMoved, thisY + yMoved);
            }
        });

        // Logo & Title
        JPanel titleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 12));
        titleLeft.setOpaque(false);

        JLabel logoLabel = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(230, 185, 90));
                g2.setStroke(new BasicStroke(1.5f));
                
                g2.drawRoundRect(2, 2, 20, 20, 4, 4);
                g2.drawLine(6, 7, 18, 7);
                g2.drawLine(6, 12, 18, 12);
                g2.drawLine(6, 17, 18, 17);
                g2.drawLine(10, 7, 10, 17);
                g2.drawLine(14, 7, 14, 17);
                
                g2.dispose();
            }
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(24, 24);
            }
        };

        File logoFile = new File("src/images/logo1.png");
        if (!logoFile.exists()) {
            logoFile = new File("src/images/logo.jpg");
        }
        if (logoFile.exists()) {
            try {
                ImageIcon original = new ImageIcon(logoFile.getAbsolutePath());
                Image scaled = original.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
                logoLabel.setIcon(new ImageIcon(scaled));
            } catch (Exception ignored) {}
        }

        JLabel titleText = new JLabel("Xác Nhận Thanh Toán & Trả Phòng");
        titleText.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleText.setForeground(Color.WHITE);
        titleLeft.add(logoLabel);
        titleLeft.add(titleText);

        JButton closeBtn = new JButton("X") {
            {
                setContentAreaFilled(false);
                setFocusPainted(false);
                setBorderPainted(false);
                setForeground(new Color(255, 255, 255, 220));
                setFont(new Font("Segoe UI", Font.BOLD, 18));
                setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
        };
        closeBtn.addActionListener(e -> dispose());
        titleBar.add(titleLeft, BorderLayout.WEST);
        titleBar.add(closeBtn, BorderLayout.EAST);
        mainPanel.add(titleBar, BorderLayout.NORTH);

        // ════════════════════════════════════════════════════════════════════════
        // DIALOG BODY
        // ════════════════════════════════════════════════════════════════════════
        JPanel bodyPanel = new JPanel(new GridBagLayout());
        bodyPanel.setOpaque(false);
        bodyPanel.setBorder(new EmptyBorder(16, 20, 16, 20));
        mainPanel.add(bodyPanel, BorderLayout.CENTER);

        GridBagConstraints bgc = new GridBagConstraints();
        bgc.fill = GridBagConstraints.BOTH;
        bgc.weighty = 1.0;

        // LEFT COLUMN (Gradient + Big Question Badge + Reception Desk Illustration)
        JPanel leftCol = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(228, 238, 253),
                        0, getHeight(), new Color(248, 252, 255)
                );
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
            }
        };
        leftCol.setOpaque(false);
        leftCol.setPreferredSize(new Dimension(250, 480));
        leftCol.setLayout(new BoxLayout(leftCol, BoxLayout.Y_AXIS));

        BigQuestionBadge bigQuestion = new BigQuestionBadge();
        bigQuestion.setAlignmentX(Component.CENTER_ALIGNMENT);

        LobbyIllustration lobbyIll = new LobbyIllustration();
        lobbyIll.setAlignmentX(Component.CENTER_ALIGNMENT);

        leftCol.add(Box.createVerticalStrut(24));
        leftCol.add(bigQuestion);
        leftCol.add(Box.createVerticalGlue());
        leftCol.add(lobbyIll);
        leftCol.add(Box.createVerticalStrut(16));

        bgc.gridx = 0;
        bgc.weightx = 0.3;
        bodyPanel.add(leftCol, bgc);

        // Space
        bgc.gridx = 1;
        bgc.weightx = 0.0;
        bodyPanel.add(Box.createHorizontalStrut(16), bgc);

        // RIGHT COLUMN (Confirmation metadata details)
        JPanel rightCol = new JPanel(new BorderLayout());
        rightCol.setOpaque(false);
        rightCol.setPreferredSize(new Dimension(580, 480));

        JPanel cardPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                
                g2.setColor(new Color(220, 230, 245));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        cardPanel.setOpaque(false);
        cardPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        cardPanel.setLayout(new BorderLayout(0, 16));

        // Header info row
        JLabel lblCardTitle = new JLabel("Xác nhận thanh toán và trả phòng?");
        lblCardTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblCardTitle.setForeground(new Color(14, 79, 164));
        cardPanel.add(lblCardTitle, BorderLayout.NORTH);

        // Grid of rows
        JPanel tablePanel = new JPanel(new GridBagLayout());
        tablePanel.setOpaque(false);
        GridBagConstraints tgc = new GridBagConstraints();
        tgc.fill = GridBagConstraints.HORIZONTAL;
        tgc.insets = new Insets(6, 0, 6, 0);

        int gridRow = 0;
        addRowItem(tablePanel, tgc, gridRow++, "invoice", "Hóa đơn", maHD);
        addRowItem(tablePanel, tgc, gridRow++, "user", "Khách", maKH);
        addRowItem(tablePanel, tgc, gridRow++, "room", "Phòng", maPhong);
        addRowItem(tablePanel, tgc, gridRow++, "user", "Nhân viên xử lý", maNV);
        addRowItem(tablePanel, tgc, gridRow++, "cart", "Hàng hóa thêm", hangHoaThem);
        addRowItem(tablePanel, tgc, gridRow++, "dollar", "Tổng tiền", tongTien);

        cardPanel.add(tablePanel, BorderLayout.CENTER);

        // Alert Banner
        JPanel alertBanner = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                g2.setColor(new Color(235, 243, 255));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                
                g2.setColor(new Color(212, 228, 252));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
            }
        };
        alertBanner.setOpaque(false);
        alertBanner.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel alertIcon = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                g2.setColor(new Color(0, 110, 220));
                g2.fillOval(0, 0, 20, 20);
                
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                String txt = "i";
                int tx = (20 - fm.stringWidth(txt)) / 2;
                int ty = (20 - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(txt, tx, ty);
                g2.dispose();
            }
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(20, 20);
            }
        };
        alertIcon.setOpaque(false);

        JLabel lblAlert = new JLabel("<html>Sau khi thanh toán thành công, hệ thống sẽ mở giao diện hóa đơn để in / lưu PDF.</html>");
        lblAlert.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblAlert.setForeground(new Color(30, 70, 120));

        alertBanner.add(alertIcon, BorderLayout.WEST);
        alertBanner.add(lblAlert, BorderLayout.CENTER);
        cardPanel.add(alertBanner, BorderLayout.SOUTH);

        rightCol.add(cardPanel, BorderLayout.CENTER);

        bgc.gridx = 2;
        bgc.weightx = 0.7;
        bodyPanel.add(rightCol, bgc);

        // ════════════════════════════════════════════════════════════════════════
        // DIALOG FOOTER (BUTTONS)
        // ════════════════════════════════════════════════════════════════════════
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        footerPanel.setOpaque(false);
        footerPanel.setBorder(new EmptyBorder(4, 0, 16, 0));

        NoButton noBtn = new NoButton("No");
        noBtn.addActionListener(e -> {
            confirmed = false;
            dispose();
        });

        YesButton yesBtn = new YesButton("Yes");
        yesBtn.addActionListener(e -> {
            confirmed = true;
            dispose();
        });

        footerPanel.add(noBtn);
        footerPanel.add(yesBtn);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        pack();
        setSize(880, 580);
        setLocationRelativeTo(owner);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    private void addRowItem(JPanel panel, GridBagConstraints tgc, int row, String iconType, String label, String value) {
        tgc.gridy = row * 2;
        
        tgc.gridx = 0;
        tgc.weightx = 0.05;
        panel.add(new CircleIcon(iconType), tgc);
        
        tgc.gridx = 1;
        tgc.weightx = 0.3;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(new Color(60, 80, 110));
        panel.add(lbl, tgc);
        
        tgc.gridx = 2;
        tgc.weightx = 0.05;
        JLabel col = new JLabel("  :  ");
        col.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        col.setForeground(new Color(120, 140, 170));
        panel.add(col, tgc);
        
        tgc.gridx = 3;
        tgc.weightx = 0.6;
        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 13));
        val.setForeground(new Color(14, 79, 164));
        panel.add(val, tgc);

        // Dotted line separator
        tgc.gridy = row * 2 + 1;
        tgc.gridx = 0;
        tgc.gridwidth = 4;
        tgc.weightx = 1.0;
        tgc.insets = new Insets(2, 0, 2, 0);
        panel.add(new DottedLine(), tgc);
        
        tgc.gridwidth = 1;
        tgc.insets = new Insets(6, 0, 6, 0);
    }

    // ════════════════════════════════════════════════════════════════════════
    // SUPPORTING INNER CLASSES
    // ════════════════════════════════════════════════════════════════════════

    private static class DottedLine extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{2, 2}, 0));
            g2.setColor(new Color(215, 230, 245));
            g2.drawLine(0, 0, getWidth(), 0);
            g2.dispose();
        }
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(super.getPreferredSize().width, 1);
        }
    }

    private static class CircleIcon extends JComponent {
        private final String type;

        CircleIcon(String type) {
            this.type = type;
            setPreferredSize(new Dimension(28, 28));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(238, 245, 255));
            g2.fillOval(0, 0, 28, 28);

            g2.setColor(new Color(200, 222, 252));
            g2.drawOval(0, 0, 27, 27);

            g2.setColor(new Color(14, 79, 164));
            g2.setStroke(new BasicStroke(1.5f));

            int w = 28;
            int h = 28;

            switch (type) {
                case "invoice":
                    g2.drawRoundRect(7, 6, 14, 16, 1, 1);
                    g2.drawLine(10, 10, 18, 10);
                    g2.drawLine(10, 14, 18, 14);
                    g2.drawLine(10, 18, 14, 18);
                    break;
                case "user":
                    g2.drawOval(9, 6, 10, 10);
                    g2.drawArc(6, 16, 16, 14, 0, 180);
                    break;
                case "room":
                    g2.drawRect(8, 5, 12, 18);
                    g2.drawOval(16, 13, 2, 2);
                    break;
                case "cart":
                    g2.drawLine(5, 7, 8, 7);
                    g2.drawLine(8, 7, 11, 15);
                    g2.drawLine(11, 15, 20, 15);
                    g2.drawLine(20, 15, 22, 9);
                    g2.drawLine(8, 9, 22, 9);
                    g2.drawOval(11, 18, 3, 3);
                    g2.drawOval(18, 18, 3, 3);
                    break;
                case "dollar":
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    FontMetrics fm = g2.getFontMetrics();
                    String txt = "$";
                    int tx = (w - fm.stringWidth(txt)) / 2;
                    int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(txt, tx, ty - 1);
                    break;
            }

            g2.dispose();
        }
    }

    private static class BigQuestionBadge extends JComponent {
        BigQuestionBadge() {
            setPreferredSize(new Dimension(120, 120));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cx = getWidth() / 2;
            int cy = getHeight() / 2;

            g2.setColor(new Color(215, 232, 255, 120));
            g2.fillOval(cx - 44, cy - 44, 88, 88);

            g2.setStroke(new BasicStroke(2.5f));
            g2.setColor(new Color(30, 120, 220));
            g2.drawOval(cx - 38, cy - 38, 76, 76);

            g2.setColor(new Color(235, 245, 255));
            g2.fillOval(cx - 35, cy - 35, 70, 70);

            g2.setColor(new Color(14, 79, 164));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 52));
            FontMetrics fm = g2.getFontMetrics();
            String text = "?";
            int tx = cx - fm.stringWidth(text) / 2;
            int ty = cy - fm.getHeight() / 2 + fm.getAscent();
            g2.drawString(text, tx, ty - 2);

            g2.setColor(new Color(90, 170, 255));
            drawSparkle(g2, cx - 42, cy - 32, 6);
            drawSparkle(g2, cx + 42, cy - 26, 7);
            drawSparkle(g2, cx - 44, cy + 22, 7);
            drawSparkle(g2, cx + 44, cy + 26, 6);

            g2.dispose();
        }

        private void drawSparkle(Graphics2D g2, int x, int y, int r) {
            Path2D.Double path = new Path2D.Double();
            path.moveTo(x, y - r);
            path.quadTo(x, y, x + r, y);
            path.quadTo(x, y, x, y + r);
            path.quadTo(x, y, x - r, y);
            path.quadTo(x, y, x, y - r);
            path.closePath();
            g2.fill(path);
        }
    }

    private static class LobbyIllustration extends JComponent {
        LobbyIllustration() {
            setPreferredSize(new Dimension(240, 200));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(14, 79, 164, 160));
            g2.setStroke(new BasicStroke(1.2f));

            int w = getWidth();
            int h = getHeight();
            int groundY = h - 25;

            g2.drawLine(10, groundY, w - 10, groundY);

            int dx = 50;
            int dw = 110;
            int dh = 45;
            int dy = groundY - dh;
            g2.drawRect(dx, dy, dw, dh);

            g2.drawRect(dx + 15, dy + 10, dw - 30, 25);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 6));
            FontMetrics fm = g2.getFontMetrics();
            String name = "TRUONG HUNG HOTEL";
            g2.drawString(name, dx + 15 + (dw - 30 - fm.stringWidth(name)) / 2, dy + 25);

            g2.drawRect(dx + 65, dy - 20, 24, 16);
            g2.drawLine(dx + 77, dy - 4, dx + 77, dy);
            g2.drawLine(dx + 70, dy, dx + 84, dy);

            g2.drawArc(dx + 25, dy - 6, 12, 10, 0, 180);
            g2.drawLine(dx + 22, dy, dx + 40, dy);
            g2.drawOval(dx + 30, dy - 9, 2, 2);

            g2.drawArc(18, groundY - 25, 14, 25, 45, 180);
            g2.drawLine(18, groundY, 32, groundY);
            g2.drawLine(25, groundY - 25, 20, groundY - 45);
            g2.drawLine(25, groundY - 25, 25, groundY - 50);
            g2.drawLine(25, groundY - 25, 30, groundY - 43);
            g2.drawOval(18, groundY - 48, 4, 4);
            g2.drawOval(23, groundY - 53, 4, 4);
            g2.drawOval(28, groundY - 46, 4, 4);

            int cx = w - 45;
            int cw = 30;
            int ch = 65;
            // Luggage Cart
            g2.drawArc(cx, groundY - ch, cw, 40, 0, 180);
            g2.drawLine(cx, groundY - ch + 20, cx, groundY - 5);
            g2.drawLine(cx + cw, groundY - ch + 20, cx + cw, groundY - 5);
            g2.drawOval(cx + cw / 2 - 2, groundY - ch - 2, 4, 4);
            g2.drawRect(cx - 4, groundY - 8, cw + 8, 4);
            g2.drawOval(cx + 2, groundY - 4, 4, 4);
            g2.drawOval(cx + cw - 6, groundY - 4, 4, 4);
            g2.drawRoundRect(cx + 4, groundY - 26, 22, 18, 3, 3);
            g2.drawRoundRect(cx + 8, groundY - 40, 14, 14, 2, 2);

            g2.setColor(new Color(100, 170, 255, 45));
            g2.drawArc(140, 45, 25, 18, 0, 180);
            g2.drawArc(158, 40, 30, 22, 0, 180);
            g2.drawLine(140, 62, 188, 62);

            g2.dispose();
        }
    }

    private static class NoButton extends JButton {
        NoButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(new Color(14, 79, 164));
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            setPreferredSize(new Dimension(140, 38));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

            g2.setColor(new Color(14, 79, 164));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

            // Icon (circle X)
            int cy = getHeight() / 2;
            g2.drawOval(22, cy - 8, 16, 16);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(26, cy - 4, 34, cy + 4);
            g2.drawLine(34, cy - 4, 26, cy + 4);

            FontMetrics fm = g2.getFontMetrics();
            String txt = getText();
            int tx = 42 + (getWidth() - 42 - fm.stringWidth(txt)) / 2;
            int ty = cy - fm.getHeight() / 2 + fm.getAscent();
            g2.drawString(txt, tx, ty - 1);

            g2.dispose();
        }
    }

    private static class YesButton extends JButton {
        YesButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            setPreferredSize(new Dimension(140, 38));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (getModel().isPressed()) {
                g2.setColor(new Color(10, 60, 130));
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(20, 95, 190));
            } else {
                g2.setColor(new Color(14, 79, 164));
            }
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

            // Icon (circle checkmark)
            int cy = getHeight() / 2;
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(22, cy - 8, 16, 16);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(26, cy, 29, cy + 3);
            g2.drawLine(29, cy + 3, 34, cy - 2);

            FontMetrics fm = g2.getFontMetrics();
            String txt = getText();
            int tx = 42 + (getWidth() - 42 - fm.stringWidth(txt)) / 2;
            int ty = cy - fm.getHeight() / 2 + fm.getAscent();
            g2.drawString(txt, tx, ty - 1);

            g2.dispose();
        }
    }
}
