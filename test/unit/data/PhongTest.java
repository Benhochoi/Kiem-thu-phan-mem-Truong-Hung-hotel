package data;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class PhongTest extends Fixtures {

    @Test
    @DisplayName("UT-PHONG-01 | Khoi tao phong voi 6 tham so")
    void tc01() {
        var p = new Phong(
            "P101", "Phòng 101", "Đơn", "TRONG", 300000, 4
        );

        assertAll(
            () -> assertEquals("P101", p.getMaPhong()),
            () -> assertEquals("Phòng 101", p.getTenPhong()),
            () -> assertEquals("Đơn", p.getLoaiPhong()),
            () -> assertEquals("TRONG", p.getTinhTrang()),
            () -> assertEquals(300000, p.getGiaPhong(), 0.001),
            () -> assertEquals(4, p.getSoNguoiToiDa())
        );
    }

    @Test
    @DisplayName("UT-PHONG-02 | Kiem tra gia tri bien cua suc chua")
    void tc02() {
        for (int x : new int[]{-1, 0, 1}) {
            var p = new Phong(
                "P101", "Phòng 101", "Đơn", "TRONG", 300000, x
            );

            assertEquals(
                x > 0 ? x : 2,
                p.getSoNguoiToiDa(),
                "Dau vao = " + x
            );
        }
    }

    @Test
    @DisplayName("UT-PHONG-03 | Khoi tao phong voi 4 tham so")
    void tc03() {
        var p = new Phong("P101", "Đơn", "TRONG", 300000);

        assertAll(
            () -> assertEquals("P101", p.getMaPhong()),
            () -> assertEquals("P101", p.getTenPhong()),
            () -> assertEquals("Đơn", p.getLoaiPhong()),
            () -> assertEquals("TRONG", p.getTinhTrang()),
            () -> assertEquals(300000, p.getGiaPhong(), 0.001),
            () -> assertEquals(2, p.getSoNguoiToiDa()),
            () -> assertNull(p.getGhiChu())
        );
    }

    @Test
    @DisplayName("UT-PHONG-04 | Kiem tra trang thai bao tri")
    void tc04() {
        for (String s : new String[]{
            "BAO_TRI", "Sửa chữa", "maintenance"
        }) {
            assertTrue(Phong.isBaoTri(s), s);
        }

        for (String s : new String[]{"TRONG", "", null}) {
            assertFalse(Phong.isBaoTri(s), String.valueOf(s));
        }
    }

    @Test
    @DisplayName("UT-PHONG-05 | Kiem tra trang thai dang thue")
    void tc05() {
        for (String s : new String[]{
            "DANG_THUE", "Có khách", "Đã thuê", "occupied"
        }) {
            assertTrue(Phong.isDangThue(s), s);
        }

        for (String s : new String[]{"TRONG", "", null}) {
            assertFalse(Phong.isDangThue(s), String.valueOf(s));
        }
    }

    @Test
    @DisplayName("UT-PHONG-06 | Kiem tra trang thai dang don")
    void tc06() {
        for (String s : new String[]{
            "DANG_DON", "Dọn phòng", "cleaning"
        }) {
            assertTrue(Phong.isDangDon(s), s);
        }

        for (String s : new String[]{"TRONG", "", null}) {
            assertFalse(Phong.isDangDon(s), String.valueOf(s));
        }
    }

    @Test
    @DisplayName("UT-PHONG-07 | Kiem tra trang thai da dat")
    void tc07() {
        for (String s : new String[]{
            "DA_DAT", "Đặt trước", "reserved"
        }) {
            assertTrue(Phong.isDaDat(s), s);
        }

        for (String s : new String[]{"TRONG", "", null}) {
            assertFalse(Phong.isDaDat(s), String.valueOf(s));
        }
    }

    @Test
    @DisplayName("UT-PHONG-08 | Kiem tra trang thai phong trong")
    void tc08() {
        for (String s : new String[]{
            "TRONG", "Phòng trống", "available"
        }) {
            assertTrue(Phong.isTrong(s), s);
        }

        for (String s : new String[]{"DANG_THUE", "", null}) {
            assertFalse(Phong.isTrong(s), String.valueOf(s));
        }
    }

    @Test
    @DisplayName("UT-PHONG-09 | Chuan hoa trang thai qua phuong thuc cong khai")
    void tc09() {
        for (String s : new String[]{
            "  ĐANG THUÊ  ", "đang-thuê", "Đang_thuê"
        }) {
            assertTrue(Phong.isDangThue(s), s);
        }
    }
}