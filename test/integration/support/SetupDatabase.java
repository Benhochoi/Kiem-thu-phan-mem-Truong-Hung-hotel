package support;

import data.BCrypt;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;

public class SetupDatabase {
    private static final String TEST_PASS_HASH = BCrypt.hashpw("Test@2026", BCrypt.gensalt(12));
    private static volatile String initializedDb = null;

    public static void main(String[] args) throws Exception {
        String id = args[0];
        validateCaseId(id);
        String db = TestDb.name();
        try (var c = TestDb.connect("master")) {
            try (var p = c.prepareStatement("SELECT DB_ID(?)")) {
                p.setString(1, db);
                try (var r = p.executeQuery()) {
                    r.next();
                    if (r.getObject(1) != null) {
                        throw new IllegalStateException("DB đã tồn tại. Không xóa/ghi đè; chọn tên mới.");
                    }
                }
            }
            try (var s = c.createStatement()) {
                s.executeUpdate("CREATE DATABASE [" + db + "]");
            }
        }
        applySchema();
        initializedDb = db;
        seedFixture(id);
        System.out.println("Đã tạo DB riêng: " + db + " | " + id + " | tài khoản it_admin, it_user / Test@2026");
    }

    /**
     * Dùng cho chế độ tự động (AutoIntegration): tạo DB 1 lần cho phiên chạy và làm sạch + nạp lại fixture chuẩn cho từng ca.
     */
    public static synchronized void prepareCase(String id) throws Exception {
        validateCaseId(id);
        TestDb.setSimulateDown(false);
        String db = TestDb.name();
        if (!db.equals(initializedDb)) {
            boolean exists;
            try (var c = TestDb.connect("master")) {
                try (var p = c.prepareStatement("SELECT DB_ID(?)")) {
                    p.setString(1, db);
                    try (var r = p.executeQuery()) {
                        r.next();
                        exists = r.getObject(1) != null;
                    }
                }
                if (!exists) {
                    try (var s = c.createStatement()) {
                        s.executeUpdate("CREATE DATABASE [" + db + "]");
                    }
                }
            }
            if (!exists) {
                applySchema();
            }
            initializedDb = db;
        }
        wipeAllTables();
        seedFixture(id);
    }

    private static void validateCaseId(String id) {
        if (!id.matches("IT-(DN-0[1-7]|TP-(0[1-9]|10)|HH-0[1-7]|TT-0[1-9])")) {
            throw new IllegalArgumentException("Sai mã ca: " + id);
        }
    }

    private static void applySchema() throws Exception {
        String schema = Files.readString(TestDb.supportFile("schema.sql"));
        try (var c = TestDb.open(); var st = c.createStatement()) {
            for (String q : schema.split("(?im)^GO\\s*$")) {
                if (!q.isBlank()) st.execute(q);
            }
        }
    }

    private static void wipeAllTables() throws SQLException {
        String[] cleanup = {
            "DROP TRIGGER IF EXISTS dbo.JUNIT_InjectFailure",
            "IF OBJECT_ID('dbo.ChiTietHoaDon','U') IS NOT NULL DELETE FROM dbo.ChiTietHoaDon",
            "DELETE FROM dbo.HoaDon",
            "IF OBJECT_ID('dbo.SuDungHangHoa','U') IS NOT NULL DELETE FROM dbo.SuDungHangHoa",
            "IF OBJECT_ID('dbo.ChiTietDichVuPhieuThue','U') IS NOT NULL DELETE FROM dbo.ChiTietDichVuPhieuThue",
            "IF OBJECT_ID('dbo.DichVuPhu','U') IS NOT NULL DELETE FROM dbo.DichVuPhu",
            "DELETE FROM dbo.ChiTietPhieuThue",
            "DELETE FROM dbo.PhieuThue",
            "DELETE FROM dbo.HangHoa",
            "DELETE FROM dbo.Phong",
            "DELETE FROM dbo.NhaCungCap",
            "DELETE FROM dbo.KhachHang",
            "DELETE FROM dbo.TaiKhoan",
            "DELETE FROM dbo.NhanVien"
        };
        try (var c = TestDb.open(); var st = c.createStatement()) {
            for (String sql : cleanup) {
                st.execute(sql);
            }
        }
    }

    private static void seedFixture(String id) throws SQLException {
        TestDb.sql("INSERT dbo.NhanVien(MaNhanVien,HoTen,Luong,ChucVu) VALUES ('NV_IT01',N'Nhân viên kiểm thử',8000000,N'Lễ tân')");
        for (String[] account : new String[][]{
                {"it_admin", "ADMIN"},
                {"it_user", id.equals("IT-DN-01") ? "ADMIN" : id.equals("IT-DN-06") ? "QUAN_LY" : "LE_TAN"}}) {
            TestDb.sql("INSERT dbo.TaiKhoan(username,password,role,MaNhanVien) VALUES (?,?,?,'NV_IT01')",
                    account[0], TEST_PASS_HASH, account[1]);
        }
        if (!id.equals("IT-TP-01")) {
            TestDb.sql("INSERT dbo.KhachHang(MaKhachHang,TenKhachHang,HoTen,SoDienThoai,CanCuocCongDan) VALUES ('KH_IT01',N'Khách kiểm thử',N'Khách kiểm thử','0901234567','001200000001')");
        }
        for (int i = 1; i <= 2; i++) {
            TestDb.sql("INSERT dbo.Phong(MaPhong,TenPhong,LoaiPhong,TinhTrang,GiaPhong,SoNguoiToiDa) VALUES (?,?,N'Đơn','TRONG',?,2)",
                    "P_IT0" + i, "Phòng IT " + i, i == 1 ? 300000 : 400000);
        }
        for (int i = 1; i <= 2; i++) {
            TestDb.sql("INSERT dbo.HangHoa(MaHangHoa,TenHangHoa,SoLuong,DonGiaNhap,DonGiaBan,DonViTinh) VALUES (?,?,?,0,?,N'Chai')",
                    "HH_IT0" + i, "Hàng IT " + i, i == 1 ? 10 : 5, i == 1 ? 20000 : 15000);
        }
        LocalDate d = LocalDate.now();
        boolean future = id.equals("IT-TP-06") || id.equals("IT-TP-07");
        boolean booked = future || id.equals("IT-TP-04");
        boolean payment = id.startsWith("IT-HH") || id.startsWith("IT-TT");
        if (booked || payment) {
            var start = future ? d.plusDays(3) : payment ? d.minusDays(2) : d;
            var end = future ? d.plusDays(5) : payment ? d : d.plusDays(2);
            String state = booked ? "DA_DAT" : "DANG_THUE";
            TestDb.sql("INSERT dbo.PhieuThue(MaPhieuThue,MaKhachHang,MaPhong,MaNhanVien,NgayNhanPhong,NgayTraDuKien,SoNguoi,TienCoc,TrangThai) VALUES ('PT90001','KH_IT01','P_IT01','NV_IT01',?,?,2,0,?)",
                    start.toString(), end.toString(), state);
            TestDb.sql("INSERT dbo.ChiTietPhieuThue VALUES ('PT90001','P_IT01',300000)");
            if (id.equals("IT-TT-03")) {
                TestDb.sql("INSERT dbo.ChiTietPhieuThue VALUES ('PT90001','P_IT02',400000)");
            }
            if (payment) {
                TestDb.sql("UPDATE dbo.Phong SET TinhTrang=N'Đang thuê' WHERE MaPhong IN (SELECT MaPhong FROM dbo.ChiTietPhieuThue)");
                boolean money = id.equals("IT-TT-02") || id.equals("IT-TT-08");
                TestDb.sql("UPDATE dbo.PhieuThue SET TienCoc=? WHERE MaPhieuThue='PT90001'", money ? 200000 : 0);
                TestDb.sql("INSERT dbo.HoaDon(MaHoaDon,MaPhieuThue,MaKhachHang,MaPhong,MaNhanVien,NgayNhanPhong,TienPhong,TienDichVu,TienHangHoa,PhuThu,GiamGia,TienCoc,TongTien,TrangThaiThanhToan) VALUES ('HD90001','PT90001','KH_IT01','P_IT01','NV_IT01',?,?,?,?,?,?,?,?, 'CHUA_THANH_TOAN')",
                        start.toString(),
                        id.equals("IT-TT-03") ? 1400000 : 600000,
                        money ? 100000 : 0,
                        0,
                        money ? 20000 : 0,
                        money ? 30000 : 0,
                        money ? 200000 : 0,
                        money ? 490000 : 600000);
                if (id.equals("IT-TT-04")) {
                    TestDb.sql("INSERT dbo.SuDungHangHoa(MaSuDungHangHoa,MaPhieuThue,MaHangHoa,SoLuong,DonGiaBanTaiThoiDiem,ThanhTien) VALUES ('SD_IT01','PT90001','HH_IT02',4,15000,60000)");
                    TestDb.sql("UPDATE dbo.HangHoa SET SoLuong=1 WHERE MaHangHoa='HH_IT02'");
                }
            }
        }
        if (id.equals("IT-TT-08")) {
            for (int i = 2; i <= 3; i++) {
                String pt = "PT9000" + i, hd = "HD9000" + i;
                TestDb.sql("INSERT dbo.PhieuThue(MaPhieuThue,MaKhachHang,MaPhong,MaNhanVien,NgayNhanPhong,NgayTraDuKien,SoNguoi,TienCoc,TrangThai) VALUES (?,'KH_IT01','P_IT01','NV_IT01',?,?,2,0,?)",
                        pt, d.minusDays(10).toString(), d.minusDays(8).toString(), i == 2 ? "DA_TRA" : "DA_HUY");
                TestDb.sql("INSERT dbo.HoaDon(MaHoaDon,MaPhieuThue,MaKhachHang,MaPhong,MaNhanVien,NgayNhanPhong,NgayTraPhong,TongTien,TrangThaiThanhToan) VALUES (?,?,'KH_IT01','P_IT01','NV_IT01',?,?,999999,?)",
                        hd, pt, d.minusDays(10).toString(), d.toString(), i == 2 ? "CHUA_THANH_TOAN" : "DA_HUY");
            }
        }
    }
}
