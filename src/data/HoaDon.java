package data;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class HoaDon {
    public static final String CHUA_THANH_TOAN = "CHUA_THANH_TOAN";
    public static final String DA_THANH_TOAN = "DA_THANH_TOAN";
    public static final String DA_HUY = "DA_HUY";

    private String MaHoaDon;
    private String MaPhieuThue;
    private String MaKhachHang;
    private String MaPhong;
    private String MaNhanVien;
    private Date NgayNhanPhong;
    private Date NgayTraPhong;
    private double TienPhong;
    private double TienDichVu;
    private double TienHangHoa;
    private double PhuThu;
    private double GiamGia;
    private double TienCoc;
    private double TongTien;
    private String PhuongThucThanhToan;
    private String TrangThaiThanhToan = CHUA_THANH_TOAN;

    private static String lastErrorMessage = "";

    public HoaDon(String maHD, String maKH, String maP, String maNV,
                  Date nn, Date nt, double tdv, double tt) {
        this(maHD, null, maKH, maP, maNV, nn, nt, Math.max(0, tt - tdv), tdv, 0, 0, 0, 0, tt, null, CHUA_THANH_TOAN);
    }

    public HoaDon(String maHD, String maKH, String maP, Date nn, Date nt, double tdv, double tt) {
        this(maHD, maKH, maP, layMaNhanVienMacDinh(), nn, nt, tdv, tt);
    }

    public HoaDon(String maHD, java.util.Date ngayLap, Phong p, KhachHang k) {
        this(
                maHD,
                k == null ? null : k.getMaKhachHang(),
                p == null ? null : p.getMaPhong(),
                layMaNhanVienMacDinh(),
                ngayLap == null ? null : new Date(ngayLap.getTime()),
                null,
                0,
                0
        );
    }

    public HoaDon(String maHD, String maPhieuThue, String maKH, String maP, String maNV,
                  Date nn, Date nt, double tienPhong, double tienDichVu, double tienHangHoa,
                  double phuThu, double giamGia, double tienCoc, double tongTien,
                  String phuongThucThanhToan, String trangThaiThanhToan) {
        this.MaHoaDon = maHD;
        this.MaPhieuThue = maPhieuThue;
        this.MaKhachHang = maKH;
        this.MaPhong = maP;
        this.MaNhanVien = maNV;
        this.NgayNhanPhong = nn;
        this.NgayTraPhong = nt;
        this.TienPhong = tienPhong;
        this.TienDichVu = tienDichVu;
        this.TienHangHoa = tienHangHoa;
        this.PhuThu = phuThu;
        this.GiamGia = giamGia;
        this.TienCoc = tienCoc;
        this.TongTien = tongTien;
        this.PhuongThucThanhToan = phuongThucThanhToan;
        this.TrangThaiThanhToan = isBlank(trangThaiThanhToan) ? CHUA_THANH_TOAN : chuanHoaTrangThaiThanhToan(trangThaiThanhToan);
    }

    public String getMaHoaDon() { return MaHoaDon; }
    public String getMaPhieuThue() { return MaPhieuThue; }
    public String getMaKhachHang() { return MaKhachHang; }
    public String getMaPhong() { return MaPhong; }
    public String getMaNhanVien() { return MaNhanVien; }
    public Date getNgayNhanPhong() { return NgayNhanPhong; }
    public Date getNgayTraPhong() { return NgayTraPhong; }
    public double getTienPhong() { return TienPhong; }
    public double getTienDichVu() { return TienDichVu; }
    public double getTienHangHoa() { return TienHangHoa; }
    public double getPhuThu() { return PhuThu; }
    public double getGiamGia() { return GiamGia; }
    public double getTienCoc() { return TienCoc; }
    public double getTongTien() { return TongTien; }
    public String getPhuongThucThanhToan() { return PhuongThucThanhToan; }
    public String getTrangThaiThanhToan() { return TrangThaiThanhToan; }

    public void setMaPhieuThue(String maPhieuThue) { this.MaPhieuThue = maPhieuThue; }
    public void setMaNhanVien(String maNV) { this.MaNhanVien = maNV; }
    public void setTienPhong(double tienPhong) { this.TienPhong = tienPhong; }
    public void setTienDichVu(double tienDV) { this.TienDichVu = tienDV; }
    public void setTienHangHoa(double tienHangHoa) { this.TienHangHoa = tienHangHoa; }
    public void setPhuThu(double phuThu) { this.PhuThu = phuThu; }
    public void setGiamGia(double giamGia) { this.GiamGia = giamGia; }
    public void setTienCoc(double tienCoc) { this.TienCoc = tienCoc; }
    public void setTongTien(double tongTien) { this.TongTien = tongTien; }
    public void setNgayTraPhong(Date ngayTra) { this.NgayTraPhong = ngayTra; }
    public void setPhuongThucThanhToan(String pttt) { this.PhuongThucThanhToan = pttt; }
    public void setTrangThaiThanhToan(String trangThai) { this.TrangThaiThanhToan = chuanHoaTrangThaiThanhToan(trangThai); }

    public KhachHang getKhachHang() { return KhachHang.timTheoMa(MaKhachHang); }
    public Phong getPhong() { return Phong.timPhong(MaPhong); }

    public static String getLastErrorMessage() { return lastErrorMessage == null ? "" : lastErrorMessage; }
    private static void setLastErrorMessage(String msg) {
        lastErrorMessage = msg == null ? "" : msg;
        if (!lastErrorMessage.isEmpty()) System.err.println(lastErrorMessage);
    }

    public static void ensureHoaDonSchema() {
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            ensureHoaDonSchema(con);
        } catch (Exception e) {
            setLastErrorMessage("Lỗi nâng cấp bảng HoaDon: " + e.getMessage());
        }
    }

    public static void ensureHoaDonSchema(Connection con) throws SQLException {
        String[] sqls = {
                "IF COL_LENGTH('dbo.HoaDon','MaPhieuThue') IS NULL ALTER TABLE dbo.HoaDon ADD MaPhieuThue VARCHAR(20) NULL",
                "IF COL_LENGTH('dbo.HoaDon','TienPhong') IS NULL ALTER TABLE dbo.HoaDon ADD TienPhong DECIMAL(18,2) NOT NULL DEFAULT 0",
                "IF COL_LENGTH('dbo.HoaDon','TienHangHoa') IS NULL ALTER TABLE dbo.HoaDon ADD TienHangHoa DECIMAL(18,2) NOT NULL DEFAULT 0",
                "IF COL_LENGTH('dbo.HoaDon','PhuThu') IS NULL ALTER TABLE dbo.HoaDon ADD PhuThu DECIMAL(18,2) NOT NULL DEFAULT 0",
                "IF COL_LENGTH('dbo.HoaDon','GiamGia') IS NULL ALTER TABLE dbo.HoaDon ADD GiamGia DECIMAL(18,2) NOT NULL DEFAULT 0",
                "IF COL_LENGTH('dbo.HoaDon','TienCoc') IS NULL ALTER TABLE dbo.HoaDon ADD TienCoc DECIMAL(18,2) NOT NULL DEFAULT 0",
                "IF COL_LENGTH('dbo.HoaDon','PhuongThucThanhToan') IS NULL ALTER TABLE dbo.HoaDon ADD PhuongThucThanhToan NVARCHAR(50) NULL",
                "IF COL_LENGTH('dbo.HoaDon','TrangThaiThanhToan') IS NULL ALTER TABLE dbo.HoaDon ADD TrangThaiThanhToan NVARCHAR(50) NOT NULL DEFAULT N'CHUA_THANH_TOAN'"
        };
        try (Statement st = con.createStatement()) {
            for (String sql : sqls) st.execute(sql);
        }
        try (Statement st = con.createStatement()) {
            st.execute("UPDATE dbo.HoaDon SET TrangThaiThanhToan=CASE WHEN MaPhieuThue IS NULL AND NgayTraPhong IS NOT NULL THEN 'DA_THANH_TOAN' ELSE 'CHUA_THANH_TOAN' END WHERE TrangThaiThanhToan IS NULL OR LTRIM(RTRIM(TrangThaiThanhToan))='' " );
        } catch (SQLException ignored) {}
    }

    public static List<HoaDon> xemDanhSachHoaDon() {
        List<HoaDon> list = new ArrayList<>();
        ensureHoaDonSchema();
        String sql = "SELECT MaHoaDon, MaPhieuThue, MaKhachHang, MaPhong, MaNhanVien, "
                + "NgayNhanPhong, NgayTraPhong, TienPhong, TienDichVu, TienHangHoa, "
                + "PhuThu, GiamGia, TienCoc, TongTien, PhuongThucThanhToan, TrangThaiThanhToan "
                + "FROM dbo.HoaDon "
                + "ORDER BY CASE TrangThaiThanhToan WHEN 'CHUA_THANH_TOAN' THEN 1 WHEN 'DA_THANH_TOAN' THEN 2 ELSE 3 END, MaHoaDon DESC";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(fromResultSet(rs));
        } catch (Exception e) {
            setLastErrorMessage("Lỗi tải danh sách hóa đơn: " + e.getMessage());
            e.printStackTrace();
        }
        return list;
    }

    public static void reloadHoaDon(DefaultTableModel model) {
        model.setRowCount(0);
        model.setColumnIdentifiers(new String[]{
                "Mã HD", "Mã Phiếu", "Mã KH", "Mã Phòng", "Mã NV",
                "Ngày Nhận", "Ngày Trả", "Tiền Phòng", "Tiền DV", "Tiền HH", "Tổng Tiền", "Trạng Thái"
        });
        for (HoaDon hd : xemDanhSachHoaDon()) {
            model.addRow(new Object[]{
                    hd.MaHoaDon, hd.MaPhieuThue, hd.MaKhachHang, PhieuThue.layDanhSachPhongHienThi(hd.MaPhieuThue, hd.MaPhong), hd.MaNhanVien,
                    hd.NgayNhanPhong, hd.NgayTraPhong, hd.TienPhong, hd.TienDichVu,
                    hd.TienHangHoa, hd.TongTien, hienThiTrangThaiThanhToan(hd.TrangThaiThanhToan)
            });
        }
    }

    public boolean luuHoaDon() {
        setLastErrorMessage("");
        if (isBlank(MaHoaDon)) MaHoaDon = taoMaHoaDonMoi();
        if (isBlank(MaKhachHang)) { setLastErrorMessage("Mã khách hàng đang rỗng."); return false; }
        if (isBlank(MaPhong)) { setLastErrorMessage("Mã phòng đang rỗng."); return false; }
        if (isBlank(MaNhanVien)) { setLastErrorMessage("Mã nhân viên đang rỗng."); return false; }
        if (NgayNhanPhong == null) { setLastErrorMessage("Ngày nhận phòng đang rỗng."); return false; }
        if (!tonTaiMaKhachHang(MaKhachHang)) { setLastErrorMessage("Không tồn tại Mã khách hàng: " + MaKhachHang); return false; }
        if (!tonTaiMaPhong(MaPhong)) { setLastErrorMessage("Không tồn tại Mã phòng: " + MaPhong); return false; }
        if (!tonTaiMaNhanVien(MaNhanVien)) { setLastErrorMessage("Không tồn tại Mã nhân viên: " + MaNhanVien); return false; }
        if (tonTaiMaHoaDon(MaHoaDon)) MaHoaDon = taoMaHoaDonMoi();

        String sql = "INSERT INTO dbo.HoaDon "
                + "(MaHoaDon, MaPhieuThue, MaKhachHang, MaPhong, MaNhanVien, NgayNhanPhong, NgayTraPhong, "
                + "TienPhong, TienDichVu, TienHangHoa, PhuThu, GiamGia, TienCoc, TongTien, PhuongThucThanhToan, TrangThaiThanhToan) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            ensureHoaDonSchema(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                fillInsertStatement(ps);
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            setLastErrorMessage("Lỗi khi lưu hóa đơn: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public boolean themHoaDon() { return luuHoaDon(); }

    public boolean suaHoaDon() {
        setLastErrorMessage("");
        String sql = "UPDATE dbo.HoaDon SET MaPhieuThue=?, MaKhachHang=?, MaPhong=?, MaNhanVien=?, "
                + "NgayNhanPhong=?, NgayTraPhong=?, TienPhong=?, TienDichVu=?, TienHangHoa=?, "
                + "PhuThu=?, GiamGia=?, TienCoc=?, TongTien=?, PhuongThucThanhToan=?, TrangThaiThanhToan=? "
                + "WHERE MaHoaDon=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            ensureHoaDonSchema(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, MaPhieuThue);
                ps.setString(2, MaKhachHang);
                ps.setString(3, MaPhong);
                ps.setString(4, MaNhanVien);
                ps.setDate(5, NgayNhanPhong);
                if (NgayTraPhong == null) ps.setNull(6, Types.DATE); else ps.setDate(6, NgayTraPhong);
                ps.setDouble(7, TienPhong);
                ps.setDouble(8, TienDichVu);
                ps.setDouble(9, TienHangHoa);
                ps.setDouble(10, PhuThu);
                ps.setDouble(11, GiamGia);
                ps.setDouble(12, TienCoc);
                ps.setDouble(13, TongTien);
                ps.setString(14, PhuongThucThanhToan);
                ps.setString(15, chuanHoaTrangThaiThanhToan(TrangThaiThanhToan));
                ps.setString(16, MaHoaDon);
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            setLastErrorMessage("Lỗi khi sửa hóa đơn: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public boolean capNhatNgayTra(java.util.Date ngayTra) {
        this.NgayTraPhong = ngayTra == null ? null : new Date(ngayTra.getTime());
        return suaHoaDon();
    }

    public static HoaDon timHoaDon(String maHoaDon) {
        ensureHoaDonSchema();
        String sql = "SELECT MaHoaDon, MaPhieuThue, MaKhachHang, MaPhong, MaNhanVien, "
                + "NgayNhanPhong, NgayTraPhong, TienPhong, TienDichVu, TienHangHoa, "
                + "PhuThu, GiamGia, TienCoc, TongTien, PhuongThucThanhToan, TrangThaiThanhToan "
                + "FROM dbo.HoaDon WHERE MaHoaDon=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return fromResultSet(rs);
            }
        } catch (Exception e) {
            setLastErrorMessage("Lỗi tìm hóa đơn: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    public static HoaDon timHoaDonTheoPhieuThue(String maPhieuThue) {
        ensureHoaDonSchema();
        String sql = "SELECT MaHoaDon FROM dbo.HoaDon WHERE MaPhieuThue=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maPhieuThue);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return timHoaDon(rs.getString(1));
            }
        } catch (Exception e) {
            setLastErrorMessage("Lỗi tìm hóa đơn theo phiếu thuê: " + e.getMessage());
        }
        return null;
    }

    public static boolean xoaHoaDon(String ma) {
        String sql = "DELETE FROM dbo.HoaDon WHERE MaHoaDon=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ma);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            setLastErrorMessage("Lỗi xóa hóa đơn: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static boolean taoHoaDonTamChoPhieuThue(Connection con, String maHoaDon, String maPhieuThue,
                                                  String maKH, String maPhong, String maNV,
                                                  Date ngayNhan, Date ngayTraDuKien,
                                                  double tienPhong, double tienDichVu, double tienCoc) throws SQLException {
        ensureHoaDonSchema(con);
        if (hoaDonTheoPhieuDaTonTai(con, maPhieuThue)) return true;
        double tongTien = Math.max(0, tienPhong + tienDichVu - tienCoc);
        String sql = "INSERT INTO dbo.HoaDon "
                + "(MaHoaDon, MaPhieuThue, MaKhachHang, MaPhong, MaNhanVien, NgayNhanPhong, NgayTraPhong, "
                + "TienPhong, TienDichVu, TienHangHoa, PhuThu, GiamGia, TienCoc, TongTien, PhuongThucThanhToan, TrangThaiThanhToan) "
                + "VALUES (?, ?, ?, ?, ?, ?, NULL, ?, ?, 0, 0, 0, ?, ?, NULL, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            ps.setString(2, maPhieuThue);
            ps.setString(3, maKH);
            ps.setString(4, maPhong);
            ps.setString(5, maNV);
            ps.setDate(6, ngayNhan);
            ps.setDouble(7, tienPhong);
            ps.setDouble(8, tienDichVu);
            ps.setDouble(9, tienCoc);
            ps.setDouble(10, tongTien);
            ps.setString(11, CHUA_THANH_TOAN);
            return ps.executeUpdate() > 0;
        }
    }

    public static boolean capNhatHoaDonThanhToan(Connection con, String maHoaDon, String maNV,
                                                  Date ngayTra, double tienPhong, double tienDichVu,
                                                  double tienHangHoa, double phuThu, double giamGia,
                                                  double tienCoc, double tongTien, String phuongThuc) throws SQLException {
        ensureHoaDonSchema(con);
        String sql = "UPDATE dbo.HoaDon SET MaNhanVien=?, NgayTraPhong=?, TienPhong=?, TienDichVu=?, "
                + "TienHangHoa=?, PhuThu=?, GiamGia=?, TienCoc=?, TongTien=?, PhuongThucThanhToan=?, TrangThaiThanhToan=? "
                + "WHERE MaHoaDon=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maNV);
            ps.setDate(2, ngayTra);
            ps.setDouble(3, tienPhong);
            ps.setDouble(4, tienDichVu);
            ps.setDouble(5, tienHangHoa);
            ps.setDouble(6, phuThu);
            ps.setDouble(7, giamGia);
            ps.setDouble(8, tienCoc);
            ps.setDouble(9, Math.max(0, tongTien));
            ps.setString(10, phuongThuc);
            ps.setString(11, DA_THANH_TOAN);
            ps.setString(12, maHoaDon);
            return ps.executeUpdate() > 0;
        }
    }

    public static boolean huyHoaDonTheoPhieuThue(Connection con, String maPhieuThue) throws SQLException {
        ensureHoaDonSchema(con);
        String sql = "UPDATE dbo.HoaDon SET TrangThaiThanhToan=? WHERE MaPhieuThue=? AND TrangThaiThanhToan<>?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, DA_HUY);
            ps.setString(2, maPhieuThue);
            ps.setString(3, DA_THANH_TOAN);
            return ps.executeUpdate() >= 0;
        }
    }

    public static boolean hoaDonTheoPhieuDaTonTai(Connection con, String maPhieuThue) throws SQLException {
        if (isBlank(maPhieuThue)) return false;
        ensureHoaDonSchema(con);
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM dbo.HoaDon WHERE MaPhieuThue=?")) {
            ps.setString(1, maPhieuThue);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public static boolean phieuThueDangThue(String maPhieuThue) {
        if (isBlank(maPhieuThue)) return true; // hóa đơn cũ không có phiếu thuê vẫn cho xử lý theo mã hóa đơn
        String sql = "SELECT TrangThai FROM dbo.PhieuThue WHERE MaPhieuThue=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maPhieuThue);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String tt = rs.getString(1);
                    return "DANG_THUE".equalsIgnoreCase(tt) || "Đang thuê".equalsIgnoreCase(tt);
                }
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    public static String layMaNhanVienMacDinh() {
        String sql = "SELECT TOP 1 MaNhanVien FROM dbo.NhanVien ORDER BY MaNhanVien";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getString("MaNhanVien");
        } catch (Exception e) {
            setLastErrorMessage("Lỗi lấy mã nhân viên mặc định: " + e.getMessage());
        }
        return null;
    }

    public static List<String> layDanhSachMaNhanVien() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT MaNhanVien FROM dbo.NhanVien ORDER BY MaNhanVien";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(rs.getString("MaNhanVien"));
        } catch (Exception e) {
            setLastErrorMessage("Lỗi tải mã nhân viên: " + e.getMessage());
        }
        return list;
    }

    public static String taoMaHoaDonMoi() {
        try (Connection con = quanlynhanghi_khachsan.getConnection()) {
            return taoMaHoaDonMoi(con);
        } catch (Exception e) {
            setLastErrorMessage("Lỗi tạo mã hóa đơn mới: " + e.getMessage());
            return "HD001";
        }
    }

    public static String taoMaHoaDonMoi(Connection con) throws SQLException {
        String sql = "SELECT ISNULL(MAX(TRY_CONVERT(INT, SUBSTRING(MaHoaDon, 3, 20))), 0) + 1 AS NextId "
                + "FROM dbo.HoaDon WHERE MaHoaDon LIKE 'HD%'";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return String.format("HD%03d", rs.getInt("NextId"));
        }
        return "HD001";
    }

    public static boolean tonTaiMaHoaDon(String maHD) { return existsById("HoaDon", "MaHoaDon", maHD); }
    public static boolean tonTaiMaKhachHang(String maKH) { return existsById("KhachHang", "MaKhachHang", maKH); }
    public static boolean tonTaiMaPhong(String maPhong) { return existsById("Phong", "MaPhong", maPhong); }
    public static boolean tonTaiMaNhanVien(String maNV) { return existsById("NhanVien", "MaNhanVien", maNV); }

    private static boolean existsById(String table, String column, String value) {
        if (isBlank(value)) return false;
        String sql = "SELECT 1 FROM dbo." + table + " WHERE " + column + "=?";
        try (Connection con = quanlynhanghi_khachsan.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value.trim());
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) {
            setLastErrorMessage("Lỗi kiểm tra " + table + "." + column + ": " + e.getMessage());
            return false;
        }
    }

    private static HoaDon fromResultSet(ResultSet rs) throws SQLException {
        return new HoaDon(
                rs.getString("MaHoaDon"),
                rs.getString("MaPhieuThue"),
                rs.getString("MaKhachHang"),
                rs.getString("MaPhong"),
                rs.getString("MaNhanVien"),
                rs.getDate("NgayNhanPhong"),
                rs.getDate("NgayTraPhong"),
                rs.getDouble("TienPhong"),
                rs.getDouble("TienDichVu"),
                rs.getDouble("TienHangHoa"),
                rs.getDouble("PhuThu"),
                rs.getDouble("GiamGia"),
                rs.getDouble("TienCoc"),
                rs.getDouble("TongTien"),
                rs.getString("PhuongThucThanhToan"),
                rs.getString("TrangThaiThanhToan")
        );
    }

    private void fillInsertStatement(PreparedStatement ps) throws SQLException {
        ps.setString(1, MaHoaDon);
        ps.setString(2, MaPhieuThue);
        ps.setString(3, MaKhachHang);
        ps.setString(4, MaPhong);
        ps.setString(5, MaNhanVien);
        ps.setDate(6, NgayNhanPhong);
        if (NgayTraPhong == null) ps.setNull(7, Types.DATE); else ps.setDate(7, NgayTraPhong);
        ps.setDouble(8, TienPhong);
        ps.setDouble(9, TienDichVu);
        ps.setDouble(10, TienHangHoa);
        ps.setDouble(11, PhuThu);
        ps.setDouble(12, GiamGia);
        ps.setDouble(13, TienCoc);
        ps.setDouble(14, TongTien);
        ps.setString(15, PhuongThucThanhToan);
        ps.setString(16, chuanHoaTrangThaiThanhToan(TrangThaiThanhToan));
    }

    public static String chuanHoaTrangThaiThanhToan(String trangThai) {
        if (trangThai == null) return CHUA_THANH_TOAN;
        String s = trangThai.trim();
        if (s.equalsIgnoreCase(CHUA_THANH_TOAN) || s.equalsIgnoreCase("Chưa thanh toán")) return CHUA_THANH_TOAN;
        if (s.equalsIgnoreCase(DA_THANH_TOAN) || s.equalsIgnoreCase("Đã thanh toán")) return DA_THANH_TOAN;
        if (s.equalsIgnoreCase(DA_HUY) || s.equalsIgnoreCase("Đã hủy")) return DA_HUY;
        return s;
    }

    public static String hienThiTrangThaiThanhToan(String trangThai) {
        String s = chuanHoaTrangThaiThanhToan(trangThai);
        if (CHUA_THANH_TOAN.equals(s)) return "Chưa thanh toán";
        if (DA_THANH_TOAN.equals(s)) return "Đã thanh toán";
        if (DA_HUY.equals(s)) return "Đã hủy";
        return trangThai == null ? "" : trangThai;
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    public static void themThongKeGUI(JFrame parent) {
        JTextField maHD = new JTextField(taoMaHoaDonMoi());
        JTextField maPhieu = new JTextField();
        JTextField maKH = new JTextField();
        JTextField maP = new JTextField();
        JTextField maNV = new JTextField(layMaNhanVienMacDinh() == null ? "" : layMaNhanVienMacDinh());
        JTextField nn = new JTextField();
        JTextField nt = new JTextField();
        JTextField tienPhong = new JTextField("0");
        JCheckBox chkSanBay = new JCheckBox("Đưa đón sân bay 200k");
        JCheckBox chkAnTrua = new JCheckBox("Ăn trưa 150k");
        JCheckBox chkDoAnUong = new JCheckBox("Đồ ăn/nước 100k");
        Object[] obj = {"Mã HD:", maHD, "Mã Phiếu thuê:", maPhieu, "Mã KH:", maKH, "Mã Phòng:", maP, "Mã NV:", maNV,
                "Ngày nhận (yyyy-MM-dd):", nn, "Ngày trả (yyyy-MM-dd, có thể bỏ trống):", nt,
                "Dịch vụ:", chkSanBay, chkAnTrua, chkDoAnUong, "Tiền phòng:", tienPhong};
        if (JOptionPane.showConfirmDialog(parent, obj, "Thêm Hóa Đơn", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                double dv = (chkSanBay.isSelected() ? 200000 : 0) + (chkAnTrua.isSelected() ? 150000 : 0) + (chkDoAnUong.isSelected() ? 100000 : 0);
                double tp = Double.parseDouble(tienPhong.getText().trim());
                Date ngayTra = isBlank(nt.getText()) ? null : Date.valueOf(nt.getText().trim());
                HoaDon hd = new HoaDon(maHD.getText().trim(), emptyToNull(maPhieu.getText()), maKH.getText().trim(), maP.getText().trim(), maNV.getText().trim(),
                        Date.valueOf(nn.getText().trim()), ngayTra, tp, dv, 0, 0, 0, 0, tp + dv, null, CHUA_THANH_TOAN);
                if (hd.themHoaDon()) JOptionPane.showMessageDialog(parent, "Thêm thành công");
                else JOptionPane.showMessageDialog(parent, "Không thêm được hóa đơn.\n" + getLastErrorMessage());
            } catch (Exception e) {
                JOptionPane.showMessageDialog(parent, "Lỗi nhập liệu: " + e.getMessage());
            }
        }
    }

    public static void suaThongKeGUI(JFrame parent, JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(parent, "Chọn hóa đơn cần sửa!"); return; }
        int modelRow = table.convertRowIndexToModel(row);
        String maHD = String.valueOf(table.getModel().getValueAt(modelRow, 0));
        HoaDon old = timHoaDon(maHD);
        if (old == null) { JOptionPane.showMessageDialog(parent, "Không tìm thấy hóa đơn!"); return; }
        JTextField maPhieu = new JTextField(old.getMaPhieuThue() == null ? "" : old.getMaPhieuThue());
        JTextField maKH = new JTextField(old.getMaKhachHang());
        JTextField maP = new JTextField(old.getMaPhong());
        JTextField maNV = new JTextField(old.getMaNhanVien());
        JTextField nn = new JTextField(String.valueOf(old.getNgayNhanPhong()));
        JTextField nt = new JTextField(old.getNgayTraPhong() == null ? "" : String.valueOf(old.getNgayTraPhong()));
        JTextField tienPhong = new JTextField(String.valueOf(old.getTienPhong()));
        JTextField tienDV = new JTextField(String.valueOf(old.getTienDichVu()));
        JTextField tienHH = new JTextField(String.valueOf(old.getTienHangHoa()));
        JTextField tongTien = new JTextField(String.valueOf(old.getTongTien()));
        JComboBox<String> trangThai = new JComboBox<>(new String[]{CHUA_THANH_TOAN, DA_THANH_TOAN, DA_HUY});
        trangThai.setSelectedItem(chuanHoaTrangThaiThanhToan(old.getTrangThaiThanhToan()));
        Object[] obj = {"Mã Phiếu:", maPhieu, "Mã KH:", maKH, "Mã Phòng:", maP, "Mã NV:", maNV, "Ngày nhận:", nn, "Ngày trả:", nt,
                "Tiền phòng:", tienPhong, "Tiền DV:", tienDV, "Tiền hàng hóa:", tienHH, "Tổng tiền:", tongTien, "Trạng thái:", trangThai};
        if (JOptionPane.showConfirmDialog(parent, obj, "Sửa Hóa Đơn", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Date ngayTra = isBlank(nt.getText()) ? null : Date.valueOf(nt.getText().trim());
                HoaDon hd = new HoaDon(maHD, emptyToNull(maPhieu.getText()), maKH.getText().trim(), maP.getText().trim(), maNV.getText().trim(),
                        Date.valueOf(nn.getText().trim()), ngayTra, Double.parseDouble(tienPhong.getText().trim()),
                        Double.parseDouble(tienDV.getText().trim()), Double.parseDouble(tienHH.getText().trim()),
                        old.getPhuThu(), old.getGiamGia(), old.getTienCoc(), Double.parseDouble(tongTien.getText().trim()),
                        old.getPhuongThucThanhToan(), String.valueOf(trangThai.getSelectedItem()));
                if (hd.suaHoaDon()) JOptionPane.showMessageDialog(parent, "Sửa thành công");
                else JOptionPane.showMessageDialog(parent, "Không sửa được hóa đơn.\n" + getLastErrorMessage());
            } catch (Exception e) {
                JOptionPane.showMessageDialog(parent, "Lỗi nhập liệu: " + e.getMessage());
            }
        }
    }

    public static void xoaThongKeGUI(JFrame parent, JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(parent, "Chọn hóa đơn cần xóa!"); return; }
        int modelRow = table.convertRowIndexToModel(row);
        String maHD = String.valueOf(table.getModel().getValueAt(modelRow, 0));
        if (JOptionPane.showConfirmDialog(parent, "Bạn có chắc chắn muốn xóa hóa đơn " + maHD + "?", "Xác nhận", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            if (xoaHoaDon(maHD)) JOptionPane.showMessageDialog(parent, "Xóa thành công");
            else JOptionPane.showMessageDialog(parent, "Không xóa được hóa đơn.\n" + getLastErrorMessage());
        }
    }

    private static String emptyToNull(String s) { return isBlank(s) ? null : s.trim(); }
}
