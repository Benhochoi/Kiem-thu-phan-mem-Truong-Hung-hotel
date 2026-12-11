package data.GUI;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * StatusBarGUI – thanh trạng thái phía dưới cùng của QuanLyGUI.
 * Expose JLabel statusLabel để QuanLyGUI cập nhật nội dung qua setStatus().
 */
public class StatusBarGUI extends JPanel {

    private static final Color STATUSBAR_BG = new Color(18, 60, 130);
    private static final Color TEXT_MUTED   = new Color(200, 225, 255, 180);
    private static final Color TEXT_DIM     = new Color(160, 195, 240, 130);

    private final JLabel statusLabel;

    public StatusBarGUI() {
        setLayout(new BorderLayout());
        setBackground(STATUSBAR_BG);
        setOpaque(true);
        setPreferredSize(new Dimension(0, 30));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 60)),
            new EmptyBorder(5, 16, 5, 16)
        ));

        statusLabel = new JLabel("● Sẵn sàng.");
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_MUTED);
        add(statusLabel, BorderLayout.WEST);

        JLabel rightLabel = new JLabel("Truong Hung Hotel Management System  •  2026");
        rightLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        rightLabel.setForeground(TEXT_DIM);
        add(rightLabel, BorderLayout.EAST);
    }

    /** Trả về JLabel để QuanLyGUI lưu reference và gọi setText/setForeground. */
    public JLabel getStatusLabel() {
        return statusLabel;
    }
}
