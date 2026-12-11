package data.GUI;

import data.HoaDon;
import data.PhieuThue;
import data.quanlynhanghi_khachsan;
import java.sql.*;
import java.util.ArrayList;

/**
 * PhieuThueGUI – màn hình quản lý Phiếu Thuê.
 *
 * Đặc biệt:
 *  - Nút "Thêm Mới" bị ẩn (phiếu tạo qua ThuePhongGUI).
 *  - reload() dùng query riêng có JOIN để lấy danh sách phòng.
 */
public class PhieuThueGUI extends BaseTableGUI {

    public PhieuThueGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "PhieuThue"; }
    @Override protected String getSqlTableName()     { return "PhieuThue"; }
    @Override protected String getPrimaryKeyColumn() { return "MaPhieuThue"; }

    // ─── Ẩn nút Thêm, đổi tên nút Xóa → "Hủy Phiếu" ───────────────────────
    @Override
    protected void syncDetailButtons() {
        if (detailBtnAddNew == null) return;
        boolean canModify = ctx.canModifyTable(getTableKey());
        String tip = canModify ? null : "Quyền " + ctx.getRoleDisplayName() + " chỉ được xem mục này";

        // Phiếu Thuê: không cho Thêm mới (phải dùng ThuePhongGUI)
        detailBtnAddNew.setVisible(false);
        detailBtnAddNew.setEnabled(false);

        detailBtnUpdate.setVisible(canModify); detailBtnUpdate.setEnabled(canModify);
        detailBtnDelete.setVisible(canModify); detailBtnDelete.setEnabled(canModify);
        detailBtnDelete.setText("✕  Hủy Phiếu");
        detailBtnClear.setVisible(canModify);  detailBtnClear.setEnabled(canModify);

        if (!canModify) {
            detailBtnUpdate.setToolTipText(tip);
            detailBtnDelete.setToolTipText(tip);
            detailBtnClear.setToolTipText(tip);
        }
    }

    // ─── Override update: kiểm tra trạng thái trước khi cho sửa ────────────
    @Override
    protected void update() {
        if (!canModify()) return;
        if (editingPrimaryKeyValue == null) {
            if (!loadPrimaryKeyFromSelectedRow()) {
                CustomDialog.showInfo(ctx.getFrame(),
                    "Vui lòng chọn một phiếu thuê trong bảng trước khi cập nhật!",
                    "Thông Báo");
                return;
            }
        }

        // Kiểm tra trạng thái hiện tại từ DB
        String sqlCheck = "SELECT TrangThai FROM dbo.PhieuThue WHERE MaPhieuThue = ?";
        String trangThaiHienTai = null;
        try (java.sql.Connection con = data.quanlynhanghi_khachsan.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(sqlCheck)) {
            ps.setString(1, editingPrimaryKeyValue);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) trangThaiHienTai = rs.getString("TrangThai");
            }
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi kiểm tra trạng thái phiếu:\n" + e.getMessage());
            return;
        }

        String code = PhieuThue.chuanHoaTrangThaiCode(trangThaiHienTai);
        if (PhieuThue.DANG_THUE.equals(code) || PhieuThue.DA_TRA.equals(code)) {
            String tenTrangThai = PhieuThue.hienThiTrangThai(trangThaiHienTai); 
            CustomDialog.showInfo(ctx.getFrame(),
                "Không thể sửa phiếu thuê đang ở trạng thái \"" + tenTrangThai + "\".\n" +
                "Chỉ được sửa phiếu có trạng thái: Đã đặt hoặc Đã hủy.",
                "Không Thể Sửa");
            return;
        }

        super.update();
    }

    // ─── Reload với JOIN để lấy danh sách phòng ─────────────────────────────
    @Override
    public void reload() {
        syncDetailButtons();
        if (sorter != null) sorter.setRowFilter(null);
        if (searchField != null) searchField.setText("");
        reloadPhieuThueData();
        buildDetailFormForCurrentTable();
        editingPrimaryKeyValue = null;
    }

    private void reloadPhieuThueData() {
        model.setRowCount(0);
        model.setColumnIdentifiers(new String[]{
            "MaPhieuThue", "MaKhachHang", "MaPhong", "SoPhong",
            "MaNhanVien", "NgayNhanPhong", "NgayTraDuKien", "NgayTraThucTe",
            "SoNguoi", "TienCoc", "TrangThai"
        });

        boolean coNgayTraThucTe = columnExists("PhieuThue", "NgayTraThucTe");
        String ngayTraSelect = coNgayTraThucTe
            ? "pt.NgayTraThucTe"
            : "CAST(NULL AS DATE) AS NgayTraThucTe";

        String sql = "SELECT pt.MaPhieuThue, pt.MaKhachHang, "
            + "pt.MaPhong, pt.MaNhanVien, "
            + "pt.NgayNhanPhong, pt.NgayTraDuKien, " + ngayTraSelect + ", "
            + "pt.SoNguoi, pt.TienCoc, pt.TrangThai "
            + "FROM dbo.PhieuThue pt "
            + "ORDER BY CASE pt.TrangThai "
            + "WHEN N'DANG_THUE' THEN 1 WHEN N'DA_DAT' THEN 2 WHEN N'DA_TRA' THEN 3 ELSE 4 END, "
            + "pt.NgayNhanPhong DESC";

        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            PhieuThue.ensureChiTietSchema(con);
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maPhieuThue   = rs.getString("MaPhieuThue");
                    String maPhongLegacy = rs.getString("MaPhong");
                    java.util.List<String> dsPhong = PhieuThue.layDanhSachPhong(con, maPhieuThue, maPhongLegacy);
                    String dsPhongHienThi = dsPhong.isEmpty()
                        ? (maPhongLegacy == null ? "" : maPhongLegacy)
                        : String.join(", ", dsPhong);
                    model.addRow(new Object[]{
                        maPhieuThue,
                        rs.getString("MaKhachHang"),
                        dsPhongHienThi,
                        dsPhong.size(),
                        rs.getString("MaNhanVien"),
                        rs.getDate("NgayNhanPhong"),
                        rs.getDate("NgayTraDuKien"),
                        rs.getDate("NgayTraThucTe"),
                        rs.getInt("SoNguoi"),
                        rs.getBigDecimal("TienCoc"),
                        hienThiTrangThaiPhieu(rs.getString("TrangThai"))
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            CustomDialog.showError(ctx.getFrame(),
                "Không tải được danh sách phiếu thuê.\n" + e.getMessage());
        }
    }

    // ─── Hủy Phiếu (override delete) ────────────────────────────────────────
    @Override
    protected void delete() {
        if (!canModify()) return;
        if (editingPrimaryKeyValue == null) {
            CustomDialog.showInfo(ctx.getFrame(),
                "Vui lòng chọn một dòng trong bảng trước khi hủy phiếu!",
                "Thông Báo");
            return;
        }

        String trangThaiHienTai = null;
        String maPhongLegacy    = null;
        java.util.List<String> danhSachPhong = new ArrayList<>();

        String sqlCheck = "SELECT pt.TrangThai, pt.MaPhong FROM dbo.PhieuThue pt WHERE pt.MaPhieuThue = ?";
        try (Connection conCheck = quanlynhanghi_khachsan.getConnection();
             PreparedStatement psCheck = conCheck.prepareStatement(sqlCheck)) {
            psCheck.setString(1, editingPrimaryKeyValue);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next()) {
                    trangThaiHienTai = rs.getString("TrangThai");
                    maPhongLegacy    = rs.getString("MaPhong");
                }
            }
            danhSachPhong = PhieuThue.layDanhSachPhong(conCheck, editingPrimaryKeyValue, maPhongLegacy);
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Lỗi kiểm tra phiếu thuê:\n" + e.getMessage());
            return;
        }

        String trangThaiCode = PhieuThue.chuanHoaTrangThaiCode(trangThaiHienTai);
        if (!PhieuThue.DA_DAT.equals(trangThaiCode)) {
            String tenTrangThai = PhieuThue.hienThiTrangThai(trangThaiHienTai);
            CustomDialog.showInfo(ctx.getFrame(),
                "Chỉ được hủy phiếu thuê đang ở trạng thái \"Đã đặt\"!\n"
                + "Trạng thái hiện tại: " + tenTrangThai,
                "Không Thể Hủy");
            return;
        }

        boolean confirm = CustomDialog.showConfirm(ctx.getFrame(),
            "Bạn có chắc chắn muốn hủy phiếu thuê " + editingPrimaryKeyValue + "?\n"
            + "• Trạng thái phiếu → Đã hủy\n"
            + "• Phòng " + String.join(", ", danhSachPhong) + " → Trống",
            "Xác Nhận Hủy Phiếu");
        if (!confirm) return;

        final java.util.List<String> finalDanhSachPhong = danhSachPhong;
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE dbo.PhieuThue SET TrangThai = N'DA_HUY' WHERE MaPhieuThue = ?")) {
                    ps.setString(1, editingPrimaryKeyValue);
                    ps.executeUpdate();
                }
                if (!finalDanhSachPhong.isEmpty()) {
                    PhieuThue.capNhatTinhTrangPhong(con, finalDanhSachPhong, "Trống");
                }
                HoaDon.huyHoaDonTheoPhieuThue(con, editingPrimaryKeyValue);
                con.commit();
                CustomDialog.showSuccess(ctx.getFrame(),
                    "Đã hủy phiếu thuê thành công!\n"
                    + "Phòng " + String.join(", ", finalDanhSachPhong) + " đã chuyển về Trống.");
                reload();
                ctx.setStatus("Đã hủy phiếu thuê " + editingPrimaryKeyValue + ".");
            } catch (Exception ex) {
                con.rollback();
                CustomDialog.showError(ctx.getFrame(),
                    "Lỗi hủy phiếu thuê:\n" + ex.getMessage());
            }
        } catch (Exception e) {
            CustomDialog.showError(ctx.getFrame(),
                "Không kết nối được cơ sở dữ liệu:\n" + e.getMessage());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────
    private String hienThiTrangThaiPhieu(String trangThai) {
        if (trangThai == null) return "";
        String s = trangThai.trim();
        if (s.equalsIgnoreCase("DA_DAT"))    return "Đã đặt";
        if (s.equalsIgnoreCase("DANG_THUE")) return "Đang thuê";
        if (s.equalsIgnoreCase("DA_TRA"))    return "Đã trả";
        if (s.equalsIgnoreCase("DA_HUY"))    return "Đã hủy";
        return s;
    }

    private boolean columnExists(String tableName, String columnName) {
        String sql = "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS "
            + "WHERE TABLE_SCHEMA = 'dbo' AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) { return false; }
    }

    @Override
    protected String[] getStatusOptions(String columnLower) {
        return new String[]{"Đã đặt", "Đang thuê", "Đã trả", "Đã hủy"};
    }
}
