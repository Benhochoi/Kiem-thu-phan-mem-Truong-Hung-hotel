package data.GUI;

/**
 * HoaDonGUI – màn hình quản lý Hóa Đơn.
 * Đặc biệt:
 *  - Chỉ cho phép Cập Nhật trạng thái thanh toán.
 */
public class HoaDonGUI extends BaseTableGUI {

    public HoaDonGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "HoaDon"; }
    @Override protected String getSqlTableName()     { return "HoaDon"; }
    @Override protected String getPrimaryKeyColumn() { return "MaHoaDon"; }

    // ─── Ẩn Thêm + Xóa; chỉ giữ Cập Nhật + Làm Trống ─────────────────────
    @Override
    protected void syncDetailButtons() {
        if (detailBtnAddNew == null) return;
        boolean canModify = ctx.canModifyTable(getTableKey());
        String tip = canModify ? null : "Quyền " + ctx.getRoleDisplayName() + " chỉ được xem mục này";

        // HoaDon: không thêm, không xóa
        detailBtnAddNew.setVisible(false); detailBtnAddNew.setEnabled(false);
        detailBtnDelete.setVisible(false); detailBtnDelete.setEnabled(false);

        detailBtnUpdate.setVisible(canModify); detailBtnUpdate.setEnabled(canModify);
        detailBtnClear.setVisible(canModify);  detailBtnClear.setEnabled(canModify);

        if (!canModify) {
            detailBtnUpdate.setToolTipText(tip);
            detailBtnClear.setToolTipText(tip);
        }
    }

    @Override
    protected String[] getStatusOptions(String columnLower) {
        if (columnLower.contains("phuongthuc")) {
            return new String[]{"Tiền mặt", "Chuyển khoản", "Thẻ tín dụng", "Ví điện tử"};
        }
        // trangthaithanhtoan
        return new String[]{"DA_THANH_TOAN", "CHUA_THANH_TOAN", "CHO_THANH_TOAN"};
    }
}
