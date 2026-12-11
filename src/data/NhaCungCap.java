package data;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;


public class NhaCungCap extends Nguoi {
    private String MaNhaCungCap;
    private String TenNCC; // CẬP NHẬT: Thêm trường Tên nhà cung cấp từ DB
    private String diaChi;


    // Constructor cập nhật theo đúng các trường trong Database của bạn
    public NhaCungCap(String ma, String tenNCC, String ho, String email, String diaChi, java.sql.Date ns, String sdt){
        // Truyền null cho cccd ở class cha Nguoi vì bảng này không dùng CCCD
        super(ho, email, ns, sdt, null);
        this.MaNhaCungCap = ma;
        this.TenNCC = tenNCC;
        this.diaChi = diaChi;
    }

    public String getMaNhaCungCap() { return MaNhaCungCap; }
    public String getTenNCC() { return TenNCC; }
    public String getDiaChi() { return diaChi; }


    public static List<NhaCungCap> xemDanhSachNhaCungCap(){
        List<NhaCungCap> list = new ArrayList<>();
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM NhaCungCap")){
            while(rs.next()){
                // CẬP NHẬT: Đọc đúng 7 cột từ ảnh Database của bạn
                list.add(new NhaCungCap(
                        rs.getString("MaNhaCungCap"),
                        rs.getString("TenNCC"),
                        rs.getString("HoTen"),
                        rs.getString("Email"),
                        rs.getString("DiaChi"),
                        rs.getDate("NgaySinh"),
                        rs.getString("SoDienThoai")
                ));
            }
        } catch(Exception e){ e.printStackTrace(); }
        return list;
    }


    public static void reloadNhaCungCap(DefaultTableModel model){
        model.setRowCount(0);
        // CẬP NHẬT: Tiêu đề bảng hiển thị đủ và đúng thứ tự dữ liệu
        model.setColumnIdentifiers(new String[]{"Mã NCC", "Tên NCC", "Người Đại Diện", "Email", "Ngày Sinh", "SĐT", "Địa Chỉ"});
        for(NhaCungCap n : xemDanhSachNhaCungCap()){
            model.addRow(new Object[]{n.MaNhaCungCap, n.TenNCC, n.hoTen, n.email, n.ngaySinh, n.soDienThoai, n.diaChi});
        }
    }


    // CRUD
    public boolean themNhaCungCap(){
        // CẬP NHẬT: Chỉ định rõ ràng 7 cột đích danh trong SQL Server
        String sql = "INSERT INTO NhaCungCap (MaNhaCungCap, TenNCC, HoTen, Email, NgaySinh, SoDienThoai, DiaChi) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, MaNhaCungCap);
            ps.setString(2, TenNCC);
            ps.setString(3, hoTen);
            ps.setString(4, email);
            ps.setDate(5, ngaySinh);
            ps.setString(6, soDienThoai);
            ps.setString(7, diaChi);
            return ps.executeUpdate() > 0;
        } catch(Exception e){ e.printStackTrace(); return false; }
    }


    public boolean suaNhaCungCap(){
        // CẬP NHẬT: Lệnh UPDATE chuẩn hóa theo các cột hiện tại
        String sql = "UPDATE NhaCungCap SET TenNCC=?, HoTen=?, Email=?, NgaySinh=?, SoDienThoai=?, DiaChi=? WHERE MaNhaCungCap=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, TenNCC);
            ps.setString(2, hoTen);
            ps.setString(3, email);
            ps.setDate(4, ngaySinh);
            ps.setString(5, soDienThoai);
            ps.setString(6, diaChi);
            ps.setString(7, MaNhaCungCap);
            return ps.executeUpdate() > 0;
        } catch(Exception e){ e.printStackTrace(); return false; }
    }


    public static boolean xoaNhaCungCap(String ma){
        String sql = "DELETE FROM NhaCungCap WHERE MaNhaCungCap=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ma);
            return ps.executeUpdate() > 0;
        } catch(Exception e){ e.printStackTrace(); return false; }
    }


    public static void xoaNhaCungCapGUI(JFrame parent, JTable table){
        int row = table.getSelectedRow();
        if(row == -1){ JOptionPane.showMessageDialog(parent, "Vui lòng chọn nhà cung cấp cần xóa!"); return; }
        int mr = table.convertRowIndexToModel(row);
        String ma = (String)table.getModel().getValueAt(mr, 0);
        String ten = (String)table.getModel().getValueAt(mr, 1);
        if (coHangHoaLienQuan(ma)) {
            JOptionPane.showMessageDialog(parent,
                    "Nhà cung cấp đang có hàng hóa liên quan.\nKhông xóa cứng — hãy ngừng nhập hàng hoặc đổi NCC cho hàng hóa.",
                    "Không thể xóa", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if(JOptionPane.showConfirmDialog(parent, "Bạn có chắc chắn muốn xóa nhà cung cấp: " + ten + " (" + ma + ")?", "Xác nhận xóa", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION){
            if(xoaNhaCungCap(ma)) JOptionPane.showMessageDialog(parent, "Đã xóa nhà cung cấp thành công!");
            else JOptionPane.showMessageDialog(parent, "Xóa thất bại!");
        }
    }

    private static boolean coHangHoaLienQuan(String maNcc) {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM HangHoa WHERE MaNhaCungCap=?")) {
            ps.setString(1, maNcc);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) { return false; }
    }

    public static String taoMaNccMoi() {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaNhaCungCap, 4, 20))), 0) + 1 FROM NhaCungCap WHERE MaNhaCungCap LIKE 'NCC%'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int val = rs.getInt(1);
                if (val < 11) val = 11;
                return String.format("NCC%02d", val);
            }
        } catch (Exception ignored) {}
        return "NCC11";
    }

    public static void suaNhaCungCapGUI(JFrame parent, JTable table){
        int row = table.getSelectedRow();
        if(row == -1){ JOptionPane.showMessageDialog(parent, "Chọn nhà cung cấp cần sửa!"); return; }
        int mr = table.convertRowIndexToModel(row);
        String ma = (String)table.getModel().getValueAt(mr, 0);
        JTextField tenNCC = new JTextField(String.valueOf(table.getModel().getValueAt(mr, 1)));
        JTextField ho = new JTextField(String.valueOf(table.getModel().getValueAt(mr, 2)));
        JTextField email = new JTextField(String.valueOf(table.getModel().getValueAt(mr, 3)));
        JTextField ngaySinh = new JTextField(String.valueOf(table.getModel().getValueAt(mr, 4)));
        JTextField sdt = new JTextField(String.valueOf(table.getModel().getValueAt(mr, 5)));
        JTextField diaChi = new JTextField(String.valueOf(table.getModel().getValueAt(mr, 6)));
        JTextField ghiChu = new JTextField("");
        Object[] obj={
            "Mã NCC:", ma, "Tên NCC *:", tenNCC, "Người đại diện:", ho,
            "Email:", email, "Ngày sinh:", ngaySinh, "SĐT:", sdt,
            "Địa chỉ:", diaChi, "Ghi chú:", ghiChu
        };
        if(JOptionPane.showConfirmDialog(parent, obj, "Sửa Nhà Cung Cấp", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        String err = validateNcc(tenNCC.getText(), sdt.getText(), false, ma);
        if (err != null) { JOptionPane.showMessageDialog(parent, err); return; }
        try {
            NhaCungCap n = new NhaCungCap(ma, tenNCC.getText().trim(), ho.getText().trim(),
                    email.getText().trim(), diaChi.getText().trim(), Date.valueOf(ngaySinh.getText().trim()), sdt.getText().trim());
            if(n.suaNhaCungCap()) {
                luuGhiChuNcc(ma, ghiChu.getText());
                JOptionPane.showMessageDialog(parent, "Sửa thành công!");
            } else JOptionPane.showMessageDialog(parent, "Sửa thất bại!");
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(parent, "Ngày sinh sai định dạng yyyy-MM-dd!");
        }
    }

    public static void themNhaCungCapGUI(JFrame parent){
        JTextField ma = new JTextField(taoMaNccMoi());
        ma.setEditable(false);
        JTextField tenNCC = new JTextField();
        JTextField ho = new JTextField();
        JTextField email = new JTextField();
        JTextField ngaySinh = new JTextField("2000-01-01");
        JTextField sdt = new JTextField();
        JTextField diaChi = new JTextField();
        JTextField ghiChu = new JTextField();
        Object[] obj={
            "Mã NCC:", ma, "Tên NCC *:", tenNCC, "Người đại diện:", ho,
            "Email:", email, "Ngày sinh (yyyy-MM-dd):", ngaySinh,
            "SĐT (10 số):", sdt, "Địa chỉ:", diaChi, "Ghi chú:", ghiChu
        };
        if(JOptionPane.showConfirmDialog(parent, obj, "Thêm Nhà Cung Cấp", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        String err = validateNcc(tenNCC.getText(), sdt.getText(), true, ma.getText());
        if (err != null) { JOptionPane.showMessageDialog(parent, err); return; }
        try {
            NhaCungCap n = new NhaCungCap(ma.getText(), tenNCC.getText().trim(), ho.getText().trim(),
                    email.getText().trim(), diaChi.getText().trim(), Date.valueOf(ngaySinh.getText().trim()), sdt.getText().trim());
            if(n.themNhaCungCap()) {
                luuGhiChuNcc(ma.getText(), ghiChu.getText());
                JOptionPane.showMessageDialog(parent, "Thêm nhà cung cấp thành công!");
            } else JOptionPane.showMessageDialog(parent, "Thêm thất bại!");
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(parent, "Ngày sinh sai định dạng yyyy-MM-dd!");
        }
    }

    private static String validateNcc(String ten, String sdt, boolean them, String ma) {
        if (ten == null || ten.trim().isEmpty()) return "Tên nhà cung cấp không được trống.";
        if (sdt != null && !sdt.trim().isEmpty()) {
            String d = sdt.trim().replaceAll("\\D", "");
            if (d.length() != 10) return "Số điện thoại nên có 10 số.";
        }
        return null;
    }

    private static void luuGhiChuNcc(String ma, String gc) {
        if (gc == null || gc.trim().isEmpty()) return;
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE NhaCungCap SET GhiChu=? WHERE MaNhaCungCap=?")) {
            ps.setString(1, gc.trim());
            ps.setString(2, ma);
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }
}

