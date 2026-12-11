package data;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * Nghiệp vụ phiếu thuê: một phiếu là phần đầu, danh sách phòng nằm trong
 * ChiTietPhieuThue. Cột PhieuThue.MaPhong vẫn được giữ làm phòng đại diện để
 * tương thích dữ liệu/chức năng cũ.
 */
public class PhieuThue {
    public static final String DA_DAT = "DA_DAT";
    public static final String DANG_THUE = "DANG_THUE";
    public static final String DA_TRA = "DA_TRA";
    public static final String DA_HUY = "DA_HUY";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static void ensureChiTietSchema(Connection con) throws SQLException {
        String create = "IF OBJECT_ID('dbo.ChiTietPhieuThue','U') IS NULL BEGIN "
                + "CREATE TABLE dbo.ChiTietPhieuThue ("
                + "MaPhieuThue VARCHAR(10) NOT NULL, MaPhong VARCHAR(10) NOT NULL, "
                + "DonGiaPhongTaiThoiDiem DECIMAL(18,2) NOT NULL DEFAULT 0, "
                + "CONSTRAINT PK_ChiTietPhieuThue PRIMARY KEY (MaPhieuThue, MaPhong), "
                + "CONSTRAINT FK_CTPT_PhieuThue FOREIGN KEY (MaPhieuThue) REFERENCES dbo.PhieuThue(MaPhieuThue), "
                + "CONSTRAINT FK_CTPT_Phong FOREIGN KEY (MaPhong) REFERENCES dbo.Phong(MaPhong)) END";
        String migrate = "INSERT INTO dbo.ChiTietPhieuThue(MaPhieuThue, MaPhong, DonGiaPhongTaiThoiDiem) "
                + "SELECT pt.MaPhieuThue, pt.MaPhong, ISNULL(p.GiaPhong,0) "
                + "FROM dbo.PhieuThue pt LEFT JOIN dbo.Phong p ON p.MaPhong=pt.MaPhong "
                + "WHERE pt.MaPhong IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietPhieuThue ct WHERE ct.MaPhieuThue=pt.MaPhieuThue AND ct.MaPhong=pt.MaPhong)";
        try (Statement st = con.createStatement()) {
            st.execute(create);
            st.executeUpdate(migrate);
        }
    }

    public static List<String> layDanhSachPhong(Connection con, String maPhieu, String phongLegacy) throws SQLException {
        List<String> list = new ArrayList<>();
        ensureChiTietSchema(con);
        if (maPhieu != null && !maPhieu.trim().isEmpty()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT MaPhong FROM dbo.ChiTietPhieuThue WHERE MaPhieuThue=? ORDER BY MaPhong")) {
                ps.setString(1, maPhieu.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(rs.getString(1));
                }
            }
        }
        if (list.isEmpty() && phongLegacy != null && !phongLegacy.trim().isEmpty()) list.add(phongLegacy.trim());
        return list;
    }

    public static String layDanhSachPhongHienThi(String maPhieu, String phongLegacy) {
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            List<String> rooms = layDanhSachPhong(con, maPhieu, phongLegacy);
            return rooms.isEmpty() ? "—" : String.join(", ", rooms);
        } catch (Exception e) {
            return phongLegacy == null ? "—" : phongLegacy;
        }
    }

    public static double layTongDonGiaPhong(Connection con, String maPhieu, String phongLegacy) throws SQLException {
        ensureChiTietSchema(con);
        if (maPhieu != null && !maPhieu.trim().isEmpty()) {
            String sql = "SELECT ISNULL(SUM(CASE WHEN ct.DonGiaPhongTaiThoiDiem > 0 THEN ct.DonGiaPhongTaiThoiDiem ELSE ISNULL(p.GiaPhong,0) END),0) "
                    + "FROM dbo.ChiTietPhieuThue ct LEFT JOIN dbo.Phong p ON p.MaPhong=ct.MaPhong WHERE ct.MaPhieuThue=?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, maPhieu.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getDouble(1) > 0) return rs.getDouble(1);
                }
            }
        }
        return layGiaPhong(con, phongLegacy);
    }

    public static boolean phongBiTrungLich(Connection con, String maPhong, String maPhieuBoQua, LocalDate ngayNhan, LocalDate ngayTra) throws SQLException {
        ensureChiTietSchema(con);
        String sql = "SELECT COUNT(*) FROM dbo.PhieuThue pt "
                + "JOIN dbo.ChiTietPhieuThue ct ON ct.MaPhieuThue=pt.MaPhieuThue "
                + "WHERE ct.MaPhong=? AND (? IS NULL OR pt.MaPhieuThue<>?) "
                + "AND pt.TrangThai IN (N'DA_DAT',N'DANG_THUE',N'Đã đặt',N'Đang thuê') "
                + "AND ? < ISNULL(pt.NgayTraDuKien, DATEADD(day,1,pt.NgayNhanPhong)) AND ? > pt.NgayNhanPhong";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            ps.setString(2, maPhieuBoQua);
            ps.setString(3, maPhieuBoQua);
            ps.setDate(4, java.sql.Date.valueOf(ngayNhan));
            ps.setDate(5, java.sql.Date.valueOf(ngayTra));
            try (ResultSet rs = ps.executeQuery()) { return rs.next() && rs.getInt(1) > 0; }
        }
    }

    public static void themDanhSachPhong(Connection con, String maPhieu, List<String> rooms) throws SQLException {
        if (rooms == null || rooms.isEmpty()) throw new SQLException("Phiếu thuê phải có ít nhất một phòng.");
        ensureChiTietSchema(con);
        try (PreparedStatement del = con.prepareStatement("DELETE FROM dbo.ChiTietPhieuThue WHERE MaPhieuThue=?")) {
            del.setString(1, maPhieu);
            del.executeUpdate();
        }
        String insert = "INSERT INTO dbo.ChiTietPhieuThue(MaPhieuThue, MaPhong, DonGiaPhongTaiThoiDiem) "
                + "SELECT ?, MaPhong, ISNULL(GiaPhong,0) FROM dbo.Phong WHERE MaPhong=?";
        try (PreparedStatement ps = con.prepareStatement(insert)) {
            for (String room : rooms) {
                ps.setString(1, maPhieu);
                ps.setString(2, room);
                if (ps.executeUpdate() != 1) throw new SQLException("Không tìm thấy phòng: " + room);
            }
        }
    }

    public static void capNhatTinhTrangPhong(Connection con, List<String> rooms, String trangThai) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE dbo.Phong SET TinhTrang=? WHERE MaPhong=?")) {
            for (String room : rooms) {
                ps.setString(1, trangThai);
                ps.setString(2, room);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public static void reloadPhieuThue(DefaultTableModel model) {
        model.setRowCount(0);
        model.setColumnIdentifiers(new String[]{"Mã phiếu", "Khách hàng", "Danh sách phòng", "Số phòng", "Nhân viên", "Ngày nhận", "Ngày trả dự kiến", "Ngày trả thực tế", "Số người", "Tiền cọc", "Trạng thái"});
        boolean coNgayTraThucTe = columnExists("PhieuThue", "NgayTraThucTe");
        String ngayTraSelect = coNgayTraThucTe ? "pt.NgayTraThucTe AS NgayTraThucTe" : "CAST(NULL AS DATE) AS NgayTraThucTe";
        String sql = "SELECT pt.MaPhieuThue,pt.MaKhachHang,ISNULL(NULLIF(kh.HoTen,N''),kh.TenKhachHang) TenKH,pt.MaPhong,pt.MaNhanVien,ISNULL(nv.HoTen,N'') TenNV,pt.NgayNhanPhong,pt.NgayTraDuKien," + ngayTraSelect + ",pt.SoNguoi,pt.TienCoc,pt.TrangThai "
                + "FROM dbo.PhieuThue pt LEFT JOIN dbo.KhachHang kh ON pt.MaKhachHang=kh.MaKhachHang LEFT JOIN dbo.NhanVien nv ON pt.MaNhanVien=nv.MaNhanVien "
                + "ORDER BY CASE pt.TrangThai WHEN N'DANG_THUE' THEN 1 WHEN N'DA_DAT' THEN 2 WHEN N'DA_TRA' THEN 3 ELSE 4 END, pt.NgayNhanPhong DESC";
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            ensureChiTietSchema(con);
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    List<String> rooms = layDanhSachPhong(con, rs.getString("MaPhieuThue"), rs.getString("MaPhong"));
                    model.addRow(new Object[]{rs.getString("MaPhieuThue"), rs.getString("MaKhachHang") + " - " + safe(rs.getString("TenKH")), String.join(", ", rooms), rooms.size(), rs.getString("MaNhanVien") + " - " + safe(rs.getString("TenNV")), rs.getDate("NgayNhanPhong"), rs.getDate("NgayTraDuKien"), rs.getDate("NgayTraThucTe"), rs.getInt("SoNguoi"), rs.getBigDecimal("TienCoc"), hienThiTrangThai(rs.getString("TrangThai"))});
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Không tải được danh sách phiếu thuê.\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void suaPhieuThueGUI(JFrame parent, JTable table) {
        String maPhieu = getSelectedMaPhieu(parent, table);
        if (maPhieu == null) return;
        PTInfo old = timPhieuThue(maPhieu);
        if (old == null) { JOptionPane.showMessageDialog(parent, "Không tìm thấy phiếu thuê: " + maPhieu); return; }
        if (DANG_THUE.equals(old.trangThai) || DA_TRA.equals(old.trangThai)) {
            String tenTrangThai = hienThiTrangThai(old.trangThai);
            JOptionPane.showMessageDialog(parent,
                "Không thể sửa phiếu thuê đang ở trạng thái \"" + tenTrangThai + "\".\n" +
                "Chỉ được sửa phiếu có trạng thái: Đã đặt hoặc Đã hủy.",
                "Không thể sửa", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField txtMaPhieu = new JTextField(old.maPhieuThue); txtMaPhieu.setEditable(false);
        JComboBox<ComboItem> cbKH = new JComboBox<>();
        JComboBox<ComboItem> cbNV = new JComboBox<>();
        loadCombo(cbKH, "SELECT MaKhachHang, ISNULL(NULLIF(HoTen,N''),TenKhachHang) FROM dbo.KhachHang ORDER BY MaKhachHang");
        loadCombo(cbNV, "SELECT MaNhanVien, ISNULL(HoTen,N'') FROM dbo.NhanVien ORDER BY MaNhanVien");
        selectComboByCode(cbKH, old.maKhachHang); selectComboByCode(cbNV, old.maNhanVien);
        DefaultListModel<ComboItem> phongModel = new DefaultListModel<>();
        loadPhongList(phongModel);
        JList<ComboItem> listPhong = new JList<>(phongModel);
        listPhong.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        List<Integer> selected = new ArrayList<>();
        for (int i = 0; i < phongModel.size(); i++) if (old.danhSachPhong.contains(phongModel.get(i).code)) selected.add(i);
        listPhong.setSelectedIndices(selected.stream().mapToInt(Integer::intValue).toArray());
        JScrollPane phongScroll = new JScrollPane(listPhong); phongScroll.setPreferredSize(new Dimension(300, 90));
        JTextField txtNgayNhan = new JTextField(formatDate(old.ngayNhanPhong));
        JTextField txtNgayTra = new JTextField(formatDate(old.ngayTraDuKien));
        JSpinner spSoNguoi = new JSpinner(new SpinnerNumberModel(Math.max(1, old.soNguoi), 1, 100, 1));
        JTextField txtTienCoc = new JTextField(old.tienCoc == null ? "0" : old.tienCoc.stripTrailingZeros().toPlainString());
        JComboBox<ComboItem> cbTrangThai = new JComboBox<>(new ComboItem[]{new ComboItem(DA_DAT,"Đã đặt"), new ComboItem(DANG_THUE,"Nhận phòng / Đang thuê")});
        JPanel panel = new JPanel(new GridLayout(0,2,8,8));
        panel.add(new JLabel("Mã phiếu:")); panel.add(txtMaPhieu); panel.add(new JLabel("Khách hàng:")); panel.add(cbKH);
        panel.add(new JLabel("Phòng (Ctrl/Shift chọn nhiều):")); panel.add(phongScroll); panel.add(new JLabel("Nhân viên:")); panel.add(cbNV);
        panel.add(new JLabel("Ngày nhận (yyyy-MM-dd):")); panel.add(txtNgayNhan); panel.add(new JLabel("Ngày trả dự kiến:")); panel.add(txtNgayTra);
        panel.add(new JLabel("Số người:")); panel.add(spSoNguoi); panel.add(new JLabel("Tiền cọc:")); panel.add(txtTienCoc); panel.add(new JLabel("Trạng thái:")); panel.add(cbTrangThai);
        if (JOptionPane.showConfirmDialog(parent, panel, "Sửa phiếu thuê nhiều phòng / nhận phòng", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            ComboItem kh = (ComboItem) cbKH.getSelectedItem(); ComboItem nv = (ComboItem) cbNV.getSelectedItem(); ComboItem trangThai = (ComboItem) cbTrangThai.getSelectedItem();
            List<String> rooms = new ArrayList<>(); for (ComboItem item : listPhong.getSelectedValuesList()) rooms.add(item.code);
            if (kh == null || nv == null || trangThai == null || rooms.isEmpty()) throw new IllegalArgumentException("Vui lòng chọn khách hàng, nhân viên và ít nhất một phòng.");
            LocalDate ngayNhan = parseDate(txtNgayNhan.getText().trim(), "Ngày nhận"); LocalDate ngayTra = parseDate(txtNgayTra.getText().trim(), "Ngày trả dự kiến");
            if (!ngayTra.isAfter(ngayNhan)) throw new IllegalArgumentException("Ngày trả dự kiến phải lớn hơn ngày nhận.");
            if (DANG_THUE.equals(trangThai.code) && ngayNhan.isAfter(LocalDate.now())) throw new IllegalArgumentException("Chưa đến ngày nhận phòng.");
            for (String room : rooms) {
                if (isPhongBaoTri(room)) throw new IllegalArgumentException("Phòng " + room + " đang bảo trì.");
                if (kiemTraTrungLich(room, maPhieu, ngayNhan, ngayTra)) throw new IllegalArgumentException("Phòng " + room + " đã được đặt/thuê trong khoảng ngày này.");
            }
            boolean ok = capNhatPhieuThue(maPhieu, kh.code, rooms, nv.code, ngayNhan, ngayTra, (Integer)spSoNguoi.getValue(), parseMoney(txtTienCoc.getText().trim(), "Tiền cọc"), trangThai.code);
            JOptionPane.showMessageDialog(parent, ok ? "Cập nhật phiếu thuê nhiều phòng thành công!" : "Không cập nhật được phiếu thuê.");
        } catch (Exception e) { JOptionPane.showMessageDialog(parent, e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    public static void huyPhieuThueGUI(JFrame parent, JTable table) {
        String maPhieu = getSelectedMaPhieu(parent, table); if (maPhieu == null) return;
        PTInfo info = timPhieuThue(maPhieu); if (info == null) return;
        if (!DA_DAT.equals(info.trangThai)) { JOptionPane.showMessageDialog(parent, "Chỉ được hủy phiếu đang ở trạng thái Đã đặt.", "Không thể hủy", JOptionPane.WARNING_MESSAGE); return; }
        if (JOptionPane.showConfirmDialog(parent, "Bạn có chắc muốn hủy phiếu " + maPhieu + "?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try (Connection con = quanlynhanghi_khachsan.getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE dbo.PhieuThue SET TrangThai=N'DA_HUY' WHERE MaPhieuThue=?")) {
            con.setAutoCommit(false); ps.setString(1, maPhieu); int rows = ps.executeUpdate(); HoaDon.huyHoaDonTheoPhieuThue(con, maPhieu); con.commit();
            JOptionPane.showMessageDialog(parent, rows > 0 ? "Đã hủy phiếu đặt phòng." : "Không hủy được phiếu.");
        } catch (Exception e) { JOptionPane.showMessageDialog(parent, "Lỗi hủy phiếu:\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    public static void nhanPhongGUI(JFrame parent, JTable table) {
        String maPhieu = getSelectedMaPhieu(parent, table); if (maPhieu == null) return;
        PTInfo info = timPhieuThue(maPhieu); if (info == null) return;
        if (!DA_DAT.equals(info.trangThai)) { JOptionPane.showMessageDialog(parent, "Chỉ phiếu Đã đặt mới được nhận phòng."); return; }
        if (info.ngayNhanPhong != null && info.ngayNhanPhong.isAfter(LocalDate.now())) { JOptionPane.showMessageDialog(parent, "Chưa đến ngày nhận phòng."); return; }
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            ensureChiTietSchema(con);
            for (String room : info.danhSachPhong) if (phongBiTrungLich(con, room, maPhieu, info.ngayNhanPhong, info.ngayTraDuKien)) { JOptionPane.showMessageDialog(parent, "Phòng " + room + " bị trùng lịch."); return; }
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement("UPDATE dbo.PhieuThue SET TrangThai=N'DANG_THUE' WHERE MaPhieuThue=?")) {
                ps.setString(1, maPhieu); ps.executeUpdate(); capNhatTinhTrangPhong(con, info.danhSachPhong, "Đang thuê");
                taoHoaDonTamNeuChuaCo(con, info); con.commit();
                JOptionPane.showMessageDialog(parent, "Nhận " + info.danhSachPhong.size() + " phòng thành công. Hóa đơn chỉ được tính doanh thu sau khi thanh toán.");
            } catch (Exception e) { con.rollback(); throw e; } finally { con.setAutoCommit(true); }
        } catch (Exception e) { JOptionPane.showMessageDialog(parent, "Lỗi nhận phòng:\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    public static String taoMaPhieuThueMoi() {
        try (Connection con = quanlynhanghi_khachsan.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT ISNULL(MAX(TRY_CONVERT(INT,SUBSTRING(MaPhieuThue,3,20))),0)+1 FROM dbo.PhieuThue WHERE MaPhieuThue LIKE 'PT%'"); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return String.format("PT%03d", rs.getInt(1));
        } catch (Exception ignored) {}
        return "PT001";
    }
    public static String hienThiTrangThai(String t) { String s=chuanHoaTrangThaiCode(t); if (DA_DAT.equals(s)) return "Đã đặt"; if (DANG_THUE.equals(s)) return "Đang thuê"; if (DA_TRA.equals(s)) return "Đã trả"; if (DA_HUY.equals(s)) return "Đã hủy"; return t==null?"":t; }
    public static String chuanHoaTrangThaiCode(String t) { if (t==null) return ""; String s=t.trim(); if(s.equalsIgnoreCase(DA_DAT)||s.equalsIgnoreCase("Đã đặt")||s.equalsIgnoreCase("Da dat")) return DA_DAT; if(s.equalsIgnoreCase(DANG_THUE)||s.equalsIgnoreCase("Đang thuê")||s.equalsIgnoreCase("Dang thue")) return DANG_THUE; if(s.equalsIgnoreCase(DA_TRA)||s.equalsIgnoreCase("Đã trả")||s.equalsIgnoreCase("Da tra")) return DA_TRA; if(s.equalsIgnoreCase(DA_HUY)||s.equalsIgnoreCase("Đã hủy")||s.equalsIgnoreCase("Da huy")) return DA_HUY; return s; }

    private static boolean capNhatPhieuThue(String maPhieu, String maKH, List<String> rooms, String maNV, LocalDate ngayNhan, LocalDate ngayTra, int soNguoi, BigDecimal tienCoc, String trangThaiMoi) throws SQLException {
        String sql="UPDATE dbo.PhieuThue SET MaKhachHang=?,MaPhong=?,MaNhanVien=?,NgayNhanPhong=?,NgayTraDuKien=?,SoNguoi=?,TienCoc=?,TrangThai=? WHERE MaPhieuThue=?";
        try (Connection con=quanlynhanghi_khachsan.getConnection()) { con.setAutoCommit(false); try (PreparedStatement ps=con.prepareStatement(sql)) {
            ps.setString(1,maKH); ps.setString(2,rooms.get(0)); ps.setString(3,maNV); ps.setDate(4,java.sql.Date.valueOf(ngayNhan)); ps.setDate(5,java.sql.Date.valueOf(ngayTra)); ps.setInt(6,soNguoi); ps.setBigDecimal(7,tienCoc); ps.setString(8,trangThaiMoi); ps.setString(9,maPhieu); int rows=ps.executeUpdate();
            themDanhSachPhong(con,maPhieu,rooms);
            if (DANG_THUE.equals(trangThaiMoi)) { capNhatTinhTrangPhong(con,rooms,"Đang thuê"); PTInfo info=new PTInfo(); info.maPhieuThue=maPhieu; info.maKhachHang=maKH; info.maPhong=rooms.get(0); info.maNhanVien=maNV; info.ngayNhanPhong=ngayNhan; info.ngayTraDuKien=ngayTra; info.tienCoc=tienCoc; info.danhSachPhong=rooms; taoHoaDonTamNeuChuaCo(con,info); }
            con.commit(); return rows>0;
        } catch(Exception e){con.rollback(); if(e instanceof SQLException) throw (SQLException)e; throw new SQLException(e);} finally{con.setAutoCommit(true);} }
    }
    private static void taoHoaDonTamNeuChuaCo(Connection con, PTInfo info) throws SQLException {
        if (HoaDon.hoaDonTheoPhieuDaTonTai(con, info.maPhieuThue)) return;
        long soDem = info.ngayNhanPhong != null && info.ngayTraDuKien != null ? Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(info.ngayNhanPhong, info.ngayTraDuKien)) : 1;
        double tienPhong = layTongDonGiaPhong(con, info.maPhieuThue, info.maPhong) * soDem;
        boolean ok = HoaDon.taoHoaDonTamChoPhieuThue(con,HoaDon.taoMaHoaDonMoi(con),info.maPhieuThue,info.maKhachHang,info.maPhong,info.maNhanVien,java.sql.Date.valueOf(info.ngayNhanPhong),java.sql.Date.valueOf(info.ngayTraDuKien),tienPhong,0,info.tienCoc==null?0:info.tienCoc.doubleValue());
        if(!ok) throw new SQLException("Không tạo được hóa đơn tạm cho phiếu " + info.maPhieuThue);
    }
    private static boolean kiemTraTrungLich(String room,String boQua,LocalDate den,LocalDate di){ try(Connection con=quanlynhanghi_khachsan.getConnection()){return phongBiTrungLich(con,room,boQua,den,di);}catch(Exception e){return true;} }
    private static double layGiaPhong(Connection con,String room) throws SQLException { if(room==null) return 0; try(PreparedStatement ps=con.prepareStatement("SELECT ISNULL(GiaPhong,0) FROM dbo.Phong WHERE MaPhong=?")){ps.setString(1,room);try(ResultSet rs=ps.executeQuery()){return rs.next()?rs.getDouble(1):0;}} }
    private static boolean isPhongBaoTri(String room){ try(Connection con=quanlynhanghi_khachsan.getConnection();PreparedStatement ps=con.prepareStatement("SELECT TinhTrang FROM dbo.Phong WHERE MaPhong=?")){ps.setString(1,room);try(ResultSet rs=ps.executeQuery()){return rs.next() && Phong.isBaoTri(rs.getString(1));}}catch(Exception e){return true;} }
    private static PTInfo timPhieuThue(String ma){ String sql="SELECT * FROM dbo.PhieuThue WHERE MaPhieuThue=?"; try(Connection con=quanlynhanghi_khachsan.getConnection();PreparedStatement ps=con.prepareStatement(sql)){ps.setString(1,ma);try(ResultSet rs=ps.executeQuery()){if(rs.next()){PTInfo i=new PTInfo(); i.maPhieuThue=rs.getString("MaPhieuThue"); i.maKhachHang=rs.getString("MaKhachHang"); i.maPhong=rs.getString("MaPhong"); i.maNhanVien=rs.getString("MaNhanVien"); i.ngayNhanPhong=toLocalDate(rs.getDate("NgayNhanPhong")); i.ngayTraDuKien=toLocalDate(rs.getDate("NgayTraDuKien")); i.soNguoi=rs.getInt("SoNguoi"); i.tienCoc=rs.getBigDecimal("TienCoc"); i.trangThai=chuanHoaTrangThaiCode(rs.getString("TrangThai")); i.danhSachPhong=layDanhSachPhong(con,i.maPhieuThue,i.maPhong); return i;}}}catch(Exception e){e.printStackTrace();} return null; }
    private static String getSelectedMaPhieu(JFrame p,JTable t){int r=t.getSelectedRow();if(r<0){JOptionPane.showMessageDialog(p,"Vui lòng chọn một phiếu thuê!");return null;}return String.valueOf(t.getModel().getValueAt(t.convertRowIndexToModel(r),0)).trim();}
    private static boolean columnExists(String tb,String col){try(Connection con=quanlynhanghi_khachsan.getConnection();PreparedStatement ps=con.prepareStatement("SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA='dbo' AND TABLE_NAME=? AND COLUMN_NAME=?")){ps.setString(1,tb);ps.setString(2,col);try(ResultSet rs=ps.executeQuery()){return rs.next();}}catch(Exception e){return false;}}
    private static void loadCombo(JComboBox<ComboItem> c,String sql){try(Connection con=quanlynhanghi_khachsan.getConnection();PreparedStatement ps=con.prepareStatement(sql);ResultSet rs=ps.executeQuery()){while(rs.next())c.addItem(new ComboItem(rs.getString(1),safe(rs.getString(2))));}catch(Exception e){e.printStackTrace();}}
    private static void loadPhongList(DefaultListModel<ComboItem> m){try(Connection con=quanlynhanghi_khachsan.getConnection();PreparedStatement ps=con.prepareStatement("SELECT MaPhong, MaPhong + N' - ' + ISNULL(LoaiPhong,N'') FROM dbo.Phong ORDER BY MaPhong");ResultSet rs=ps.executeQuery()){while(rs.next())m.addElement(new ComboItem(rs.getString(1),rs.getString(2)));}catch(Exception e){e.printStackTrace();}}
    private static void selectComboByCode(JComboBox<ComboItem> c,String code){for(int x=0;x<c.getItemCount();x++) if(code!=null&&code.equalsIgnoreCase(c.getItemAt(x).code)){c.setSelectedIndex(x);return;}}
    private static LocalDate parseDate(String v,String f){try{return LocalDate.parse(v,DATE_FMT);}catch(DateTimeParseException e){throw new IllegalArgumentException(f+" không hợp lệ. Định dạng đúng: yyyy-MM-dd.");}}
    private static BigDecimal parseMoney(String v,String f){try{BigDecimal x=(v==null||v.trim().isEmpty())?BigDecimal.ZERO:new BigDecimal(v.trim().replace(",",""));if(x.signum()<0)throw new IllegalArgumentException(f+" không được âm.");return x;}catch(NumberFormatException e){throw new IllegalArgumentException(f+" phải là số hợp lệ.");}}
    private static LocalDate toLocalDate(java.sql.Date d){return d==null?null:d.toLocalDate();} private static String formatDate(LocalDate d){return d==null?"":d.format(DATE_FMT);} private static String safe(String s){return s==null?"":s;}
    private static class PTInfo { String maPhieuThue,maKhachHang,maPhong,maNhanVien,trangThai; LocalDate ngayNhanPhong,ngayTraDuKien; int soNguoi; BigDecimal tienCoc; List<String> danhSachPhong=new ArrayList<>(); }
    private static class ComboItem { final String code,label; ComboItem(String c,String l){code=c;label=(l==null||l.trim().isEmpty())?c:l;} public String toString(){return label;} }
}
