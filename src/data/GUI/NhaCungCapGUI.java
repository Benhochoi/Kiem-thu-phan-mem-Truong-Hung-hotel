package data.GUI;

/**
 * NhaCungCapGUI – màn hình quản lý Nhà Cung Cấp.
 * CRUD: Xem, Thêm, Sửa, Xóa.
 */
public class NhaCungCapGUI extends BaseTableGUI {

    public NhaCungCapGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "NhaCungCap"; }
    @Override protected String getSqlTableName()     { return "NhaCungCap"; }
    @Override protected String getPrimaryKeyColumn() { return "MaNhaCungCap"; }

    @Override
    protected String[] getStatusOptions(String columnLower) {
        return new String[]{"Hoạt động", "Khóa"};
    }
}
