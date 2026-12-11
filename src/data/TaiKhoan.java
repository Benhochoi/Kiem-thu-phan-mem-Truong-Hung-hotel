package data;

import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class TaiKhoan {

    private static class Cols {
        String username;
        String password;
        String role;
        String maNhanVien;
    }

    // =========================
    // RELOAD TÀI KHOẢN LÊN BẢNG
    // Đồng bộ đúng cấu trúc SQL hiện tại:
    // TaiKhoan(username, password, role, MaNhanVien)
    // =========================
    public static void reloadTaiKhoan(DefaultTableModel model) {
        model.setRowCount(0);
        model.setColumnIdentifiers(new String[]{
                "Tên đăng nhập", "Mật khẩu", "Vai trò", "Mã nhân viên"
        });

        try {
            Cols c = resolveTaiKhoanColumns();

            String sql = "SELECT "
                    + q(c.username) + ", "
                    + q(c.password) + ", "
                    + q(c.role) + ", "
                    + (c.maNhanVien == null ? "CAST(NULL AS VARCHAR(10)) AS MaNhanVien" : q(c.maNhanVien))
                    + " FROM dbo.TaiKhoan"
                    + " ORDER BY " + q(c.role) + ", " + q(c.username);

            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getString(1),
                            rs.getString(2),
                            rs.getString(3),
                            rs.getString(4)
                    });
                }
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Lỗi tải bảng TaiKhoan:\n" + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================
    // THÊM TÀI KHOẢN
    // =========================
    public static void themTaiKhoanGUI(JFrame parent) {
        try {
            Cols c = resolveTaiKhoanColumns();

            JTextField txtUsername = new JTextField();
            JPasswordField txtPassword = new JPasswordField();
            JComboBox<String> cboRole = new JComboBox<>(new String[]{
                    "ADMIN", "QUAN_LY", "LE_TAN", "NHANVIEN", "STAFF"
            });
            JTextField txtMaNhanVien = new JTextField();

            Object[] obj = {
                    "Tên đăng nhập:", txtUsername,
                    "Mật khẩu:", txtPassword,
                    "Vai trò:", cboRole,
                    "Mã nhân viên:", txtMaNhanVien,
                    "Ghi chú:", "Mã nhân viên có thể để trống nếu tài khoản không gắn với nhân viên"
            };

            int result = JOptionPane.showConfirmDialog(
                    parent, obj, "Thêm Tài Khoản", JOptionPane.OK_CANCEL_OPTION
            );

            if (result != JOptionPane.OK_OPTION) return;

            String username = txtUsername.getText().trim();
            String password = new String(txtPassword.getPassword()).trim();
            String role = String.valueOf(cboRole.getSelectedItem()).trim();
            String maNhanVien = txtMaNhanVien.getText().trim();

            if (!validateInput(parent, username, password, role, maNhanVien, true, null)) return;

            StringBuilder sql = new StringBuilder();
            sql.append("INSERT INTO dbo.TaiKhoan (")
                    .append(q(c.username)).append(", ")
                    .append(q(c.password)).append(", ")
                    .append(q(c.role));

            if (c.maNhanVien != null) {
                sql.append(", ").append(q(c.maNhanVien));
            }

            sql.append(") VALUES (?, ?, ?");

            if (c.maNhanVien != null) {
                sql.append(", ?");
            }

            sql.append(")");

            String hashedPassword = hashPasswordIfNeeded(password);

            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql.toString())) {

                ps.setString(1, username);
                ps.setString(2, hashedPassword);
                ps.setString(3, role);

                if (c.maNhanVien != null) {
                    if (maNhanVien.isEmpty()) ps.setNull(4, Types.VARCHAR);
                    else ps.setString(4, maNhanVien);
                }

                ps.executeUpdate();
                JOptionPane.showMessageDialog(parent, "Thêm tài khoản thành công!");
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent,
                    "Lỗi thêm tài khoản:\n" + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================
    // SỬA TÀI KHOẢN
    // =========================
    public static void suaTaiKhoanGUI(JFrame parent, JTable table) {
        int viewRow = table.getSelectedRow();

        if (viewRow == -1) {
            JOptionPane.showMessageDialog(parent, "Chọn tài khoản cần sửa!");
            return;
        }

        int row = table.convertRowIndexToModel(viewRow);
        DefaultTableModel model = (DefaultTableModel) table.getModel();

        try {
            Cols c = resolveTaiKhoanColumns();

            String oldUsername = findCell(model, row, "username", "Tên đăng nhập", 0);
            String oldPassword = findCell(model, row, "password", "Mật khẩu", 1);
            String oldRole = findCell(model, row, "role", "Vai trò", 2);
            String oldMaNhanVien = findCell(model, row, "MaNhanVien", "Mã nhân viên", 3);

            JTextField txtUsername = new JTextField(oldUsername);
            JPasswordField txtPassword = new JPasswordField(oldPassword);
            JComboBox<String> cboRole = new JComboBox<>(new String[]{
                    "ADMIN", "QUAN_LY", "LE_TAN", "NHANVIEN", "STAFF"
            });
            JTextField txtMaNhanVien = new JTextField(oldMaNhanVien);

            cboRole.setSelectedItem(oldRole);

            Object[] obj = {
                    "Tên đăng nhập:", txtUsername,
                    "Mật khẩu:", txtPassword,
                    "Vai trò:", cboRole,
                    "Mã nhân viên:", txtMaNhanVien
            };

            int result = JOptionPane.showConfirmDialog(
                    parent, obj, "Sửa Tài Khoản", JOptionPane.OK_CANCEL_OPTION
            );

            if (result != JOptionPane.OK_OPTION) return;

            String username = txtUsername.getText().trim();
            String password = new String(txtPassword.getPassword()).trim();
            String role = String.valueOf(cboRole.getSelectedItem()).trim();
            String maNhanVien = txtMaNhanVien.getText().trim();

            if (!validateInput(parent, username, password, role, maNhanVien, false, oldUsername)) return;

            StringBuilder sql = new StringBuilder();
            sql.append("UPDATE dbo.TaiKhoan SET ")
                    .append(q(c.username)).append("=?, ")
                    .append(q(c.password)).append("=?, ")
                    .append(q(c.role)).append("=?");

            if (c.maNhanVien != null) {
                sql.append(", ").append(q(c.maNhanVien)).append("=?");
            }

            sql.append(" WHERE ").append(q(c.username)).append("=?");

            String hashedPassword = hashPasswordIfNeeded(password);

            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql.toString())) {

                int index = 1;
                ps.setString(index++, username);
                ps.setString(index++, hashedPassword);
                ps.setString(index++, role);

                if (c.maNhanVien != null) {
                    if (maNhanVien.isEmpty()) ps.setNull(index++, Types.VARCHAR);
                    else ps.setString(index++, maNhanVien);
                }

                ps.setString(index, oldUsername);
                ps.executeUpdate();

                JOptionPane.showMessageDialog(parent, "Sửa tài khoản thành công!");
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent,
                    "Lỗi sửa tài khoản:\n" + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================
    // XÓA TÀI KHOẢN
    // =========================
    public static void xoaTaiKhoanGUI(JFrame parent, JTable table) {
        int viewRow = table.getSelectedRow();

        if (viewRow == -1) {
            JOptionPane.showMessageDialog(parent, "Chọn tài khoản cần xóa!");
            return;
        }

        int row = table.convertRowIndexToModel(viewRow);
        DefaultTableModel model = (DefaultTableModel) table.getModel();

        try {
            Cols c = resolveTaiKhoanColumns();
            String username = findCell(model, row, "username", "Tên đăng nhập", 0);

            int confirm = JOptionPane.showConfirmDialog(parent,
                    "Bạn có chắc chắn muốn xóa tài khoản \"" + username + "\"?",
                    "Xác nhận xóa", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (confirm != JOptionPane.YES_OPTION) return;

            String sql = "DELETE FROM dbo.TaiKhoan WHERE " + q(c.username) + "=?";

            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, username);
                ps.executeUpdate();

                JOptionPane.showMessageDialog(parent, "Xóa tài khoản thành công!");
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent,
                    "Lỗi xóa tài khoản:\n" + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================
    // HASH MẬT KHẨU
    // =========================
    private static String hashPasswordIfNeeded(String password) {
        if (password == null) return null;
        password = password.trim();
        if (password.isEmpty()) return password;

        // Nếu đang là BCrypt hợp lệ thì giữ nguyên để tránh hash chồng hash
        // khi admin chỉ sửa vai trò hoặc mã nhân viên.
        if (isBCryptHash(password)) {
            return password;
        }

        // Nếu admin nhập mật khẩu thường thì tự động mã hóa trước khi lưu SQL.
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    private static boolean isBCryptHash(String password) {
        return password != null
                && password.matches("^\\$2[aby]\\$(0[4-9]|[12][0-9]|30)\\$.{53}$");
    }

    // =========================
    // VALIDATE
    // =========================
    private static boolean validateInput(JFrame parent, String username, String password,
                                         String role, String maNhanVien,
                                         boolean isAdd, String oldUsername) {
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Tên đăng nhập không được để trống!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        if (password.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Mật khẩu không được để trống!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        if (password.length() < 3) {
            JOptionPane.showMessageDialog(parent,
                    "Mật khẩu phải có ít nhất 3 ký tự!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        if (role == null || role.trim().isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Vai trò không được để trống!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        if ((isAdd || oldUsername == null || !username.equalsIgnoreCase(oldUsername))
                && isUsernameExists(username, oldUsername)) {
            JOptionPane.showMessageDialog(parent,
                    "Tên đăng nhập \"" + username + "\" đã tồn tại!",
                    "Trùng dữ liệu", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        if (!maNhanVien.isEmpty() && !isNhanVienExists(maNhanVien)) {
            JOptionPane.showMessageDialog(parent,
                    "Mã nhân viên \"" + maNhanVien + "\" không tồn tại trong bảng NhanVien!",
                    "Sai dữ liệu", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        return true;
    }

    private static boolean isUsernameExists(String username, String excludeUsername) {
        String sql = "SELECT COUNT(*) FROM dbo.TaiKhoan WHERE username=?";

        if (excludeUsername != null && !excludeUsername.trim().isEmpty()) {
            sql += " AND username<>?";
        }

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);

            if (excludeUsername != null && !excludeUsername.trim().isEmpty()) {
                ps.setString(2, excludeUsername);
            }

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return true;
        }
    }

    private static boolean isNhanVienExists(String maNhanVien) {
        String sql = "SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien=?";

        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, maNhanVien);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // =========================
    // MAP CỘT DB
    // =========================
    private static Cols resolveTaiKhoanColumns() throws SQLException {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT TOP 0 * FROM dbo.TaiKhoan")) {

            ResultSetMetaData md = rs.getMetaData();
            Cols c = new Cols();

            for (int i = 1; i <= md.getColumnCount(); i++) {
                String col = md.getColumnName(i);

                if (col.equalsIgnoreCase("username")
                        || col.equalsIgnoreCase("TenDangNhap")
                        || col.equalsIgnoreCase("UserName")) {
                    c.username = col;
                } else if (col.equalsIgnoreCase("password")
                        || col.equalsIgnoreCase("MatKhau")) {
                    c.password = col;
                } else if (col.equalsIgnoreCase("role")
                        || col.equalsIgnoreCase("VaiTro")) {
                    c.role = col;
                } else if (col.equalsIgnoreCase("MaNhanVien")) {
                    c.maNhanVien = col;
                }
            }

            if (c.username == null || c.password == null || c.role == null) {
                throw new SQLException("Bảng TaiKhoan cần tối thiểu 3 cột: username, password, role.");
            }

            return c;
        }
    }

    private static String q(String col) {
        return "[" + col.replace("]", "]]") + "]";
    }

    private static String findCell(DefaultTableModel model, int row,
                                   String dbColumn, String uiColumn, int fallbackIndex) {
        int index = model.findColumn(dbColumn);

        if (index < 0) {
            index = model.findColumn(uiColumn);
        }

        if (index < 0 && fallbackIndex >= 0 && fallbackIndex < model.getColumnCount()) {
            index = fallbackIndex;
        }

        if (index < 0) return "";

        Object v = model.getValueAt(row, index);
        return v == null ? "" : String.valueOf(v).trim();
    }
}
