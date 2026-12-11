package data;




import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;




public class KhachHang extends Nguoi {




    private String MaKhachHang;




public KhachHang(String ma, String hoTen, String email, java.sql.Date ngaySinh, String soDienThoai, String canCuocCongDan) {
        // super phải là dòng đầu tiên trong Constructor để nạp dữ liệu cho lớp cha Nguoi
        super(hoTen, email, ngaySinh, soDienThoai, canCuocCongDan);
        this.MaKhachHang = ma; // Giữ lại thuộc tính riêng của lớp con
    }




    public String getMaKhachHang() {
        return MaKhachHang;
    }


    // Load lại dữ liệu lên JTable
    public static void reloadKhachHang(DefaultTableModel model) {
        model.setRowCount(0);




        model.setColumnIdentifiers(new String[]{
                "Mã KH",
                "Họ tên",
                "Email",
                "Ngày sinh",
                "Số điện thoại",
                "CCCD"
        });




        for (KhachHang k : xemDanhSachKhachHang()) {
            model.addRow(new Object[]{
                    k.getMaKhachHang(),
                    k.getHoTen(),
                    k.getEmail(),
                    k.getNgaySinh(),
                    k.getSoDienThoai(),
                    k.getCanCuocCongDan()
            });
        }
    }




    // Lấy danh sách khách hàng từ database
    public static List<KhachHang> xemDanhSachKhachHang() {
        List<KhachHang> list = new ArrayList<>();




        String sql = "SELECT MaKhachHang, HoTen, Email, NgaySinh, SoDienThoai, CanCuocCongDan FROM KhachHang";




        try (
                Connection con = quanlynhanghi_khachsan.getConnection();
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery(sql)
        ) {
            while (rs.next()) {
                KhachHang kh = new KhachHang(
                        rs.getString("MaKhachHang"),
                        rs.getString("HoTen"),
                        rs.getString("Email"),
                        rs.getDate("NgaySinh"),
                        rs.getString("SoDienThoai"),
                        rs.getString("CanCuocCongDan")
                );




                list.add(kh);
            }




        } catch (Exception e) {
            e.printStackTrace();
        }




        return list;
    }




    private static String validateKhach(String ma, String hoTen, String sdt, String cccd, boolean them) {
        if (hoTen == null || hoTen.trim().isEmpty()) return "Họ tên không được để trống.";
        if (sdt != null && !sdt.trim().isEmpty()) {
            String d = sdt.trim().replaceAll("\\D", "");
            if (d.length() != 10) return "Số điện thoại nên có 10 số.";
        }
        if (cccd != null && !cccd.trim().isEmpty()) {
            String d = cccd.trim().replaceAll("\\D", "");
            if (d.length() != 12) return "CCCD nên có 12 số.";
            if (them && trungCccd(d)) return "CCCD đã tồn tại trong hệ thống.";
            if (!them && trungCccdKhac(ma, d)) return "CCCD trùng với khách hàng khác.";
        }
        if (them && tonTaiMa(ma)) return "Mã khách hàng đã tồn tại.";
        return null;
    }

    private static boolean tonTaiMa(String ma) {
        return timTheoMa(ma) != null;
    }

    private static boolean trungCccd(String cccd) {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM KhachHang WHERE REPLACE(CanCuocCongDan,' ','')=?")) {
            ps.setString(1, cccd);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) { return false; }
    }

    private static boolean trungCccdKhac(String ma, String cccd) {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM KhachHang WHERE REPLACE(CanCuocCongDan,' ','')=? AND MaKhachHang<>?")) {
            ps.setString(1, cccd);
            ps.setString(2, ma);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) { return false; }
    }

    public static String taoMaKhachMoi() {
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaKhachHang, 3, 20))), 0) + 1 FROM KhachHang WHERE MaKhachHang LIKE 'KH%'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int val = rs.getInt(1);
                if (val < 11) val = 11;
                return String.format("KH%03d", val);
            }
        } catch (Exception ignored) {}
        return "KH011";
    }

    // Thêm khách hàng vào database
    public boolean themKhachHang() {
        String sql = "INSERT INTO KhachHang " +
                "(MaKhachHang, HoTen, Email, NgaySinh, SoDienThoai, CanCuocCongDan) " +
                "VALUES (?, ?, ?, ?, ?, ?)";




        try (
                Connection con = quanlynhanghi_khachsan.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
        ) {
            ps.setString(1, MaKhachHang);
            ps.setString(2, hoTen);
            ps.setString(3, email);
            ps.setDate(4, ngaySinh);
            ps.setString(5, soDienThoai);
            ps.setString(6, canCuocCongDan);




            return ps.executeUpdate() > 0;




        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }




    // Sửa thông tin khách hàng
    public boolean suaKhachHang() {
        String sql = "UPDATE KhachHang SET " +
                "HoTen = ?, " +
                "Email = ?, " +
                "NgaySinh = ?, " +
                "SoDienThoai = ?, " +
                "CanCuocCongDan = ? " +
                "WHERE MaKhachHang = ?";




        try (
                Connection con = quanlynhanghi_khachsan.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
        ) {
            ps.setString(1, hoTen);
            ps.setString(2, email);
            ps.setDate(3, ngaySinh);
            ps.setString(4, soDienThoai);
            ps.setString(5, canCuocCongDan);
            ps.setString(6, MaKhachHang);




            return ps.executeUpdate() > 0;




        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }




    // Xóa khách hàng theo mã
    public static boolean xoaKhachHang(String maKhachHang) {
        String sql = "DELETE FROM KhachHang WHERE MaKhachHang = ?";




        try (
                Connection con = quanlynhanghi_khachsan.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
        ) {
            ps.setString(1, maKhachHang);




            return ps.executeUpdate() > 0;




        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }




    // GUI thêm khách hàng
    public static void themKhachHangGUI(JFrame parent, JTable table) {
        JTextField txtMa = new JTextField(taoMaKhachMoi());
        txtMa.setEditable(false);
        JTextField txtHoTen = new JTextField();
        JTextField txtEmail = new JTextField();
        JTextField txtNgaySinh = new JTextField();
        JTextField txtSoDienThoai = new JTextField();
        JTextField txtCCCD = new JTextField();




        Object[] obj = {
                "Mã khách hàng:", txtMa,
                "Họ tên:", txtHoTen,
                "Email:", txtEmail,
                "Ngày sinh (yyyy-MM-dd):", txtNgaySinh,
                "Số điện thoại:", txtSoDienThoai,
                "CCCD:", txtCCCD
        };




        int result = JOptionPane.showConfirmDialog(
                parent,
                obj,
                "Thêm khách hàng",
                JOptionPane.OK_CANCEL_OPTION
        );




        if (result == JOptionPane.OK_OPTION) {
            try {
                String ma = txtMa.getText().trim();
                if (ma.isEmpty()) ma = taoMaKhachMoi();
                String hoTen = txtHoTen.getText().trim();
                String email = txtEmail.getText().trim();
                String nsText = txtNgaySinh.getText().trim();
                java.sql.Date ngaySinh = nsText.isEmpty() ? null : java.sql.Date.valueOf(nsText);
                String soDienThoai = txtSoDienThoai.getText().trim();
                String cccd = txtCCCD.getText().trim();
                String err = validateKhach(ma, hoTen, soDienThoai, cccd, true);
                if (err != null) {
                    JOptionPane.showMessageDialog(parent, err);
                    return;
                }
                KhachHang kh = new KhachHang(ma, hoTen, email, ngaySinh, soDienThoai, cccd);




                if (kh.themKhachHang()) {
                    JOptionPane.showMessageDialog(parent, "Thêm khách hàng thành công!");




                    if (table != null) {
                        DefaultTableModel model = (DefaultTableModel) table.getModel();
                        reloadKhachHang(model);
                    }
                } else {
                    JOptionPane.showMessageDialog(parent, "Thêm khách hàng thất bại!");
                }




            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(parent, "Ngày sinh phải nhập đúng dạng yyyy-MM-dd!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(parent, "Lỗi: " + e.getMessage());
            }
        }
    }




    // Hàm thêm cũ, để tránh lỗi nếu chỗ khác đang gọi themKhachHangGUI(parent)
    public static void themKhachHangGUI(JFrame parent) {
        themKhachHangGUI(parent, null);
    }




    // GUI sửa khách hàng
    public static void suaKhachHangGUI(JFrame parent, JTable table) {
        int row = table.getSelectedRow();




        if (row == -1) {
            JOptionPane.showMessageDialog(parent, "Vui lòng chọn khách hàng cần sửa!");
            return;
        }




        String ma = String.valueOf(table.getValueAt(row, 0));




        JTextField txtHoTen = new JTextField(String.valueOf(table.getValueAt(row, 1)));
        JTextField txtEmail = new JTextField(String.valueOf(table.getValueAt(row, 2)));
        JTextField txtNgaySinh = new JTextField(String.valueOf(table.getValueAt(row, 3)));
        JTextField txtSoDienThoai = new JTextField(String.valueOf(table.getValueAt(row, 4)));
        JTextField txtCCCD = new JTextField(String.valueOf(table.getValueAt(row, 5)));




        Object[] obj = {
                "Mã khách hàng:", ma,
                "Họ tên:", txtHoTen,
                "Email:", txtEmail,
                "Ngày sinh (yyyy-MM-dd):", txtNgaySinh,
                "Số điện thoại:", txtSoDienThoai,
                "CCCD:", txtCCCD
        };




        int result = JOptionPane.showConfirmDialog(
                parent,
                obj,
                "Sửa khách hàng",
                JOptionPane.OK_CANCEL_OPTION
        );




        if (result == JOptionPane.OK_OPTION) {
            try {
                String hoTen = txtHoTen.getText().trim();
                String email = txtEmail.getText().trim();
                String nsText = txtNgaySinh.getText().trim();
                java.sql.Date ngaySinh = nsText.isEmpty() ? null : java.sql.Date.valueOf(nsText);
                String soDienThoai = txtSoDienThoai.getText().trim();
                String cccd = txtCCCD.getText().trim();
                String err = validateKhach(ma, hoTen, soDienThoai, cccd, false);
                if (err != null) {
                    JOptionPane.showMessageDialog(parent, err);
                    return;
                }
                KhachHang kh = new KhachHang(ma, hoTen, email, ngaySinh, soDienThoai, cccd);
                if (kh.suaKhachHang()) {
                    JOptionPane.showMessageDialog(parent, "Sửa khách hàng thành công!");




                    DefaultTableModel model = (DefaultTableModel) table.getModel();
                    reloadKhachHang(model);
                } else {
                    JOptionPane.showMessageDialog(parent, "Sửa khách hàng thất bại!");
                }




            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(parent, "Ngày sinh phải nhập đúng dạng yyyy-MM-dd!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(parent, "Lỗi: " + e.getMessage());
            }
        }
    }




    // GUI xóa khách hàng
    public static void xoaKhachHangGUI(JFrame parent, JTable table) {
        int row = table.getSelectedRow();




        if (row == -1) {
            JOptionPane.showMessageDialog(parent, "Vui lòng chọn khách hàng cần xóa!");
            return;
        }




        String ma = String.valueOf(table.getValueAt(row, 0));




        int confirm = JOptionPane.showConfirmDialog(
                parent,
                "Bạn có chắc chắn muốn xóa khách hàng có mã " + ma + " không?",
                "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION
        );




        if (confirm == JOptionPane.YES_OPTION) {
            if (dangCoPhieuThue(ma)) {
                JOptionPane.showMessageDialog(parent, "Khách đang có phiếu thuê/hóa đơn — không xóa!");
                return;
            }
            if (xoaKhachHang(ma)) {
                JOptionPane.showMessageDialog(parent, "Xóa khách hàng thành công!");
                DefaultTableModel model = (DefaultTableModel) table.getModel();
                reloadKhachHang(model);
            } else {
                JOptionPane.showMessageDialog(parent, "Xóa khách hàng thất bại!");
            }
        }
    }

    private static boolean dangCoPhieuThue(String maKH) {
        String[] sqls = {
            "SELECT 1 FROM PhieuThue WHERE MaKhachHang=? AND TrangThai=N'DANG_THUE'",
            "SELECT 1 FROM HoaDon WHERE MaKhachHang=? AND NgayTraPhong IS NULL"
        };
        for (String sql : sqls) {
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, maKH);
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return true; }
            } catch (SQLException ignored) {}
        }
        return false;
    }




    // Tìm khách hàng theo mã
    public static KhachHang timTheoMa(String maKhachHang) {
        String sql = "SELECT MaKhachHang, HoTen, Email, NgaySinh, SoDienThoai, CanCuocCongDan " +
                "FROM KhachHang WHERE MaKhachHang = ?";




        try (
                Connection con = quanlynhanghi_khachsan.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
        ) {
            ps.setString(1, maKhachHang);




            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new KhachHang(
                            rs.getString("MaKhachHang"),
                            rs.getString("HoTen"),
                            rs.getString("Email"),
                            rs.getDate("NgaySinh"),
                            rs.getString("SoDienThoai"),
                            rs.getString("CanCuocCongDan")
                    );
                }
            }




        } catch (Exception e) {
            e.printStackTrace();
        }




        return null;
    }
}









