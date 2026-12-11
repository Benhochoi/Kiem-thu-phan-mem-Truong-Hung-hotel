package data.GUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * PhongGUI – màn hình quản lý Phòng.
 * CRUD: Xem, Thêm, Sửa, Xóa.
 * Đặc biệt: MaPhong do người dùng nhập (allowEditPK = true).
 */
public class PhongGUI extends BaseTableGUI {

    public PhongGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "Phong"; }
    @Override protected String getSqlTableName()     { return "Phong"; }
    @Override protected String getPrimaryKeyColumn() { return "MaPhong"; }

    /** MaPhong do người dùng nhập thủ công */
    @Override
    protected boolean allowEditPK() { return true; }

    @Override
    protected String[] getStatusOptions(String columnLower) {
        // TinhTrang của Phòng
        return new String[]{"Trống", "Đang thuê", "Đã đặt", "Bảo trì"};
    }

    @Override
    protected JComponent createDetailInput(String columnName) {
        String lower = columnName.toLowerCase();

        // TinhTrang → combo
        if (lower.equals("tinhtrang")) {
            JComboBox<String> combo = new JComboBox<>(new String[]{"Trống", "Đang thuê", "Đã đặt", "Bảo trì"});
            styleDetailCombo(combo);
            return combo;
        }

        // Các trường khác dùng TextField (kể cả MaPhong – allowEditPK = true)
        JTextField txt = new JTextField();
        boolean isPK = columnName.equalsIgnoreCase(getPrimaryKeyColumn());
        txt.setEditable(!isPK || allowEditPK());
        txt.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txt.setForeground(new Color(30, 50, 80));
        txt.setBackground(Color.WHITE);
        txt.setDisabledTextColor(new Color(30, 50, 80));
        txt.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 225, 245), 1, true),
            new EmptyBorder(5, 8, 5, 8)
        ));
        return txt;
    }
}
