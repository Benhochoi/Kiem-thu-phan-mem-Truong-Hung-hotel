package data.GUI;

import data.NhanVien;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * NhanVienGUI – màn hình quản lý Nhân Viên.
 * CRUD: Xem, Thêm, Sửa, Xóa.
 * Đặc biệt: Hiển thị combo box cho trường ChucVu.
 */
public class NhanVienGUI extends BaseTableGUI {

    public NhanVienGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "NhanVien"; }
    @Override protected String getSqlTableName()     { return "NhanVien"; }
    @Override protected String getPrimaryKeyColumn() { return "MaNhanVien"; }
}
