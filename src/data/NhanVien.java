package data;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;


public class NhanVien extends Nguoi {
    private String MaNhanVien;
    private double Luong;
    private String ChucVu;

    // Danh sách chức vụ hợp lệ
    public static final String[] DANH_SACH_CHUC_VU = {
        "Quản lý", "Lễ tân", "Nhân viên phục vụ", "Bảo vệ", "Kế toán", "Kỹ thuật viên"
    };

    public NhanVien(String ma, String hoTen, String email, java.sql.Date ns, String sdt, String cccd, double luong) {
        super(hoTen, email, ns, sdt, cccd);
        this.MaNhanVien = ma;
        this.Luong = luong;
        this.ChucVu = "Nhân viên phục vụ";
    }

    public NhanVien(String ma, String hoTen, String email, java.sql.Date ns, String sdt, String cccd, double luong, String chucVu) {
        super(hoTen, email, ns, sdt, cccd);
        this.MaNhanVien = ma;
        this.Luong = luong;
        this.ChucVu = chucVu;
    }

    public String getChucVu() { return ChucVu == null ? "" : ChucVu; }


    public static List<NhanVien> xemDanhSachNhanVien(){
        List<NhanVien> list = new ArrayList<>();
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM NhanVien")){
            while(rs.next()){
                String chucVu = "";
                try { chucVu = rs.getString("ChucVu"); } catch (Exception ignored) {}
                list.add(new NhanVien(
                        rs.getString("MaNhanVien"),
                        rs.getString("HoTen"),
                        rs.getString("Email"),
                        rs.getDate("NgaySinh"),
                        rs.getString("SoDienThoai"),
                        rs.getString("CanCuocCongDan"),
                        rs.getDouble("Luong"),
                        chucVu
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
        return list;
    }


    public static void reloadNhanVien(DefaultTableModel model){
        model.setRowCount(0);
        model.setColumnIdentifiers(new String[]{"Mã NV","Họ Tên","Email","Ngày Sinh","SĐT","CCCD","Lương","Chức Vụ"});
        for(NhanVien n : xemDanhSachNhanVien()){
            model.addRow(new Object[]{n.MaNhanVien,n.hoTen,n.email,n.ngaySinh,n.soDienThoai,n.canCuocCongDan,n.Luong,n.ChucVu});
        }
    }


    public boolean themNhanVien(){
        // Thử INSERT có ChucVu trước, fallback sang không có ChucVu
        String sql = "INSERT INTO NhanVien (MaNhanVien,HoTen,Email,NgaySinh,SoDienThoai,CanCuocCongDan,Luong,ChucVu) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, MaNhanVien);
            ps.setString(2, hoTen);
            ps.setString(3, email);
            ps.setDate(4, ngaySinh);
            ps.setString(5, soDienThoai);
            ps.setString(6, canCuocCongDan);
            ps.setDouble(7, Luong);
            ps.setString(8, ChucVu);
            return ps.executeUpdate()>0;
        } catch(Exception e){
            // Fallback: INSERT không có cột ChucVu (tương thích DB cũ)
            String sql2 = "INSERT INTO NhanVien VALUES (?,?,?,?,?,?,?)";
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql2)) {
                ps.setString(1, MaNhanVien); ps.setString(2, hoTen);
                ps.setString(3, email); ps.setDate(4, ngaySinh);
                ps.setString(5, soDienThoai); ps.setString(6, canCuocCongDan);
                ps.setDouble(7, Luong);
                return ps.executeUpdate()>0;
            } catch(Exception e2){ e2.printStackTrace(); return false; }
        }
    }


    public boolean suaNhanVien(){
        // Thử UPDATE có ChucVu trước, fallback sang không có ChucVu
        String sql = "UPDATE NhanVien SET HoTen=?,Email=?,NgaySinh=?,SoDienThoai=?,CanCuocCongDan=?,Luong=?,ChucVu=? WHERE MaNhanVien=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, hoTen); ps.setString(2, email); ps.setDate(3, ngaySinh);
            ps.setString(4, soDienThoai); ps.setString(5, canCuocCongDan);
            ps.setDouble(6, Luong); ps.setString(7, ChucVu); ps.setString(8, MaNhanVien);
            return ps.executeUpdate()>0;
        } catch(Exception e){
            String sql2 = "UPDATE NhanVien SET HoTen=?,Email=?,NgaySinh=?,SoDienThoai=?,CanCuocCongDan=?,Luong=? WHERE MaNhanVien=?";
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql2)) {
                ps.setString(1, hoTen); ps.setString(2, email); ps.setDate(3, ngaySinh);
                ps.setString(4, soDienThoai); ps.setString(5, canCuocCongDan);
                ps.setDouble(6, Luong); ps.setString(7, MaNhanVien);
                return ps.executeUpdate()>0;
            } catch(Exception e2){ e2.printStackTrace(); return false; }
        }
    }


    public static boolean xoaNhanVien(String ma){
        String sql = "DELETE FROM NhanVien WHERE MaNhanVien=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ma);
            return ps.executeUpdate()>0;
        } catch(Exception e){ e.printStackTrace(); return false; }
    }


    public static String taoMaNhanVienMoi() {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaNhanVien, 3, 20))), 0) + 1 FROM NhanVien WHERE MaNhanVien LIKE 'NV%'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int val = rs.getInt(1);
                if (val < 11) val = 11;
                return String.format("NV%03d", val);
            }
        } catch (Exception ignored) {}
        return "NV011";
    }


    public static void themNhanVienGUI(JFrame parent){
        JTextField ma        = new JTextField(taoMaNhanVienMoi());
        ma.setEditable(false);
        JTextField hoTen     = new JTextField();
        JTextField email     = new JTextField();
        JTextField sdt       = new JTextField();
        JTextField cccd      = new JTextField();
        JTextField ngaySinh  = new JTextField();  // placeholder
        JTextField luong     = new JTextField();
        JTextField chucVu    = new JTextField();


        Object[] obj = {
            "Mã NV:",        ma,
            "Họ Tên:",       hoTen,
            "Email:",        email,
            "SĐT:",          sdt,
            "CCCD:",         cccd,
            "Ngày Sinh (yyyy-MM-dd):", ngaySinh,
            "Lương:",        luong,
            "Chức Vụ:",      chucVu
        };


        if (JOptionPane.showConfirmDialog(parent, obj, "Thêm Nhân Viên",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                // Parse ngày sinh từ chuỗi yyyy-MM-dd
                java.sql.Date ns = null;
                String nsStr = ngaySinh.getText().trim();
                if (!nsStr.isEmpty() && !nsStr.equals("yyyy-MM-dd")) {
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                    sdf.setLenient(false);
                    java.util.Date parsed = sdf.parse(nsStr);
                    ns = new java.sql.Date(parsed.getTime());
                }


                double luongVal = Double.parseDouble(luong.getText().trim());


                NhanVien n = new NhanVien(
                    ma.getText().trim(),
                    hoTen.getText().trim(),
                    email.getText().trim(),
                    ns,
                    sdt.getText().trim(),
                    cccd.getText().trim(),
                    luongVal,
                    chucVu.getText().trim()
                );


                if (n.themNhanVien())
                    JOptionPane.showMessageDialog(parent, "Thêm nhân viên thành công!");
                else
                    JOptionPane.showMessageDialog(parent, "Thêm nhân viên thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);


            } catch (java.text.ParseException e) {
                JOptionPane.showMessageDialog(parent,
                    "Ngày sinh không đúng định dạng! Vui lòng nhập theo dạng yyyy-MM-dd",
                    "Lỗi Định Dạng", JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(parent,
                    "Lương phải là số hợp lệ!",
                    "Lỗi Định Dạng", JOptionPane.ERROR_MESSAGE);
            }
        }
    }


    public static void suaNhanVienGUI(JFrame parent,JTable table){
        int row = table.getSelectedRow();
        if(row==-1){ JOptionPane.showMessageDialog(parent,"Chọn nhân viên cần sửa!"); return; }
        String ma = (String)table.getValueAt(row,0);
        JTextField hoTen = new JTextField((String)table.getValueAt(row,1));
        JTextField email = new JTextField((String)table.getValueAt(row,2));
        JTextField luong = new JTextField(table.getValueAt(row,6).toString());
        String existingChucVu = table.getValueAt(row,7) == null ? "" : table.getValueAt(row,7).toString();
        JTextField chucVu = new JTextField(existingChucVu);
        Object[] obj={"Họ Tên:",hoTen,"Email:",email,"Lương:",luong,"Chức Vụ:",chucVu};
        if(JOptionPane.showConfirmDialog(parent,obj,"Sửa Nhân Viên",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){
            NhanVien n = new NhanVien(ma,hoTen.getText(),email.getText(),null,"","",Double.parseDouble(luong.getText()),chucVu.getText());
            if(n.suaNhanVien()) JOptionPane.showMessageDialog(parent,"Sửa thành công");
        }
    }


    public static void xoaNhanVienGUI(JFrame parent,JTable table){
        int row = table.getSelectedRow();
        if(row==-1){ JOptionPane.showMessageDialog(parent,"Chọn nhân viên cần xóa!"); return; }
        String ma = (String)table.getValueAt(row,0);
        if(JOptionPane.showConfirmDialog(parent,"Bạn có chắc chắn muốn xóa NV "+ma+"?","Xác nhận",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
            if(xoaNhanVien(ma)) JOptionPane.showMessageDialog(parent,"Xóa thành công");
        }
    }
}

