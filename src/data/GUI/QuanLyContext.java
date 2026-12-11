package data.GUI;

import javax.swing.JFrame;

/**
 * Interface cho phép các panel con (TopBarGUI, SidebarGUI, TablePanelGUI)
 * giao tiếp ngược lại với QuanLyGUI mà không tạo vòng phụ thuộc.
 */
public interface QuanLyContext {

    /** Lấy role của người dùng hiện tại (ADMIN / QUAN_LY / LE_TAN / ...) */
    String getRole();

    /** Lấy tableKey đang được chọn (VD: "Phong", "PhieuThue", ...) */
    String getCurrentTable();

    /** Đặt tableKey hiện tại và reload bảng tương ứng */
    void setCurrentTable(String tableKey);

    /** Kiểm tra role có được phép truy cập bảng này không */
    boolean canAccessTable(String tableKey);

    /** Kiểm tra role có được phép thêm/sửa/xóa bảng này không */
    boolean canModifyTable(String tableKey);

    /** Hiển thị thông báo trên status bar */
    void setStatus(String msg);

    /** Reload bảng / dữ liệu hiện tại */
    void reloadCurrent();

    /** Lấy JFrame cha để làm parent cho JOptionPane */
    JFrame getFrame();

    /** Tên hiển thị của role hiện tại */
    String getRoleDisplayName();

    /** Chuyển sang màn hình Dashboard */
    void showDashboard();

    /** Chuyển sang màn hình bảng dữ liệu */
    void showTableView();
}
