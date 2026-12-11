package data.GUI;

import data.BCrypt;
import data.quanlynhanghi_khachsan;
import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * TaiKhoanGUI – màn hình quản lý Tài Khoản (chỉ ADMIN).
 *
 * Đặc biệt:
 *  - Trường "password" hiển thị dưới dạng JPasswordField.
 *  - Username (PK) do người dùng nhập thủ công khi thêm mới.
 *  - Validation trước khi insert/update: username không trùng, MaNhanVien tồn tại.
 */
public class TaiKhoanGUI extends BaseTableGUI {

    public TaiKhoanGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "TaiKhoan"; }
    @Override protected String getSqlTableName()     { return "TaiKhoan"; }
    @Override protected String getPrimaryKeyColumn() { return "username"; }

    /** Username (PK) do người dùng nhập thủ công */
    @Override
    protected boolean allowEditPK() { return true; }

    // ─── Input đặc biệt cho password ──────────────────────────────────────
    @Override
    protected JComponent createDetailInput(String columnName) {
        String lower = columnName.toLowerCase();

        // JPasswordField cho cột password/matkhau
        if (lower.contains("password") || lower.contains("matkhau")) {
            JPasswordField pass = new JPasswordField();
            pass.setFont(new Font("SansSerif", Font.PLAIN, 12));
            pass.setForeground(new Color(30, 50, 80));
            pass.setBackground(Color.WHITE);
            pass.setDisabledTextColor(new Color(30, 50, 80));
            pass.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 225, 245), 1, true),
                new EmptyBorder(5, 8, 5, 8)
            ));
            return pass;
        }

        // Combo cho role/vaitro
        if (lower.contains("vaitro") || lower.contains("role")) {
            JComboBox<String> combo = new JComboBox<>(
                new String[]{"ADMIN", "QUAN_LY", "LE_TAN", "NHANVIEN", "STAFF"});
            styleDetailCombo(combo);
            return combo;
        }

        // Combo cho trangthai
        if (lower.contains("trangthai")) {
            JComboBox<String> combo = new JComboBox<>(new String[]{"Hoạt động", "Khóa"});
            styleDetailCombo(combo);
            return combo;
        }

        // TextField mặc định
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

    // ─── Điền form: username đang sửa thì khóa field username ─────────────
    @Override
    protected void fillDetailFormFromSelectedRow() {
        super.fillDetailFormFromSelectedRow();
        // Khóa username khi đang sửa (không cho đổi PK)
        JComponent usernameComp = detailFields.get("username");
        if (usernameComp instanceof JTextField) {
            ((JTextField) usernameComp).setEditable(false);
        }
    }

    // ─── Làm trống: mở lại username để nhập mới ───────────────────────────
    @Override
    protected void clearDetailForm() {
        super.clearDetailForm();
        JComponent usernameComp = detailFields.get("username");
        if (usernameComp instanceof JTextField) {
            ((JTextField) usernameComp).setEditable(true);
        }
    }

    // ─── Insert với validation ─────────────────────────────────────────────
    @Override
    protected void insert() {
        if (!canModify()) return;
        if (!validateForm(true, null)) return;
        super.insert();
    }

    // ─── Update với validation ─────────────────────────────────────────────
    @Override
    protected void update() {
        if (!canModify()) return;
        if (!validateForm(false, editingPrimaryKeyValue)) return;
        super.update();
    }

    // ─── Validation ───────────────────────────────────────────────────────
    private boolean validateForm(boolean isInsert, String oldUsername) {
        String username   = asText(getDetailValueByColumn("username"));
        String password   = asText(getDetailValueByColumn("password"));
        String roleValue  = asText(getDetailValueByColumn("role"));
        String maNhanVien = asText(getDetailValueByColumn("MaNhanVien"));

        if (username.isEmpty()) {
            CustomDialog.showInfo(ctx.getFrame(), "Tên đăng nhập không được để trống!",
                "Thiếu dữ liệu");
            return false;
        }
        if (password.isEmpty()) {
            CustomDialog.showInfo(ctx.getFrame(), "Mật khẩu không được để trống!",
                "Thiếu dữ liệu");
            return false;
        }
        if (roleValue.isEmpty()) {
            CustomDialog.showInfo(ctx.getFrame(), "Vai trò không được để trống!",
                "Thiếu dữ liệu");
            return false;
        }
        if (isInsert || oldUsername == null || !username.equalsIgnoreCase(oldUsername)) {
            if (isTaiKhoanUsernameExists(username, oldUsername)) {
                CustomDialog.showInfo(ctx.getFrame(),
                    "Tên đăng nhập \"" + username + "\" đã tồn tại!",
                    "Trùng dữ liệu");
                return false;
            }
        }
        if (!maNhanVien.isEmpty() && !isNhanVienExists(maNhanVien)) {
            CustomDialog.showInfo(ctx.getFrame(),
                "Mã nhân viên \"" + maNhanVien + "\" không tồn tại trong bảng NhanVien!\n"
                + "Hãy để trống hoặc nhập đúng mã nhân viên.",
                "Sai dữ liệu");
            return false;
        }
        return true;
    }

    private boolean isTaiKhoanUsernameExists(String username, String excludeUsername) {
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
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi kiểm tra tài khoản trùng:\n" + e.getMessage());
            return true;
        }
    }

    private boolean isNhanVienExists(String maNhanVien) {
        String sql = "SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi kiểm tra mã nhân viên:\n" + e.getMessage());
            return false;
        }
    }

    @Override
    protected Object getDetailValue(JComponent comp) {
        Object val = super.getDetailValue(comp);
        if (val == null) return null;

        String colName = getColumnNameByDetailComponent(comp);
        if (isPasswordColumn(colName)) {
            return hashPasswordIfNeeded(val.toString());
        }
        return val;
    }

    /**
     * Kiểm tra cột mật khẩu. Dùng chung cho password hoặc MatKhau nếu DB đặt tên khác.
     */
    private boolean isPasswordColumn(String colName) {
        return colName != null
            && (colName.equalsIgnoreCase("password") || colName.equalsIgnoreCase("matkhau"));
    }

    /**
     * Nếu người dùng nhập mật khẩu thường thì mã hóa BCrypt trước khi lưu SQL.
     * Nếu giá trị đang là hash BCrypt hợp lệ thì giữ nguyên, tránh hash chồng hash khi chỉ sửa role/MaNhanVien.
     */
    private String hashPasswordIfNeeded(String password) {
        if (password == null) return null;
        password = password.trim();
        if (password.isEmpty()) return null;

        if (isBCryptHash(password)) {
            return password;
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    /**
     * BCrypt hợp lệ có độ dài 60 ký tự, dạng $2a$10$..., $2b$10$... hoặc $2y$10$...
     */
    private boolean isBCryptHash(String password) {
        return password != null
            && password.matches("^\\$2[aby]\\$(0[4-9]|[12][0-9]|30)\\$.{53}$");
    }
}
