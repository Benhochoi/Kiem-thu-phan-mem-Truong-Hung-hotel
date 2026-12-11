package data.GUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.io.File;

public class BookingSuccessDialog extends JDialog {
    private Point initialClick;

    public BookingSuccessDialog(
            Frame owner,
            boolean isDatTruoc,
            String maPhieuThue,
            String danhSachPhong,
            String ngayDen,
            String ngayDi,
            String soDem,
            String tienPhong,
            String dichVuPhu,
            String tienCoc,
            String tongDuTinh,
            String maHoaDonTam
    ) {
        super(owner, true);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0)); // transparent frame background

        // Main background panel with rounded corners and border
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw white background for the whole dialog
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                
                // Draw light grey/blue outer border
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
                
                // Paint deep blue background with rounded top corners
                g2.setColor(new Color(14, 79, 164));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 10, 16, 16);
                g2.fillRect(0, 10, getWidth(), getHeight() - 10);
                g2.dispose();
            }
        };
        titleBar.setOpaque(false);
        titleBar.setPreferredSize(new Dimension(880, 48));
        titleBar.setBorder(new EmptyBorder(0, 16, 0, 16));

        // Enable window dragging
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

        // Title text and logo
        JPanel titleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 12));
        titleLeft.setOpaque(false);

        // Attempt to load gold hotel icon (or draw a small shield as fallback)
        JLabel logoLabel = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                // Draw programmatic gold hotel building/crest
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(230, 185, 90));
                g2.setStroke(new BasicStroke(1.5f));
                
                // Draw crest shield
                g2.drawRoundRect(2, 2, 20, 20, 4, 4);
                // Draw horizontal building tiers inside crest
                g2.drawLine(6, 7, 18, 7);
                g2.drawLine(6, 12, 18, 12);
                g2.drawLine(6, 17, 18, 17);
                // Vertical pillars
                g2.drawLine(10, 7, 10, 17);
                g2.drawLine(14, 7, 14, 17);
                
                g2.dispose();
            }
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(24, 24);
            }
        };

        // If logo image exists, use it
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

        JLabel titleText = new JLabel("Thành Công");
        titleText.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleText.setForeground(Color.WHITE);
        titleLeft.add(logoLabel);
        titleLeft.add(titleText);

        // Close button "X"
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
        closeBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                closeBtn.setForeground(Color.WHITE);
            }
            @Override
            public void mouseExited(MouseEvent e) {
                closeBtn.setForeground(new Color(255, 255, 255, 220));
            }
        });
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

        // LEFT COLUMN (Gradient + Big Check + Hotel Building Illustration)
        JPanel leftCol = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Paint beautiful soft blue-to-white vertical gradient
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

        // Big sparkle checkmark badge
        BigCheckBadge bigBadge = new BigCheckBadge();
        bigBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Status text label
        String statusText = isDatTruoc ? "Đặt trước\nthành công!" : "Nhận/thuê phòng\nthành công!";
        JLabel lblStatus = new JLabel("<html><center>" + statusText.replace("\n", "<br>") + "</center></html>");
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblStatus.setForeground(new Color(14, 79, 164));
        lblStatus.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Thin decorative rule line
        JPanel ruleLine = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(14, 79, 164, 50));
                g.fillRect(0, 0, getWidth(), 1);
            }
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(80, 1);
            }
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(80, 1);
            }
        };
        ruleLine.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Hotel Illustration
        HotelIllustration hotelIll = new HotelIllustration();
        hotelIll.setAlignmentX(Component.CENTER_ALIGNMENT);

        leftCol.add(Box.createVerticalStrut(24));
        leftCol.add(bigBadge);
        leftCol.add(Box.createVerticalStrut(10));
        leftCol.add(lblStatus);
        leftCol.add(Box.createVerticalStrut(12));
        leftCol.add(ruleLine);
        leftCol.add(Box.createVerticalGlue());
        leftCol.add(hotelIll);
        leftCol.add(Box.createVerticalStrut(16));

        bgc.gridx = 0;
        bgc.weightx = 0.3;
        bodyPanel.add(leftCol, bgc);

        // Space between columns
        bgc.gridx = 1;
        bgc.weightx = 0.0;
        bodyPanel.add(Box.createHorizontalStrut(16), bgc);

        // RIGHT COLUMN (Card containing the metadata details)
        JPanel rightCol = new JPanel(new BorderLayout());
        rightCol.setOpaque(false);
        rightCol.setPreferredSize(new Dimension(580, 480));

        // White card container with rounded corners and border
        JPanel cardPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw rounded card background
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                
                // Draw border
                g2.setColor(new Color(220, 230, 245));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        cardPanel.setOpaque(false);
        cardPanel.setBorder(new EmptyBorder(16, 20, 16, 20));
        cardPanel.setLayout(new BorderLayout(0, 12));

        // Header info row inside card
        JPanel cardHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        cardHeader.setOpaque(false);
        cardHeader.add(new CircleIcon("info"));
        JLabel lblCardTitle = new JLabel(isDatTruoc ? "Đặt trước thành công!" : "Nhận/thuê phòng thành công!");
        lblCardTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblCardTitle.setForeground(new Color(14, 79, 164));
        cardHeader.add(lblCardTitle);
        cardPanel.add(cardHeader, BorderLayout.NORTH);

        // Grid of rows
        JPanel tablePanel = new JPanel(new GridBagLayout());
        tablePanel.setOpaque(false);
        GridBagConstraints tgc = new GridBagConstraints();
        tgc.fill = GridBagConstraints.HORIZONTAL;
        tgc.insets = new Insets(4, 0, 4, 0);

        int gridRow = 0;
        
        // Add row items
        addRowItem(tablePanel, tgc, gridRow++, "id", "Mã phiếu thuê", maPhieuThue);
        addRowItem(tablePanel, tgc, gridRow++, "room", "Danh sách phòng", danhSachPhong);
        addRowItem(tablePanel, tgc, gridRow++, "calendar", "Ngày đến", ngayDen);
        addRowItem(tablePanel, tgc, gridRow++, "calendar-check", "Ngày đi", ngayDi);
        addRowItem(tablePanel, tgc, gridRow++, "night", "Số đêm", soDem);
        addRowItem(tablePanel, tgc, gridRow++, "money", "Tiền phòng", tienPhong);
        
        if (dichVuPhu != null && !dichVuPhu.trim().isEmpty()) {
            addRowItem(tablePanel, tgc, gridRow++, "service", "Dịch vụ phụ", dichVuPhu);
        }
        
        addRowItem(tablePanel, tgc, gridRow++, "coins", "Tiền cọc", tienCoc);
        addRowItem(tablePanel, tgc, gridRow++, "calc", "Tổng dự tính", tongDuTinh);
        
        if (maHoaDonTam != null && !maHoaDonTam.trim().isEmpty()) {
            addRowItem(tablePanel, tgc, gridRow++, "invoice", "Mã hóa đơn tạm", maHoaDonTam);
        }

        cardPanel.add(tablePanel, BorderLayout.CENTER);

        // Banner Alert at the bottom of the card
        JPanel alertBanner = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw rounded alert banner background (light blue)
                g2.setColor(new Color(235, 243, 255));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                
                // Paint thin border
                g2.setColor(new Color(212, 228, 252));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
            }
        };
        alertBanner.setOpaque(false);
        alertBanner.setBorder(new EmptyBorder(10, 12, 10, 12));

        // Alert solid circle icon
        JPanel alertIcon = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw solid blue circle
                g2.setColor(new Color(0, 110, 220));
                g2.fillOval(0, 0, 20, 20);
                
                // Draw 'i' inside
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

        String alertText = isDatTruoc 
                ? "Phiếu đặt trước chưa phát sinh doanh thu. Hóa đơn sẽ tạo khi nhận phòng."
                : "Hóa đơn đang CHƯA THANH TOÁN, chưa cộng doanh thu.";
        
        JLabel lblAlert = new JLabel("<html>" + alertText.replace("CHƯA THANH TOÁN", "<b>CHƯA THANH TOÁN</b>") + "</html>");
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
        // DIALOG FOOTER (OK BUTTON)
        // ════════════════════════════════════════════════════════════════════════
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footerPanel.setOpaque(false);
        footerPanel.setBorder(new EmptyBorder(4, 0, 12, 0));

        OkButton okButton = new OkButton("OK");
        okButton.addActionListener(e -> dispose());
        footerPanel.add(okButton);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        pack();
        setSize(880, 580);
        setLocationRelativeTo(owner);
    }

    private void addRowItem(JPanel panel, GridBagConstraints tgc, int row, String iconType, String label, String value) {
        tgc.gridy = row * 2;
        
        // Col 0: Icon
        tgc.gridx = 0;
        tgc.weightx = 0.05;
        panel.add(new CircleIcon(iconType), tgc);
        
        // Col 1: Label
        tgc.gridx = 1;
        tgc.weightx = 0.3;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(new Color(60, 80, 110));
        panel.add(lbl, tgc);
        
        // Col 2: Colon
        tgc.gridx = 2;
        tgc.weightx = 0.05;
        JLabel col = new JLabel("  :  ");
        col.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        col.setForeground(new Color(120, 140, 170));
        panel.add(col, tgc);
        
        // Col 3: Value
        tgc.gridx = 3;
        tgc.weightx = 0.6;
        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 13));
        val.setForeground(new Color(14, 79, 164));
        panel.add(val, tgc);

        // Dotted separator line below, except if it is the last item
        tgc.gridy = row * 2 + 1;
        tgc.gridx = 0;
        tgc.gridwidth = 4;
        tgc.weightx = 1.0;
        tgc.insets = new Insets(1, 0, 1, 0);
        panel.add(new DottedLine(), tgc);
        
        // reset insets and gridwidth
        tgc.gridwidth = 1;
        tgc.insets = new Insets(4, 0, 4, 0);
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

            // Shaded light blue circle background
            g2.setColor(new Color(238, 245, 255));
            g2.fillOval(0, 0, 28, 28);

            // Thin blue border
            g2.setColor(new Color(200, 222, 252));
            g2.drawOval(0, 0, 27, 27);

            // Glyph color: Deep Blue
            g2.setColor(new Color(14, 79, 164));
            g2.setStroke(new BasicStroke(1.5f));

            int w = 28;
            int h = 28;

            switch (type) {
                case "info":
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    FontMetrics fm = g2.getFontMetrics();
                    String text = "i";
                    int tx = (w - fm.stringWidth(text)) / 2;
                    int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(text, tx, ty);
                    break;
                case "id":
                    g2.drawRoundRect(6, 8, 16, 12, 2, 2);
                    g2.drawLine(9, 11, 13, 11);
                    g2.drawLine(9, 14, 19, 14);
                    break;
                case "room":
                    g2.drawRect(8, 5, 12, 18);
                    g2.drawOval(16, 13, 2, 2);
                    break;
                case "calendar":
                    g2.drawRoundRect(6, 7, 16, 14, 2, 2);
                    g2.drawLine(6, 11, 22, 11);
                    g2.drawLine(10, 5, 10, 8);
                    g2.drawLine(18, 5, 18, 8);
                    break;
                case "calendar-check":
                    g2.drawRoundRect(6, 7, 16, 14, 2, 2);
                    g2.drawLine(6, 11, 22, 11);
                    g2.drawLine(10, 5, 10, 8);
                    g2.drawLine(18, 5, 18, 8);
                    // Check mark
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawLine(11, 15, 13, 17);
                    g2.drawLine(13, 17, 17, 13);
                    break;
                case "night":
                    g2.drawLine(5, 7, 5, 20);
                    g2.drawLine(23, 12, 23, 20);
                    g2.drawLine(5, 15, 23, 15);
                    g2.drawRoundRect(8, 11, 12, 4, 1, 1);
                    break;
                case "money":
                    g2.drawRoundRect(5, 8, 18, 12, 2, 2);
                    g2.drawOval(11, 11, 6, 6);
                    break;
                case "service":
                    g2.drawArc(6, 9, 16, 14, 0, 180);
                    g2.drawLine(4, 17, 24, 17);
                    g2.drawOval(13, 6, 2, 2);
                    break;
                case "coins":
                    g2.drawOval(7, 7, 14, 6);
                    g2.drawArc(7, 11, 14, 6, 180, 180);
                    g2.drawArc(7, 15, 14, 6, 180, 180);
                    g2.drawLine(7, 10, 7, 18);
                    g2.drawLine(21, 10, 21, 18);
                    break;
                case "calc":
                    g2.drawRoundRect(6, 6, 16, 16, 2, 2);
                    g2.drawRect(9, 9, 10, 4);
                    g2.drawOval(9, 16, 2, 2);
                    g2.drawOval(13, 16, 2, 2);
                    g2.drawOval(17, 16, 2, 2);
                    break;
                case "invoice":
                    g2.drawRoundRect(7, 6, 14, 16, 1, 1);
                    g2.drawLine(10, 10, 18, 10);
                    g2.drawLine(10, 14, 18, 14);
                    g2.drawLine(10, 18, 14, 18);
                    break;
            }

            g2.dispose();
        }
    }

    private static class BigCheckBadge extends JComponent {
        BigCheckBadge() {
            setPreferredSize(new Dimension(120, 120));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cx = getWidth() / 2;
            int cy = getHeight() / 2;

            // Outer soft shadow circle
            g2.setColor(new Color(205, 225, 255, 100));
            g2.fillOval(cx - 44, cy - 44, 88, 88);

            // Main blue circle border
            g2.setStroke(new BasicStroke(2.5f));
            g2.setColor(new Color(14, 79, 164));
            g2.drawOval(cx - 38, cy - 38, 76, 76);

            // Light blue inner circle fill
            g2.setColor(new Color(230, 242, 255));
            g2.fillOval(cx - 35, cy - 35, 70, 70);

            // Checkmark lines
            g2.setColor(new Color(14, 79, 164));
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx - 15, cy + 2, cx - 4, cy + 13);
            g2.drawLine(cx - 4, cy + 13, cx + 15, cy - 10);

            // Four sparkle stars around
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

    private static class HotelIllustration extends JComponent {
        HotelIllustration() {
            setPreferredSize(new Dimension(220, 180));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(14, 79, 164, 160));
            g2.setStroke(new BasicStroke(1.2f));

            int w = getWidth();
            int h = getHeight();
            int groundY = h - 20;

            // Ground line
            g2.drawLine(10, groundY, w - 10, groundY);

            // Center tower
            int bx = w / 2 - 32;
            int bw = 64;
            int bh = 95;
            int by = groundY - bh;
            g2.drawRect(bx, by, bw, bh);

            // Roof sign text "TRUONG HUNG HOTEL"
            g2.drawRect(bx + 4, by - 14, bw - 8, 14);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 6));
            FontMetrics fm = g2.getFontMetrics();
            String name = "TRUONG HUNG HOTEL";
            g2.drawString(name, bx + 4 + (bw - 8 - fm.stringWidth(name)) / 2, by - 5);

            // Small top/dome & spire
            g2.drawArc(w / 2 - 8, by - 22, 16, 16, 0, 180);
            g2.drawLine(w / 2, by - 22, w / 2, by - 32);

            // Wings
            int wingW = 22;
            int wingH = 65;
            g2.drawRect(bx - wingW, groundY - wingH, wingW, wingH);
            g2.drawRect(bx + bw, groundY - wingH, wingW, wingH);

            // Windows
            g2.setColor(new Color(14, 79, 164, 90));
            // Windows center
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < 3; c++) {
                    int wx = bx + 9 + c * 17;
                    int wy = by + 12 + r * 16;
                    g2.drawRect(wx, wy, 8, 9);
                    g2.drawLine(wx + 4, wy, wx + 4, wy + 9);
                }
            }
            // Windows left wing
            for (int r = 0; r < 3; r++) {
                int wx = bx - wingW + 6;
                int wy = groundY - wingH + 8 + r * 16;
                g2.drawRect(wx, wy, 9, 9);
            }
            // Windows right wing
            for (int r = 0; r < 3; r++) {
                int wx = bx + bw + 7;
                int wy = groundY - wingH + 8 + r * 16;
                g2.drawRect(wx, wy, 9, 9);
            }

            // Entrance door
            g2.setColor(new Color(14, 79, 164, 160));
            g2.drawArc(w / 2 - 8, groundY - 14, 16, 28, 0, 180);
            g2.drawLine(w / 2 - 8, groundY, w / 2 - 8, groundY - 14);
            g2.drawLine(w / 2 + 8, groundY, w / 2 + 8, groundY - 14);

            // Left palm tree
            drawPalmTree(g2, 28, groundY);
            // Right palm tree
            drawPalmTree(g2, w - 28, groundY);

            // Faint cloud elements
            g2.setColor(new Color(100, 170, 255, 45));
            g2.drawArc(15, 35, 18, 12, 0, 180);
            g2.drawArc(28, 30, 22, 16, 0, 180);
            g2.drawArc(45, 35, 18, 12, 0, 180);
            g2.drawLine(15, 47, 63, 47);

            g2.dispose();
        }

        private void drawPalmTree(Graphics2D g2, int tx, int ty) {
            g2.setColor(new Color(14, 79, 164, 150));
            // Trunk
            g2.drawArc(tx - 25, ty - 45, 50, 90, 0, 55);
            
            // Leaves
            int lx = tx;
            int ly = ty - 40;
            g2.drawArc(lx - 12, ly - 4, 18, 12, 45, 180);
            g2.drawArc(lx - 4, ly - 8, 18, 12, 0, 180);
            g2.drawArc(lx + 4, ly - 4, 18, 12, -45, 180);
            g2.drawArc(lx - 16, ly + 2, 18, 8, 90, 180);
            g2.drawArc(lx + 8, ly + 2, 18, 8, -90, 180);
        }
    }

    private static class OkButton extends JButton {
        OkButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            setPreferredSize(new Dimension(140, 36));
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
            g2.drawOval(20, cy - 8, 16, 16);
            
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(24, cy, 27, cy + 3);
            g2.drawLine(27, cy + 3, 31, cy - 3);

            // Text
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String txt = getText();
            int tx = 40 + (getWidth() - 40 - fm.stringWidth(txt)) / 2;
            int ty = cy - fm.getHeight() / 2 + fm.getAscent();
            g2.drawString(txt, tx, ty - 1);

            g2.dispose();
        }
    }
}
