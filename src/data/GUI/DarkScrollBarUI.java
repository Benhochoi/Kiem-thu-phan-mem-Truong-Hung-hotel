package data.GUI;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * DarkScrollBarUI – custom scrollbar UI dùng chung cho toàn bộ giao diện.
 * Tách từ inner class của QuanLyGUI.
 */
public class DarkScrollBarUI extends BasicScrollBarUI {

    @Override
    protected void configureScrollBarColors() {
        thumbColor = new Color(100, 150, 220, 160);
        trackColor = new Color(0, 0, 0, 30);
    }

    @Override
    protected JButton createDecreaseButton(int o) { return zeroBtn(); }

    @Override
    protected JButton createIncreaseButton(int o) { return zeroBtn(); }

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
