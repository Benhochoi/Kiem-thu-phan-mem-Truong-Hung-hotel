package data;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public class HangHoa {
    private String MaHangHoa, TenHangHoa;
    private int SoLuong;
    private Date NgayNhapHang, HanSuDung;
    private double DonGiaNhap;
    private double DonGiaBan;
    private String DonViTinh;
    private String MaNhaCungCap;
    public HangHoa(String ma, String ten, int sl, Date nn, Date hs, double giaNhap, double giaBan, String donVi, String maNCC){
        MaHangHoa = ma;
        TenHangHoa = ten;
        SoLuong = sl;
        NgayNhapHang = nn;
        HanSuDung = hs;
        DonGiaNhap = giaNhap;
        DonGiaBan = giaBan;
        DonViTinh = donVi;
        MaNhaCungCap = maNCC;
    }

// =========================
    // Getter
    // =========================
    public String getMaHangHoa(){ return MaHangHoa; }
    public String getTenHangHoa(){ return TenHangHoa; }
    public int getSoLuong(){ return SoLuong; }
    public Date getNgayNhapHang(){ return NgayNhapHang; }
    public Date getHanSuDung(){ return HanSuDung; }
    public double getDonGiaNhap(){ return DonGiaNhap; }
    public double getDonGiaBan(){ return DonGiaBan; }
    public String getDonViTinh(){ return DonViTinh; }
    public String getMaNhaCungCap(){ return MaNhaCungCap; }




    // =========================
    // Load danh sách từ DB
    // =========================
    public static List<HangHoa> xemDanhSachHangHoa(){
        List<HangHoa> list = new ArrayList<>();
        String sql = "SELECT * FROM HangHoa";
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql)){
            while(rs.next()){
                list.add(new HangHoa(
                        rs.getString("MaHangHoa"),
                        rs.getString("TenHangHoa"),
                        rs.getInt("SoLuong"),
                        rs.getDate("NgayNhapHang"),
                        rs.getDate("HanSuDung"),
                        rs.getDouble("DonGiaNhap"),
                        rs.getDouble("DonGiaBan"),
                        rs.getString("DonViTinh"),
                        rs.getString("MaNhaCungCap")
                ));
            }
        } catch(Exception e){
            e.printStackTrace();
        }
        return list;
    }


    // =========================
    // Reload bảng GUI
    // =========================
    public static void reloadHangHoa(DefaultTableModel model){
        model.setRowCount(0);
        model.setColumnIdentifiers(new String[]{"Mã HH","Tên HH","Số Lượng","Ngày Nhập","Hạn SD","Giá Nhập","Giá Bán","Đơn Vị Tính","Mã NCC"});
        for(HangHoa h : xemDanhSachHangHoa()){
            model.addRow(new Object[]{h.MaHangHoa,h.TenHangHoa,h.SoLuong,h.NgayNhapHang,h.HanSuDung,h.DonGiaNhap,h.DonGiaBan,h.DonViTinh,h.MaNhaCungCap});
        }
    }

    // =========================
    // CRUD Database
    // =========================
    public boolean themHangHoa(){
        String sql = "INSERT INTO HangHoa VALUES(?,?,?,?,?)";
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, MaHangHoa);
            ps.setString(2, TenHangHoa);
            ps.setInt(3, SoLuong);
            ps.setDate(4, NgayNhapHang);
            ps.setDate(5, HanSuDung);
            ps.setDouble(6, DonGiaNhap);
            ps.setDouble(7, DonGiaBan);
            ps.setString(8, DonViTinh);
            ps.setString(9, MaNhaCungCap);
            return ps.executeUpdate() > 0;
        } catch(Exception e){
            e.printStackTrace(); return false;
        }
    }

    public boolean suaHangHoa(){
        String sql = "UPDATE HangHoa SET TenHangHoa=?, SoLuong=?, NgayNhapHang=?, HanSuDung=? WHERE MaHangHoa=?";
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, TenHangHoa);
            ps.setInt(2, SoLuong);
            ps.setDate(3, NgayNhapHang);
            ps.setDate(4, HanSuDung);
            ps.setString(5, MaHangHoa);
            ps.setDouble(6, DonGiaNhap);
            ps.setDouble(7, DonGiaBan);
            ps.setString(8, DonViTinh);
            ps.setString(9, MaNhaCungCap);
            return ps.executeUpdate() > 0;
        } catch(Exception e){
            e.printStackTrace(); return false;
        }
    }


    public static boolean xoaHangHoa(String ma){
        String sql = "DELETE FROM HangHoa WHERE MaHangHoa=?";
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, ma);
            return ps.executeUpdate() > 0;
        } catch(Exception e){
            e.printStackTrace(); return false;
        }
    }

    // =========================
    // GUI Dialog
    // =========================
    public static void themHangHoaGUI(JFrame parent){
        JTextField ma = new JTextField();
        JTextField ten = new JTextField();
        JTextField sl = new JTextField();
        JTextField nn = new JTextField();
        JTextField hs = new JTextField();
        JTextField gn = new JTextField();
        JTextField gb = new JTextField();
        JTextField dv = new JTextField();
        JTextField ncc = new JTextField();
        Object[] obj = {
                "Mã HH:", ma,
                "Tên HH:", ten,
                "Số lượng:", sl,
                "Ngày nhập (yyyy-MM-dd):", nn,
                "Hạn SD (yyyy-MM-dd):", hs,
                "Giá nhập:", gn,
                "Giá bán:", gb,
                "Đơn vị tính:", dv,
                "Mã NCC:", ncc
        };
        if(JOptionPane.showConfirmDialog(parent,obj,"Thêm Hàng Hóa",JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION){
            try{
                HangHoa h = new HangHoa(
                        ma.getText(),
                        ten.getText(),
                        Integer.parseInt(sl.getText()),
                        Date.valueOf(nn.getText()),
                        Date.valueOf(hs.getText()),
                        Double.parseDouble(gn.getText()),
                        Double.parseDouble(gb.getText()),
                        dv.getText(),
                        ncc.getText()
                );
                if(h.themHangHoa()) JOptionPane.showMessageDialog(parent,"Thêm thành công");
            } catch(Exception e){
                JOptionPane.showMessageDialog(parent,"Lỗi nhập liệu: "+e.getMessage());
            }
        }
    }



    public static void suaHangHoaGUI(JFrame parent, JTable table){
        int row = table.getSelectedRow();
        if(row==-1){ JOptionPane.showMessageDialog(parent,"Chọn hàng hóa cần sửa!"); return; }
        String ma = (String)table.getValueAt(row,0);
        JTextField ten = new JTextField((String)table.getValueAt(row,1));
        JTextField sl = new JTextField(table.getValueAt(row,2).toString());
        JTextField nn = new JTextField(table.getValueAt(row,3).toString());
        JTextField hs = new JTextField(table.getValueAt(row,4).toString());
        JTextField gn = new JTextField(table.getValueAt(row,5).toString());
        JTextField gb = new JTextField(table.getValueAt(row,6).toString());
        JTextField dv = new JTextField((String)table.getValueAt(row,7));
        JTextField ncc = new JTextField((String)table.getValueAt(row,8));
        Object[] obj = {
                "Tên HH:", ten,
                "Số lượng:", sl,
                "Ngày nhập (yyyy-MM-dd):", nn,
                "Hạn SD (yyyy-MM-dd):", hs,
                "Giá nhập:", gn,
                "Giá bán:", gb,
                "Đơn vị tính:", dv,
                "Mã NCC:", ncc
        };
        if(JOptionPane.showConfirmDialog(parent,obj,"Sửa Hàng Hóa",JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION){
            try{
                HangHoa h = new HangHoa(
                        ma,
                        ten.getText(),
                        Integer.parseInt(sl.getText()),
                        Date.valueOf(nn.getText()),
                        Date.valueOf(hs.getText())
                        ,Double.parseDouble(gn.getText()),
                        Double.parseDouble(gb.getText()),
                        dv.getText(),
                        ncc.getText()
                );
                if(h.suaHangHoa()) JOptionPane.showMessageDialog(parent,"Sửa thành công");
            } catch(Exception e){
                JOptionPane.showMessageDialog(parent,"Lỗi nhập liệu: "+e.getMessage());
            }
        }
    }

    public static void xoaHangHoaGUI(JFrame parent, JTable table){
        int row = table.getSelectedRow();
        if(row==-1){ JOptionPane.showMessageDialog(parent,"Chọn hàng hóa cần xóa!"); return; }
        String ma = (String)table.getValueAt(row,0);
        if(JOptionPane.showConfirmDialog(parent,"Bạn có chắc chắn muốn xóa HH "+ma+"?","Xác nhận",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
            if(xoaHangHoa(ma)) JOptionPane.showMessageDialog(parent,"Xóa thành công");
        }
    }

    public static String taoMaHangHoaMoi() {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaHangHoa, 3, 20))), 0) + 1 FROM HangHoa WHERE MaHangHoa LIKE 'HH%'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int val = rs.getInt(1);
                if (val < 11) val = 11;
                return String.format("HH%03d", val);
            }
        } catch (Exception ignored) {}
        return "HH011";
    }
}















