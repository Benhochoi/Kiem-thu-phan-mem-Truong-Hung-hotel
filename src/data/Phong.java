    package data;

    import java.sql.*;
    import java.util.ArrayList;
    import java.util.List;
    import javax.swing.*;
    import javax.swing.table.DefaultTableModel;

    public class Phong {
        public static final String TRONG = "TRONG";
        public static final String DANG_THUE = "DANG_THUE";
        public static final String DA_DAT = "DA_DAT";
        public static final String DANG_DON = "DANG_DON";
        public static final String BAO_TRI = "BAO_TRI";

        private String MaPhong, LoaiPhong, TinhTrang, TenPhong, GhiChu;
        private double GiaPhong;
        private int SoNguoiToiDa = 2;

        public Phong(String ma, String loai, String tinhTrang, double gia){
            this.MaPhong=ma; this.LoaiPhong=loai; this.TinhTrang=tinhTrang; this.GiaPhong=gia;
            this.TenPhong = ma;
        }

        public Phong(String ma, String ten, String loai, String tinhTrang, double gia, int soNguoiToiDa){
            this(ma, loai, tinhTrang, gia);
            this.TenPhong = ten;
            this.SoNguoiToiDa = soNguoiToiDa > 0 ? soNguoiToiDa : 2;
        }

        public String getMaPhong(){ return MaPhong; }
        public String getTenPhong(){ return TenPhong == null ? MaPhong : TenPhong; }
        public String getLoaiPhong(){ return LoaiPhong; }
        public String getTinhTrang(){ return TinhTrang; }
        public double getGiaPhong(){ return GiaPhong; }
        public int getSoNguoiToiDa(){ return SoNguoiToiDa; }
        public String getGhiChu(){ return GhiChu; }
        public static boolean isTrong(String tt) {
            if (tt == null) return false;
            String n = chuanHoaTrangThai(tt);
            return "trong".equals(n)
                    || "phong_trong".equals(n)
                    || "available".equals(n);
        }

        public static boolean isDangThue(String tt) {
            if (tt == null) return false;
            String n = chuanHoaTrangThai(tt);
            return "dang_thue".equals(n)
                    || "co_khach".equals(n)
                    || "da_thue".equals(n)
                    || "occupied".equals(n);
        }

        public static boolean isDaDat(String tt) {
            if (tt == null) return false;
            String n = chuanHoaTrangThai(tt);
            return "da_dat".equals(n)
                    || "dat_truoc".equals(n)
                    || "reserved".equals(n);
        }

        public static boolean isDangDon(String tt) {
            if (tt == null) return false;
            String n = chuanHoaTrangThai(tt);
            return "dang_don".equals(n)
                    || "don_phong".equals(n)
                    || "cleaning".equals(n);
        }

        public static boolean isBaoTri(String tt) {
            if (tt == null) return false;
            String n = chuanHoaTrangThai(tt);
            return "bao_tri".equals(n)
                    || "sua_chua".equals(n)
                    || "maintenance".equals(n);
        }

        private static String chuanHoaTrangThai(String tt) {
            return java.text.Normalizer.normalize(tt.trim(), java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "")
                    .toLowerCase(java.util.Locale.ROOT)
                    .replace("đ", "d")
                    .replace(" ", "_")
                    .replace("-", "_");
        }

        // CRUD DATABASE
        public boolean themPhong(){
            try {
                String sql = "INSERT INTO Phong (MaPhong, LoaiPhong, TinhTrang, GiaPhong, TenPhong, SoNguoiToiDa) VALUES (?,?,?,?,?,?)";
                try (Connection con = quanlynhanghi_khachsan.getConnection();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, MaPhong);
                    ps.setString(2, LoaiPhong);
                    ps.setString(3, TinhTrang);
                    ps.setDouble(4, GiaPhong);
                    ps.setString(5, getTenPhong());
                    ps.setInt(6, SoNguoiToiDa);
                    return ps.executeUpdate() > 0;
                }
            } catch (Exception ex) {
                String sql = "INSERT INTO Phong VALUES (?,?,?,?)";
                try(Connection con = quanlynhanghi_khachsan.getConnection();
                    PreparedStatement ps = con.prepareStatement(sql)){
                    ps.setString(1, MaPhong);
                    ps.setString(2, LoaiPhong);
                    ps.setString(3, TinhTrang);
                    ps.setDouble(4, GiaPhong);
                    return ps.executeUpdate()>0;
                } catch(Exception e){ e.printStackTrace(); return false; }
            }
        }

        public boolean suaPhong(){
            return suaPhong(this.MaPhong);
        }

        public boolean suaPhong(String maPhongCu){
            try {
                String sql = "UPDATE Phong SET MaPhong=?, TenPhong=?, LoaiPhong=?, TinhTrang=?, GiaPhong=?, SoNguoiToiDa=?, GhiChu=? WHERE MaPhong=?";
                try (Connection con = quanlynhanghi_khachsan.getConnection();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, MaPhong);
                    ps.setString(2, getTenPhong());
                    ps.setString(3, LoaiPhong);
                    ps.setString(4, TinhTrang);
                    ps.setDouble(5, GiaPhong);
                    ps.setInt(6, SoNguoiToiDa);
                    ps.setString(7, GhiChu);
                    ps.setString(8, maPhongCu);
                    return ps.executeUpdate() > 0;
                }
            } catch (Exception ex) {
                String sql = "UPDATE Phong SET MaPhong=?, LoaiPhong=?, TinhTrang=?, GiaPhong=? WHERE MaPhong=?";
                try (Connection con = quanlynhanghi_khachsan.getConnection();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, MaPhong);
                    ps.setString(2, LoaiPhong);
                    ps.setString(3, TinhTrang);
                    ps.setDouble(4, GiaPhong);
                    ps.setString(5, maPhongCu);
                    return ps.executeUpdate() > 0;
                } catch (Exception e) {
                    e.printStackTrace();
                    return false;
                }
            }
        }

        public static boolean xoaPhong(String ma){
            if (dangSuDung(ma)) return false;
            String sql = "DELETE FROM Phong WHERE MaPhong=?";
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, ma);
                return ps.executeUpdate()>0;
            } catch(Exception e){ e.printStackTrace(); return false; }
        }

        private static boolean dangSuDung(String maPhong) {
            try (Connection con = quanlynhanghi_khachsan.getConnection()) {
                try { PhieuThue.ensureChiTietSchema(con); } catch (SQLException ignored) {}
                String sqlPhieu = "SELECT 1 FROM PhieuThue pt LEFT JOIN ChiTietPhieuThue ct ON ct.MaPhieuThue=pt.MaPhieuThue "
                        + "WHERE (pt.MaPhong=? OR ct.MaPhong=?) AND pt.TrangThai IN (N'DA_DAT', N'DANG_THUE')";
                try (PreparedStatement ps = con.prepareStatement(sqlPhieu)) {
                    ps.setString(1, maPhong); ps.setString(2, maPhong);
                    try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return true; }
                }
                try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM HoaDon WHERE MaPhong=? AND NgayTraPhong IS NULL")) {
                    ps.setString(1, maPhong);
                    try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
                }
            } catch (SQLException ignored) {}
            return false;
        }

        public static String taoMaPhongMoi() {
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaPhong, 2, 20))), 100) + 1 FROM Phong WHERE MaPhong LIKE 'P%'");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return "P" + rs.getInt(1);
            } catch (Exception ignored) {}
            return "P601";
        }

        private static String[] layDanhSachLoaiPhong() {
            List<String> ds = new ArrayList<>();
            String sql = "SELECT LoaiPhong "
                    + "FROM Phong "
                    + "WHERE LoaiPhong IS NOT NULL AND LTRIM(RTRIM(LoaiPhong)) <> N'' "
                    + "GROUP BY LoaiPhong "
                    + "ORDER BY MIN(MaPhong)";

            try (Connection con = quanlynhanghi_khachsan.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    String loai = rs.getString(1);
                    if (loai != null && !loai.trim().isEmpty()) {
                        ds.add(loai.trim());
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            return ds.toArray(new String[0]);
        }

        public static List<Phong> xemDanhSachPhong(){
            List<Phong> list = new ArrayList<>();
            String sql = "SELECT * FROM Phong";
            try (Connection con = quanlynhanghi_khachsan.getConnection();
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
                while(rs.next()){
                    Phong p = new Phong(
                            rs.getString("MaPhong"),
                            rs.getString("LoaiPhong"),
                            rs.getString("TinhTrang"),
                            rs.getDouble("GiaPhong")
                    );
                    try {
                        p.TenPhong = rs.getString("TenPhong");
                        if (p.TenPhong == null) p.TenPhong = p.MaPhong;
                        p.SoNguoiToiDa = rs.getInt("SoNguoiToiDa");
                        if (p.SoNguoiToiDa <= 0) p.SoNguoiToiDa = 2;
                        p.GhiChu = rs.getString("GhiChu");
                    } catch (SQLException ignored) {}
                    list.add(p);
                }
            } catch(Exception e){ e.printStackTrace(); }
            return list;
        }

        public static void reloadPhong(DefaultTableModel model){
            model.setRowCount(0);
            model.setColumnIdentifiers(new String[]{"Mã Phòng","Tên/Số phòng","Loại Phòng","Sức chứa","Tình Trạng","Giá","Ghi chú"});
            for(Phong p : xemDanhSachPhong()){
                model.addRow(new Object[]{p.getMaPhong(), p.getTenPhong(), p.getLoaiPhong(),
                        p.getSoNguoiToiDa(), p.getTinhTrang(), p.getGiaPhong(), p.getGhiChu()});
            }
        }

        // GUI Dialog
        public static void themPhongGUI(JFrame parent){
            JTextField ma = new JTextField();
            ma.setEditable(true);
            JTextField ten = new JTextField();
            JComboBox<String> loai = new JComboBox<>(layDanhSachLoaiPhong());
            loai.setEditable(false);
            JTextField sucChua = new JTextField("2");
            JTextField gia = new JTextField();
            JTextField gc = new JTextField();
            // Không chọn DA_DAT ở bảng Phong. Đặt trước được lưu theo ngày trong PhieuThue.
            JComboBox<String> tt = new JComboBox<>(new String[]{TRONG, DANG_DON, BAO_TRI});
            tt.setSelectedItem(TRONG);
            Object[] obj = {"Mã Phòng:", ma,"Tên/Số phòng:", ten,"Loại Phòng:",loai,
                    "Sức chứa:",sucChua,"Giá/đêm:",gia,"Trạng thái:",tt,"Ghi chú:",gc};
            if(JOptionPane.showConfirmDialog(parent,obj,"Thêm phòng",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)
                return;
            try {
                String maPhong = ma.getText().trim();
                if (maPhong.isEmpty()) {
                    JOptionPane.showMessageDialog(parent,"Mã phòng không được để trống!");
                    return;
                }
                Phong p = new Phong(maPhong, ten.getText().trim(), String.valueOf(loai.getSelectedItem()),
                        String.valueOf(tt.getSelectedItem()), Double.parseDouble(gia.getText().trim()),
                        Integer.parseInt(sucChua.getText().trim()));
                p.GhiChu = gc.getText().trim();
                if(p.themPhong()) JOptionPane.showMessageDialog(parent,"Thêm thành công");
                else JOptionPane.showMessageDialog(parent,"Thêm thất bại!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(parent,"Lỗi: "+e.getMessage());
            }
        }

        public static void suaPhongGUI(JFrame parent, JTable table){
            int row = table.getSelectedRow();
            if(row==-1){ JOptionPane.showMessageDialog(parent,"Chọn phòng cần sửa!"); return; }
            int mr = table.convertRowIndexToModel(row);
            String maCu = String.valueOf(table.getModel().getValueAt(mr, 0));
            Phong old = timPhong(maCu);
            if (old == null) { JOptionPane.showMessageDialog(parent,"Không tìm thấy phòng!"); return; }
            JTextField ma = new JTextField(maCu);
            ma.setEditable(true);
            JTextField ten = new JTextField(old.getTenPhong());
            JComboBox<String> loai = new JComboBox<>(layDanhSachLoaiPhong());
            loai.setEditable(false);
            loai.setSelectedItem(old.getLoaiPhong());
            JTextField sucChua = new JTextField(String.valueOf(old.getSoNguoiToiDa()));
            // Không sửa phòng thành DA_DAT cố định, vì đặt trước là lịch theo ngày trong PhieuThue.
            JComboBox<String> tt = new JComboBox<>(new String[]{TRONG, DANG_THUE, DANG_DON, BAO_TRI});
            tt.setSelectedItem(old.getTinhTrang());
            JTextField gia = new JTextField(String.valueOf((long)old.getGiaPhong()));
            JTextField gc = new JTextField(old.getGhiChu() != null ? old.getGhiChu() : "");
            Object[] obj={"Mã:",ma,"Tên/Số:",ten,"Loại:",loai,"Sức chứa:",sucChua,
                    "Trạng thái:",tt,"Giá:",gia,"Ghi chú:",gc};
            if(JOptionPane.showConfirmDialog(parent,obj,"Sửa phòng",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)
                return;
            try {
                String maMoi = ma.getText().trim();
                if (maMoi.isEmpty()) {
                    JOptionPane.showMessageDialog(parent,"Mã phòng không được để trống!");
                    return;
                }
                Phong p = new Phong(maMoi, ten.getText().trim(), String.valueOf(loai.getSelectedItem()),
                        String.valueOf(tt.getSelectedItem()), Double.parseDouble(gia.getText().trim()),
                        Integer.parseInt(sucChua.getText().trim()));
                p.GhiChu = gc.getText().trim();
                if(p.suaPhong(maCu)) JOptionPane.showMessageDialog(parent,"Sửa thành công");
                else JOptionPane.showMessageDialog(parent,"Sửa thất bại!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(parent,"Lỗi: "+e.getMessage());
            }
        }

        public static void xoaPhongGUI(JFrame parent, JTable table){
            int row = table.getSelectedRow();
            if(row==-1){ JOptionPane.showMessageDialog(parent,"Chọn phòng cần xóa!"); return; }
            int mr = table.convertRowIndexToModel(row);
            String ma = String.valueOf(table.getModel().getValueAt(mr, 0));
            if (dangSuDung(ma)) {
                JOptionPane.showMessageDialog(parent,"Phòng đang thuê hoặc có hóa đơn chưa trả — không xóa!");
                return;
            }
            if(JOptionPane.showConfirmDialog(parent,"Xóa phòng "+ma+"?","Xác nhận",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
                if(xoaPhong(ma)) JOptionPane.showMessageDialog(parent,"Xóa thành công");
                else JOptionPane.showMessageDialog(parent,"Xóa thất bại!");
            }
        }
        public static Phong timPhong(String ma){
        String sql = "SELECT * FROM Phong WHERE MaPhong=?";
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, ma);
            try(ResultSet rs = ps.executeQuery()){
                if(rs.next()){
                    Phong p = new Phong(
                            rs.getString("MaPhong"),
                            rs.getString("LoaiPhong"),
                            rs.getString("TinhTrang"),
                            rs.getDouble("GiaPhong")
                    );
                    try {
                        p.TenPhong = rs.getString("TenPhong");
                        if (p.TenPhong == null) p.TenPhong = p.MaPhong;
                        p.SoNguoiToiDa = rs.getInt("SoNguoiToiDa");
                        if (p.SoNguoiToiDa <= 0) p.SoNguoiToiDa = 2;
                        p.GhiChu = rs.getString("GhiChu");
                    } catch (SQLException ignored) {}
                    return p;
                }
            }
        } catch(Exception e){ e.printStackTrace(); }
        return null;
        }
        // Hàm này chỉ dùng khi khách nhận/thuê phòng thực tế.
    // Đặt trước trong tương lai không được gọi hàm này, chỉ lưu PhieuThue.TrangThai = DA_DAT.
    public boolean datPhong(){
        this.TinhTrang = "Đang thuê";
        String sql = "UPDATE Phong SET TinhTrang=? WHERE MaPhong=?";
        try(Connection con = quanlynhanghi_khachsan.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, "Đang thuê");
            ps.setString(2, this.MaPhong);
            return ps.executeUpdate()>0;
        } catch(Exception e){ e.printStackTrace(); return false; }
        }

        public boolean traPhong(){
            return traPhong(DANG_DON);
        }

        public boolean traPhong(String trangThaiMoi){
            this.TinhTrang = trangThaiMoi == null ? TRONG : trangThaiMoi;
            String sql = "UPDATE Phong SET TinhTrang=? WHERE MaPhong=?";
            try(Connection con = quanlynhanghi_khachsan.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)){
                ps.setString(1, this.TinhTrang);
                ps.setString(2, this.MaPhong);
                return ps.executeUpdate()>0;
            } catch(Exception e){ e.printStackTrace(); return false; }
        }
    }

