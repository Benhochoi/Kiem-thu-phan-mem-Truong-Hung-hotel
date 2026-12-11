package data.GUI;


import data.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Random;
import javax.swing.*;


public class LoginForm extends JFrame {


    // ── Bảng màu ─────────────────────────────────────────────────────────────
    private static final Color WHITE        = Color.WHITE;
    private static final Color TEXT_DARK    = new Color(25,  40,  70);
    private static final Color TEXT_MUTED   = new Color(160, 170, 190);
    private static final Color FIELD_BORDER = new Color(220, 225, 235);
    private static final Color FIELD_FOCUS  = new Color(30,  100, 220);
    private static final Color ERROR_RED    = new Color(220, 60,  60);
    private static final Color SUCCESS_GRN  = new Color(40,  180, 100);
    private static final Color BLUE_BTN     = new Color(30,  80,  200);
    private static final Color BLUE_BTN_HOV = new Color(20,  60,  170);


    // ── Gradient phải ─────────────────────────────────────────────────────────
    // Deep navy → indigo → soft gold/cream (y hệt ảnh mẫu)
    private static final Color GRAD_TL = new Color(100, 190, 255);   // navy đậm
    private static final Color GRAD_BL = new Color(20,  50,  140);  // indigo
    private static final Color GRAD_TR = new Color(30,  80,  160);  // xanh giữa
    private static final Color GRAD_BR = new Color(200, 185, 130);  // kem vàng


    // ── Components ───────────────────────────────────────────────────────────
    private JTextField     txtUsername;
    private JPasswordField txtPassword;
    private JTextField     txtCaptcha;
    private JLabel         statusLabel;
    private JButton        btnLogin;
    private JButton        btnMaximize;
    private boolean        isMaximized = false;
    private String         captchaCode;
    private JLabel         captchaLabel;
    private Timer          shakeTimer;
    private Image          hotelImage;
    private Image          logoImage;       // ← ảnh logo thay thế "TH"


    // ─────────────────────────────────────────────────────────────────────────
    public LoginForm() {
        setTitle("Đăng nhập — Khách sạn Trường Hưng");
        setUndecorated(true);
        setSize(980, 580);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);


        try {
            hotelImage = new ImageIcon(
                getClass().getResource("/images/logo.jpg")  
            ).getImage();
        } catch (Exception ignored) {}


        // ── Load ảnh logo (đặt file logo.png vào cùng thư mục class) ─────
        // Bạn có thể đổi đường dẫn thành: "/images/logo.png" nếu để trong thư mục resources
        try {
            logoImage = new ImageIcon(
                getClass().getResource("/images/logo1.png")   // ← ĐỔI đường dẫn tới file ảnh của bạn
            ).getImage();
        } catch (Exception ignored) {
            logoImage = null; // fallback về chữ "TH" nếu không tìm thấy file
        }
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WHITE);


        // ảnh: trái = form trắng, phải = gradient fluid
        root.add(buildLeftPanel(),  BorderLayout.WEST);
        root.add(buildRightPanel(), BorderLayout.CENTER);


        // Kéo cửa sổ
        final int[] drag = {0, 0};
        root.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { drag[0]=e.getX(); drag[1]=e.getY(); }
        });
        root.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                setLocation(e.getXOnScreen()-drag[0], e.getYOnScreen()-drag[1]);
            }
        });


        setContentPane(root);
        setVisible(true);
    }


    // ═════════════════════════════════════════════════════════════════════════
    // PANEL TRÁI — Form đăng nhập (trắng, như ảnh mẫu)
    // ═════════════════════════════════════════════════════════════════════════
    private JPanel buildLeftPanel() {
        JPanel p = new JPanel(null);
        p.setBackground(WHITE);
        p.setPreferredSize(new Dimension(360, 580));


        // ── Logo góc trên trái ────────────────────────────────────────────
        // Chiều cao logo tăng lên 44px để chứa ảnh và tên lớn hơn
        final int LOGO_BOX = 44;   // kích thước ô vuông chứa ảnh/icon
        JLabel logo = new JLabel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);


                // ── Phần bên trái: ảnh logo (hoặc fallback chữ "TH") ──────
                if (logoImage != null) {
                    // Vẽ ảnh logo bo góc, fit trong ô LOGO_BOX × LOGO_BOX
                    java.awt.Shape clip = new java.awt.geom.RoundRectangle2D.Float(
                            0, 0, LOGO_BOX, LOGO_BOX, 10, 10);
                    g2.setClip(clip);
                    g2.drawImage(logoImage, 0, 0, LOGO_BOX, LOGO_BOX, null);
                    g2.setClip(null);
                    // Viền mỏng
                    g2.setColor(new Color(200, 210, 230, 160));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(0, 0, LOGO_BOX - 1, LOGO_BOX - 1, 10, 10);
                } else {
                    // Fallback: hình vuông xanh chữ "TH"
                    g2.setColor(BLUE_BTN);
                    g2.fillRoundRect(0, 0, LOGO_BOX, LOGO_BOX, 10, 10);
                    g2.setColor(WHITE);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 17));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString("TH",
                            (LOGO_BOX - fm.stringWidth("TH")) / 2,
                            (LOGO_BOX + fm.getAscent() - fm.getDescent()) / 2);
                }


                // ── Phần bên phải: tên khách sạn + tagline ────────────────
                int textX = LOGO_BOX + 12;


                // Dòng 1 — tên khách sạn (to, đậm)
                g2.setClip(null);
                g2.setColor(TEXT_DARK);
                g2.setFont(new Font("SansSerif", Font.BOLD, 15));
                g2.drawString("Trường Hưng", textX, 19);


                // Dòng 2 — tagline nhỏ (muted)
                g2.setColor(TEXT_MUTED);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                g2.drawString("Hotel Management System", textX, 35);


                g2.dispose();
            }
        };
        // Rộng thêm để chứa tên dài hơn, cao 44px = LOGO_BOX
        logo.setBounds(24, 22, 270, LOGO_BOX);
        p.add(logo);


        // ── Avatar icon ───────────────────────────────────────────────────
        JLabel avatar = new JLabel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                // Vòng tròn nền xanh nhạt
                g2.setColor(new Color(220, 230, 250));
                g2.fillOval(0, 0, w, h);
                // Vẽ icon người dùng
                g2.setColor(new Color(90, 120, 200));
                // Đầu
                g2.fillOval(w/2-14, h/2-28, 28, 28);
                // Thân (phần dưới vòng tròn)
                g2.setClip(new Ellipse2D.Float(0, 0, w, h));
                g2.fillOval(w/2-22, h/2+8, 44, 36);
                g2.dispose();
            }
        };
        avatar.setBounds(130, 80, 100, 100);
        p.add(avatar);


        // ── Tiêu đề nhỏ ──────────────────────────────────────────────────
        JLabel welcome = new JLabel("Đăng nhập", SwingConstants.CENTER);
        welcome.setFont(new Font("SansSerif", Font.BOLD, 15));
        welcome.setForeground(TEXT_DARK);
        welcome.setBounds(30, 188, 300, 24);
        p.add(welcome);


        // ── Field: Tên đăng nhập ──────────────────────────────────────────
        txtUsername = makeTextField("USERNAME");
        txtUsername.setBounds(40, 232, 280, 44);
        p.add(makeFieldIcon(txtUsername, "☻"));
        p.add(txtUsername);


        // ── Field: Mật khẩu ──────────────────────────────────────────────
        txtPassword = makePasswordField();
        txtPassword.setBounds(40, 288, 280, 44);
        p.add(makeFieldIcon(txtPassword, "🔒"));
        p.add(txtPassword);


        // ── Captcha ───────────────────────────────────────────────────────
        captchaCode = generateCaptcha();
        txtCaptcha  = makeTextField("Mã xác thực");
        txtCaptcha.setBounds(40, 344, 168, 44);
        p.add(makeFieldIcon(txtCaptcha, "◎"));
        p.add(txtCaptcha);


        captchaLabel = new JLabel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(238, 241, 248));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(FIELD_BORDER);
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 10, 10);
                Random rnd = new Random(captchaCode.hashCode());
                for (int i = 0; i < 3; i++) {
                    g2.setColor(new Color(rnd.nextInt(180), rnd.nextInt(180), rnd.nextInt(180), 50));
                    g2.drawLine(rnd.nextInt(getWidth()), rnd.nextInt(getHeight()),
                            rnd.nextInt(getWidth()), rnd.nextInt(getHeight()));
                }
                g2.setFont(new Font("Courier New", Font.BOLD | Font.ITALIC, 18));
                int xOff = 6;
                for (char c : captchaCode.toCharArray()) {
                    g2.setColor(new Color(30+rnd.nextInt(50), 60+rnd.nextInt(70), 150+rnd.nextInt(80)));
                    g2.drawString(String.valueOf(c), xOff, getHeight()/2+7+rnd.nextInt(5)-2);
                    xOff += 17+rnd.nextInt(4);
                }
                g2.dispose();
            }
        };
        captchaLabel.setBounds(216, 344, 103, 44);
        captchaLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        captchaLabel.setToolTipText("Click để làm mới mã");
        captchaLabel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                captchaCode = generateCaptcha();
                captchaLabel.repaint();
                txtCaptcha.setText("");
            }
        });
        p.add(captchaLabel);


        // Nút refresh ⟳
        JLabel refresh = new JLabel("⟳") {
            boolean h = false;
            { addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { h=true; repaint(); }
                public void mouseExited(MouseEvent e)  { h=false; repaint(); }
                public void mouseClicked(MouseEvent e) {
                    captchaCode = generateCaptcha();
                    captchaLabel.repaint();
                    txtCaptcha.setText("");
                }
            }); }
            @Override protected void paintComponent(Graphics g) {
                g.setColor(h ? BLUE_BTN : TEXT_MUTED);
                g.setFont(new Font("SansSerif", Font.PLAIN, 18));
                ((Graphics2D)g).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.drawString("⟳", 2, 20);
            }
        };
        refresh.setBounds(320, 350, 28, 32);
        refresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        p.add(refresh);


        // ── Status ────────────────────────────────────────────────────────
        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusLabel.setForeground(ERROR_RED);
        statusLabel.setBounds(30, 396, 300, 16);
        p.add(statusLabel);


        // ── Nút LOGIN ─────────────────────────────────────────────────────
        btnLogin = new JButton("ĐĂNG NHẬP") {
            boolean h = false;
            { addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { h=true; repaint(); }
                public void mouseExited(MouseEvent e)  { h=false; repaint(); }
            }); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = !isEnabled() ? new Color(160,190,240) : h ? BLUE_BTN_HOV : BLUE_BTN;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                g2.setColor(WHITE);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(),
                    (getWidth()-fm.stringWidth(getText()))/2,
                    (getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
        };
        btnLogin.setOpaque(false); btnLogin.setContentAreaFilled(false);
        btnLogin.setBorderPainted(false); btnLogin.setFocusPainted(false);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogin.setBounds(40, 420, 280, 46);
        p.add(btnLogin);


        // ── Ba chấm trang trí đáy ─────────────────────────────────────────
        JLabel dots = new JLabel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int[] cx = {10, 22, 34};
                Color[] cols = {BLUE_BTN, new Color(180,190,210), new Color(220,225,235)};
                for (int i=0; i<3; i++) {
                    g2.setColor(cols[i]);
                    g2.fillOval(cx[i]-5, 0, 10, 10);
                }
                g2.dispose();
            }
        };
        dots.setBounds(155, 548, 50, 12);
        p.add(dots);


        // ── Sự kiện ───────────────────────────────────────────────────────
        btnLogin.addActionListener(e -> doLogin());
        txtPassword.addActionListener(e -> doLogin());
        txtCaptcha.addActionListener(e -> doLogin());


        return p;
    }


    // ═════════════════════════════════════════════════════════════════════════
    // PANEL PHẢI — Fluid gradient + "Welcome." (giống ảnh mẫu)
    // ═════════════════════════════════════════════════════════════════════════
    private JPanel buildRightPanel() {
        JPanel p = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);


                int W = getWidth(), H = getHeight();


                // ── LỚP 1: Ảnh khách sạn full-cover (nền chính) ─────────────
                if (hotelImage != null) {
                    int imgW = hotelImage.getWidth(null);
                    int imgH = hotelImage.getHeight(null);
                    if (imgW > 0 && imgH > 0) {
                        // Cover mode: scale vừa đủ lấp đầy, cắt phần thừa ở giữa
                        double scaleX = (double) W / imgW;
                        double scaleY = (double) H / imgH;
                        double scale  = Math.max(scaleX, scaleY);
                        int drawW = (int)(imgW * scale);
                        int drawH = (int)(imgH * scale);
                        int drawX = (W - drawW) / 2;
                        int drawY = (H - drawH) / 2;
                        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                        g2.drawImage(hotelImage, drawX, drawY, drawW, drawH, null);
                    }
                } else {
                    // Fallback khi chưa có ảnh: nền gradient đặc
                    GradientPaint base = new GradientPaint(0, 0, GRAD_TL, W, H, GRAD_BR);
                    g2.setPaint(base);
                    g2.fillRect(0, 0, W, H);
                }


                // ── LỚP 2: Gradient tint phủ lên ảnh (màu thương hiệu) ───────
                // Opacity ~50% để ảnh vẫn thấy rõ nhưng có màu sắc thương hiệu
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.52f));
                GradientPaint tint = new GradientPaint(0, 0, GRAD_TL, W, H, GRAD_BR);
                g2.setPaint(tint);
                g2.fillRect(0, 0, W, H);


                // Blob vàng kem góc dưới-phải (warm accent)
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                RadialGradientPaint blob1 = new RadialGradientPaint(
                    new Point2D.Float(W*0.75f, H*0.80f), W * 0.45f,
                    new float[]{0f, 0.5f, 1f},
                    new Color[]{new Color(220,200,130,220), new Color(180,160,90,110), new Color(0,0,0,0)}
                );
                g2.setPaint(blob1);
                g2.fillOval((int)(W*0.35f), (int)(H*0.42f), (int)(W*0.75f), (int)(H*0.72f));


                // Blob xanh phía trên-trái
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.28f));
                RadialGradientPaint blob2 = new RadialGradientPaint(
                    new Point2D.Float(W*0.25f, H*0.22f), W * 0.38f,
                    new float[]{0f, 0.6f, 1f},
                    new Color[]{new Color(60,110,210,180), new Color(30,70,170,90), new Color(0,0,0,0)}
                );
                g2.setPaint(blob2);
                g2.fillOval((int)(-W*0.05f), (int)(-H*0.08f), (int)(W*0.7f), (int)(H*0.65f));


                // ── LỚP 3: Overlay tối dần từ giữa xuống đáy (text rõ) ──────
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                GradientPaint bottomDim = new GradientPaint(
                    0, H * 0.45f, new Color(0, 0, 20, 0),
                    0, H,          new Color(0, 0, 20, 185)
                );
                g2.setPaint(bottomDim);
                g2.fillRect(0, 0, W, H);


                // ── Chữ "Welcome." lớn ───────────────────────────────────
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                g2.setFont(new Font("Serif", Font.BOLD, 54));
                g2.setColor(WHITE);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("Welcome", 350, H - 75 );


                // ── Dòng mô tả nhỏ ───────────────────────────────────────
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g2.setColor(new Color(255,255,255,180));
                String desc1 = "Hệ thống quản lý khách sạn Trường Hưng";
                String desc2 = "Chuyên nghiệp · Hiện đại · Tin cậy";
                g2.drawString(desc1, 350, H - 50);
                g2.drawString(desc2, 350, H - 30);


            }
        };


        // Nút đóng góc phải trên
        JButton btnClose = new JButton("✕") {
            boolean h = false;
            { addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { h=true; repaint(); }
                public void mouseExited(MouseEvent e)  { h=false; repaint(); }
            }); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (h) {
                    g2.setColor(new Color(255,255,255,50));
                    g2.fillOval(0, 0, getWidth(), getHeight());
                }
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(new Color(255,255,255,220));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(),
                    (getWidth()-fm.stringWidth(getText()))/2,
                    (getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
        };
        btnClose.setOpaque(false); btnClose.setContentAreaFilled(false);
        btnClose.setBorderPainted(false); btnClose.setFocusPainted(false);
        btnClose.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClose.setBounds(580, 12, 28, 28);
        btnClose.addActionListener(e -> confirmExit());
        p.add(btnClose);


        return p;
    }


    // ═════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ═════════════════════════════════════════════════════════════════════════
    private JTextField makeTextField(String placeholder) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) { paintField(g, this); super.paintComponent(g); }
        };
        f.setOpaque(false);
        f.setBorder(BorderFactory.createEmptyBorder(0, 40, 0, 12));
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setForeground(TEXT_MUTED);
        f.setCaretColor(BLUE_BTN);
        f.setText(placeholder);
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (f.getText().equals(placeholder)) { f.setText(""); f.setForeground(TEXT_DARK); }
                f.repaint();
            }
            public void focusLost(FocusEvent e) {
                if (f.getText().isEmpty()) { f.setText(placeholder); f.setForeground(TEXT_MUTED); }
                f.repaint();
            }
        });
        return f;
    }


    private JPasswordField makePasswordField() {
        JPasswordField f = new JPasswordField() {
            @Override protected void paintComponent(Graphics g) { paintField(g, this); super.paintComponent(g); }
        };
        f.setOpaque(false);
        f.setBorder(BorderFactory.createEmptyBorder(0, 40, 0, 12));
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setForeground(TEXT_DARK);
        f.setCaretColor(BLUE_BTN);
        f.setEchoChar('●');
        return f;
    }


    private void paintField(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(WHITE);
        g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 10, 10);
        boolean focused = c.isFocusOwner();
        g2.setColor(focused ? FIELD_FOCUS : FIELD_BORDER);
        g2.setStroke(new BasicStroke(focused ? 1.8f : 1f));
        g2.drawRoundRect(0, 0, c.getWidth()-1, c.getHeight()-1, 10, 10);
        g2.dispose();
    }


    private JLabel makeFieldIcon(JComponent field, String icon) {
        JLabel lbl = new JLabel(icon, SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lbl.setForeground(TEXT_MUTED);
        Rectangle b = field.getBounds();
        lbl.setBounds(b.x + 12, b.y + 13, 20, 20);
        return lbl;
    }


    private String generateCaptcha() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }


    private boolean isBCryptHash(String password) {
        return password != null
            && password.matches("^\\$2[aby]\\$(0[4-9]|[12][0-9]|30)\\$.{53}$");
    }

    private boolean verifyPassword(String rawPassword, String storedPassword) {
        if (storedPassword == null) return false;
        storedPassword = storedPassword.trim();

        try {
            if (isBCryptHash(storedPassword)) {
                return BCrypt.checkpw(rawPassword, storedPassword);
            }

            // Hỗ trợ tài khoản cũ đang lưu mật khẩu thường trong SQL.
            // Sau khi đăng nhập đúng, chương trình sẽ tự mã hóa lại ở migratePlainPasswordIfNeeded().
            return rawPassword.equals(storedPassword);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private void migratePlainPasswordIfNeeded(Connection conn, String username,
                                             String rawPassword, String storedPassword) throws SQLException {
        if (storedPassword == null) return;
        storedPassword = storedPassword.trim();

        // Nếu đã là BCrypt hợp lệ thì không cập nhật nữa.
        if (isBCryptHash(storedPassword)) return;

        // Chỉ mã hóa lại khi mật khẩu thường trong DB thật sự khớp mật khẩu vừa nhập.
        if (!rawPassword.equals(storedPassword)) return;

        String newHash = BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
        String sql = "UPDATE TaiKhoan SET password=? WHERE username=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setString(2, username);
            ps.executeUpdate();
        }
    }

    private void doLogin() {
        String placeholder = "USERNAME";
        String user = txtUsername.getText().trim();
        String pass = new String(txtPassword.getPassword());
        String cap  = txtCaptcha.getText().trim();


        if (user.equals(placeholder) || user.isEmpty() || pass.isEmpty()) {
            showStatus("Vui lòng nhập đầy đủ thông tin!", ERROR_RED);
            shakeField(user.equals(placeholder)||user.isEmpty() ? txtUsername : txtPassword);
            return;
        }
        if (!cap.equalsIgnoreCase(captchaCode)) {
            showStatus("Mã xác thực không đúng!", ERROR_RED);
            shakeField(txtCaptcha);
            captchaCode = generateCaptcha();
            captchaLabel.repaint();
            txtCaptcha.setText("");
            return;
        }

        btnLogin.setText("ĐANG KIỂM TRA...");
        btnLogin.setEnabled(false);
        statusLabel.setText("");

        SwingWorker<String,Void> worker = new SwingWorker<>() {
            @Override protected String doInBackground() throws Exception {
                Connection conn = quanlynhanghi_khachsan.getConnection();
                String sql = "SELECT password, role FROM TaiKhoan WHERE username=?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, user);
                ResultSet rs = ps.executeQuery();
                String vaiTro = null;
                if (rs.next()) {
                    String storedPassword = rs.getString("password");
                    if (verifyPassword(pass, storedPassword)) {
                        vaiTro = rs.getString("role");
                        migratePlainPasswordIfNeeded(conn, user, pass, storedPassword);
                    }
                }
                rs.close(); ps.close(); conn.close();
                return vaiTro;
            }
            @Override protected void done() {
                try {
                    String vaiTro = get();
                    if (vaiTro != null) {
                        showStatus("Đăng nhập thành công!", SUCCESS_GRN);
                        Timer delay = new Timer(600, ev -> {
                            new MenuGUI(vaiTro).setVisible(true);
                            dispose();
                        });
                        delay.setRepeats(false); delay.start();
                    } else {
                        btnLogin.setText("LOGIN"); btnLogin.setEnabled(true);
                        showStatus("Sai tên đăng nhập hoặc mật khẩu!", ERROR_RED);
                        shakeField(txtPassword); txtPassword.setText("");
                        captchaCode = generateCaptcha(); captchaLabel.repaint(); txtCaptcha.setText("");
                    }
                } catch (Exception ex) {
                    btnLogin.setText("LOGIN"); btnLogin.setEnabled(true);
                    showStatus("Lỗi kết nối: " + ex.getMessage(), ERROR_RED);
                }
            }
        };
        worker.execute();
    }


    private void confirmExit() {
        boolean confirm = CustomDialog.showConfirm(this,
                "Bạn có chắc chắn muốn thoát?",
                "Xác nhận thoát");
        if (confirm) System.exit(0);
    }


    private void showStatus(String msg, Color color) {
        statusLabel.setForeground(color);
        statusLabel.setText(msg);
    }


    private void shakeField(JComponent field) {
        int origX = field.getX();
        int[] ticks = {-8, 8, -6, 6, -4, 4, -2, 2, 0};
        if (shakeTimer != null) shakeTimer.stop();
        shakeTimer = new Timer(30, null);
        final int[] idx = {0};
        shakeTimer.addActionListener(e -> {
            if (idx[0] < ticks.length)
                field.setLocation(origX + ticks[idx[0]++], field.getY());
            else { field.setLocation(origX, field.getY()); shakeTimer.stop(); }
        });
        shakeTimer.start();
    }
}

