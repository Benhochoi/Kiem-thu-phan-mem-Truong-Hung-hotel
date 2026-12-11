package data;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class KhachHangTest extends Fixtures {

    @Test
    @DisplayName("UT-KH-01 | Khoi tao khach hang")
    void tc01() {
        var k = k();

        assertEquals("KH001", k.getMaKhachHang());
        assertEquals("Nguyễn Văn An", k.getHoTen());
        assertEquals("an@example.com", k.getEmail());
        assertEquals(d("2000-01-01"), k.getNgaySinh());
        assertEquals("0901234567", k.getSoDienThoai());
        assertEquals("001200000001", k.getCanCuocCongDan());
    }

    @Test
    @DisplayName("UT-KH-02 | Lay ma khach hang")
    void tc02() {
        assertEquals("KH001", k().getMaKhachHang());
    }

    @Test
    @DisplayName("UT-KH-03 | Lay ho ten")
    void tc03() {
        assertEquals("Nguyễn Văn An", k().getHoTen());
    }

    @Test
    @DisplayName("UT-KH-04 | Lay email")
    void tc04() {
        assertEquals("an@example.com", k().getEmail());
    }

    @Test
    @DisplayName("UT-KH-05 | Lay ngay sinh")
    void tc05() {
        assertEquals(d("2000-01-01"), k().getNgaySinh());
    }

    @Test
    @DisplayName("UT-KH-06 | Lay so dien thoai")
    void tc06() {
        assertEquals("0901234567", k().getSoDienThoai());
    }

    @Test
    @DisplayName("UT-KH-07 | Lay can cuoc cong dan")
    void tc07() {
        assertEquals("001200000001", k().getCanCuocCongDan());
    }

    @Test
    @DisplayName("UT-KH-08 | Cap nhat ho ten")
    void tc08() {
        var k = k();

        k.setHoTen("Trần Văn Bình");

        assertEquals("Trần Văn Bình", k.getHoTen());
    }

    @Test
    @DisplayName("UT-KH-09 | Cap nhat email")
    void tc09() {
        var k = k();

        k.setEmail("binh@example.com");

        assertEquals("binh@example.com", k.getEmail());
    }

    @Test
    @DisplayName("UT-KH-10 | Cap nhat ngay sinh")
    void tc10() {
        var k = k();

        k.setNgaySinh(d("2001-02-03"));

        assertEquals(d("2001-02-03"), k.getNgaySinh());
    }

    @Test
    @DisplayName("UT-KH-11 | Cap nhat so dien thoai")
    void tc11() {
        var k = k();

        k.setSoDienThoai("0987654321");

        assertEquals("0987654321", k.getSoDienThoai());
    }

    @Test
    @DisplayName("UT-KH-12 | Cap nhat can cuoc cong dan")
    void tc12() {
        var k = k();

        k.setCanCuocCongDan("001200000002");

        assertEquals("001200000002", k.getCanCuocCongDan());
    }

    @Test
    @DisplayName("UT-KH-13 | Khoi tao voi thong tin ca nhan null")
    void tc13() {
        var k = new KhachHang(
            "KH001", null, null, null, null, null
        );

        assertEquals("KH001", k.getMaKhachHang());
        assertNull(k.getHoTen());
        assertNull(k.getEmail());
        assertNull(k.getNgaySinh());
        assertNull(k.getSoDienThoai());
        assertNull(k.getCanCuocCongDan());
    }

    @Test
    @DisplayName("UT-KH-14 | Cap nhat nhieu thuoc tinh")
    void tc14() {
        var k = k();

        k.setHoTen("Trần Văn Bình");
        k.setEmail("binh@example.com");
        k.setSoDienThoai("0987654321");

        assertEquals("Trần Văn Bình", k.getHoTen());
        assertEquals("binh@example.com", k.getEmail());
        assertEquals("0987654321", k.getSoDienThoai());
        assertEquals(d("2000-01-01"), k.getNgaySinh());
        assertEquals("001200000001", k.getCanCuocCongDan());
    }

    @Test
    @DisplayName("UT-KH-15 | Ma khach hang khong doi sau cap nhat")
    void tc15() {
        var k = k();

        k.setHoTen("Trần Văn Bình");
        k.setEmail("binh@example.com");
        k.setNgaySinh(d("2001-02-03"));
        k.setSoDienThoai("0987654321");
        k.setCanCuocCongDan("001200000002");

        assertEquals("KH001", k.getMaKhachHang());
    }
}