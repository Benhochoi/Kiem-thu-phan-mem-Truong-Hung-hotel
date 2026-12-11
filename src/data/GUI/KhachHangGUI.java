package data.GUI;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * KhachHangGUI – màn hình quản lý Khách Hàng.
 * CRUD: Xem, Thêm, Sửa, Xóa.
 */
public class KhachHangGUI extends BaseTableGUI {

    public KhachHangGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "KhachHang"; }
    @Override protected String getSqlTableName()     { return "KhachHang"; }
    @Override protected String getPrimaryKeyColumn() { return "MaKhachHang"; }

    /** Ẩn cột TenKhachHang (username nội bộ) khỏi bảng và form nhập liệu */
    @Override
    protected Set<String> getHiddenColumns() {
        return new HashSet<>(Arrays.asList("TenKhachHang"));
    }

    @Override
    protected String[] getStatusOptions(String columnLower) {
        return new String[]{"Hoạt động", "Khóa"};
    }
}
