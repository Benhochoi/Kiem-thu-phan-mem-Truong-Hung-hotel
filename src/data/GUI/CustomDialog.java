package data.GUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

public class CustomDialog extends JDialog {
    private Point initialClick;
    private boolean confirmed = false;

    public enum Type {
        ERROR, SUCCESS, INFO, CONFIRM
    }

    public CustomDialog(Frame owner, String message, String title, Type type) {
        super(owner, true);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(new Color(210, 225, 245));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        mainPanel.setOpaque(false);
        mainPanel.setBorder(new EmptyBorder(1, 1, 1, 1));
        setContentPane(mainPanel);

        // Title Bar
        JPanel titleBar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(14, 79, 164));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 10, 16, 16);
                g2.fillRect(0, 10, getWidth(), getHeight() - 10);
                g2.dispose();
            }
        };
        titleBar.setOpaque(false);
        titleBar.setPreferredSize(new Dimension(420, 40));
        titleBar.setBorder(new EmptyBorder(0, 16, 0, 16));

        // Window Dragger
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

        JLabel titleText = new JLabel(title);
        titleText.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titleText.setForeground(Color.WHITE);
        titleBar.add(titleText, BorderLayout.WEST);

        // Standard ASCII 'X' to avoid character encoding issues
        JButton closeBtn = new JButton("X") {
            {
                setContentAreaFilled(false);
                setFocusPainted(false);
                setBorderPainted(false);
                setForeground(new Color(255, 255, 255, 220));
                setFont(new Font("Segoe UI", Font.BOLD, 14));
                setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
        };
        closeBtn.addActionListener(e -> dispose());
        titleBar.add(closeBtn, BorderLayout.EAST);
        mainPanel.add(titleBar, BorderLayout.NORTH);

        // Body
        JPanel bodyPanel = new JPanel(new BorderLayout(15, 0));
        bodyPanel.setOpaque(false);
        bodyPanel.setBorder(new EmptyBorder(20, 20, 15, 20));

        // Icon Component
        JComponent iconComponent = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int cx = getWidth() / 2;
                int cy = getHeight() / 2;

                if (type == Type.ERROR) {
                    g2.setColor(new Color(255, 230, 230));
                    g2.fillOval(cx - 20, cy - 20, 40, 40);

                    g2.setColor(new Color(220, 60, 60));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawOval(cx - 20, cy - 20, 39, 39);

                    g2.setColor(new Color(230, 70, 70));
                    g2.fillOval(cx - 16, cy - 16, 32, 32);

                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 6, cy - 6, cx + 6, cy + 6);
                    g2.drawLine(cx + 6, cy - 6, cx - 6, cy + 6);
                } else if (type == Type.SUCCESS) {
                    g2.setColor(new Color(230, 250, 240));
                    g2.fillOval(cx - 20, cy - 20, 40, 40);

                    g2.setColor(new Color(40, 180, 120));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawOval(cx - 20, cy - 20, 39, 39);

                    g2.setColor(new Color(50, 200, 140));
                    g2.fillOval(cx - 16, cy - 16, 32, 32);

                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 7, cy, cx - 2, cy + 5);
                    g2.drawLine(cx - 2, cy + 5, cx + 7, cy - 5);
                } else if (type == Type.CONFIRM) {
                    g2.setColor(new Color(255, 245, 220));
                    g2.fillOval(cx - 20, cy - 20, 40, 40);

                    g2.setColor(new Color(220, 160, 30));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawOval(cx - 20, cy - 20, 39, 39);

                    g2.setColor(new Color(240, 180, 40));
                    g2.fillOval(cx - 16, cy - 16, 32, 32);

                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
                    FontMetrics fm = g2.getFontMetrics();
                    String t = "!";
                    int tx = cx - fm.stringWidth(t) / 2;
                    int ty = cy - fm.getHeight() / 2 + fm.getAscent();
                    g2.drawString(t, tx, ty - 1);
                } else {
                    g2.setColor(new Color(235, 245, 255));
                    g2.fillOval(cx - 20, cy - 20, 40, 40);

                    g2.setColor(new Color(30, 120, 220));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawOval(cx - 20, cy - 20, 39, 39);

                    g2.setColor(new Color(40, 140, 240));
                    g2.fillOval(cx - 16, cy - 16, 32, 32);

                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                    FontMetrics fm = g2.getFontMetrics();
                    String t = "i";
                    int tx = cx - fm.stringWidth(t) / 2;
                    int ty = cy - fm.getHeight() / 2 + fm.getAscent();
                    g2.drawString(t, tx, ty - 1);
                }
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(48, 48);
            }
        };
        bodyPanel.add(iconComponent, BorderLayout.WEST);

        // Text
        JLabel lblMessage = new JLabel("<html><body style='font-family:Segoe UI; font-size:11px; color:#1A2E4C;'>" 
                + message.replace("\n", "<br>") + "</body></html>");
        bodyPanel.add(lblMessage, BorderLayout.CENTER);
        mainPanel.add(bodyPanel, BorderLayout.CENTER);

        // Footer / Button
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(0, 0, 16, 0));

        if (type == Type.CONFIRM) {
            // Yes Button
            JButton yesBtn = new JButton("Yes") {
                {
                    setContentAreaFilled(false);
                    setFocusPainted(false);
                    setBorderPainted(false);
                    setForeground(Color.WHITE);
                    setFont(new Font("Segoe UI", Font.BOLD, 12));
                    setPreferredSize(new Dimension(90, 32));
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
                    
                    // CRITICAL FIX: Set text color to white before drawing text
                    g2.setColor(Color.WHITE);
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    String txt = getText();
                    int tx = (getWidth() - fm.stringWidth(txt)) / 2;
                    int ty = getHeight() / 2 - fm.getHeight() / 2 + fm.getAscent();
                    g2.drawString(txt, tx, ty - 1);
                    g2.dispose();
                }
            };
            yesBtn.addActionListener(e -> {
                confirmed = true;
                dispose();
            });

            // No Button
            JButton noBtn = new JButton("No") {
                {
                    setContentAreaFilled(false);
                    setFocusPainted(false);
                    setBorderPainted(false);
                    setForeground(new Color(14, 79, 164));
                    setFont(new Font("Segoe UI", Font.BOLD, 12));
                    setPreferredSize(new Dimension(90, 32));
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
                    
                    // CRITICAL FIX: Set text color to blue before drawing text
                    g2.setColor(new Color(14, 79, 164));
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    String txt = getText();
                    int tx = (getWidth() - fm.stringWidth(txt)) / 2;
                    int ty = getHeight() / 2 - fm.getHeight() / 2 + fm.getAscent();
                    g2.drawString(txt, tx, ty - 1);
                    g2.dispose();
                }
            };
            noBtn.addActionListener(e -> {
                confirmed = false;
                dispose();
            });

            footer.add(yesBtn);
            footer.add(noBtn);
        } else {
            JButton okButton = new JButton("OK") {
                {
                    setContentAreaFilled(false);
                    setFocusPainted(false);
                    setBorderPainted(false);
                    setForeground(Color.WHITE);
                    setFont(new Font("Segoe UI", Font.BOLD, 12));
                    setPreferredSize(new Dimension(100, 32));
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

                    // CRITICAL FIX: Set text color to white before drawing text
                    g2.setColor(Color.WHITE);
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    String txt = getText();
                    int tx = (getWidth() - fm.stringWidth(txt)) / 2;
                    int ty = getHeight() / 2 - fm.getHeight() / 2 + fm.getAscent();
                    g2.drawString(txt, tx, ty - 1);

                    g2.dispose();
                }
            };
            okButton.addActionListener(e -> dispose());
            footer.add(okButton);
        }
        mainPanel.add(footer, BorderLayout.SOUTH);

        pack();
        int width = Math.max(getWidth(), 420);
        int height = Math.max(getHeight(), 160);
        setSize(width, height);
        
        if (owner != null) {
            setLocationRelativeTo(owner);
        } else {
            setLocationRelativeTo(null);
        }
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public static void showError(Component parent, String message) {
        Frame owner = getParentFrame(parent);
        CustomDialog d = new CustomDialog(owner, message, "Lỗi", Type.ERROR);
        d.setVisible(true);
    }

    public static void showSuccess(Component parent, String message) {
        Frame owner = getParentFrame(parent);
        CustomDialog d = new CustomDialog(owner, message, "Thành Công", Type.SUCCESS);
        d.setVisible(true);
    }

    public static void showInfo(Component parent, String message, String title) {
        Frame owner = getParentFrame(parent);
        CustomDialog d = new CustomDialog(owner, message, title, Type.INFO);
        d.setVisible(true);
    }

    public static boolean showConfirm(Component parent, String message, String title) {
        Frame owner = getParentFrame(parent);
        CustomDialog d = new CustomDialog(owner, message, title, Type.CONFIRM);
        d.setVisible(true);
        return d.isConfirmed();
    }

    private static Frame getParentFrame(Component parent) {
        if (parent == null) return null;
        if (parent instanceof Frame) return (Frame) parent;
        return (Frame) SwingUtilities.getAncestorOfClass(Frame.class, parent);
    }
}
