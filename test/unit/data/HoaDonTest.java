package data;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class HoaDonTest extends Fixtures {

    @Test
    @DisplayName("UT-HD-01 | Khoi tao hoa don chua thanh toan")
    void tc01() {
        assertEquals(
            "CHUA_THANH_TOAN",
            h("CHUA_THANH_TOAN").getTrangThaiThanhToan()
        );
    }

    @Test
    @DisplayName("UT-HD-02 | Khoi tao hoa don da thanh toan")
    void tc02() {
        assertEquals(
            "DA_THANH_TOAN",
            h("DA_THANH_TOAN").getTrangThaiThanhToan()
        );
    }

    @Test
    @DisplayName("UT-HD-03 | Khoi tao hoa don da huy")
    void tc03() {
        assertEquals(
            "DA_HUY",
            h("DA_HUY").getTrangThaiThanhToan()
        );
    }

    @Test
    @DisplayName("UT-HD-04 | Chuan hoa trang thai chua thanh toan")
    void tc04() {
        for (String s : new String[]{
            "Chưa thanh toán",
            " chua_thanh_toan "
        }) {
            assertEquals(
                "CHUA_THANH_TOAN",
                HoaDon.chuanHoaTrangThaiThanhToan(s)
            );
        }
    }

    @Test
    @DisplayName("UT-HD-05 | Chuan hoa trang thai da thanh toan")
    void tc05() {
        for (String s : new String[]{
            "Đã thanh toán",
            " da_thanh_toan "
        }) {
            assertEquals(
                "DA_THANH_TOAN",
                HoaDon.chuanHoaTrangThaiThanhToan(s)
            );
        }
    }

    @Test
    @DisplayName("UT-HD-06 | Chuan hoa trang thai da huy")
    void tc06() {
        for (String s : new String[]{
            "Đã hủy",
            " da_huy "
        }) {
            assertEquals(
                "DA_HUY",
                HoaDon.chuanHoaTrangThaiThanhToan(s)
            );
        }
    }

    @Test
    @DisplayName("UT-HD-07 | Chuan hoa trang thai null")
    void tc07() {
        assertEquals(
            "CHUA_THANH_TOAN",
            HoaDon.chuanHoaTrangThaiThanhToan(null)
        );
    }

    @Test
    @DisplayName("UT-HD-08 | Khoi tao voi trang thai rong hoac null")
    void tc08() {
        for (String s : new String[]{"", "   ", null}) {
            assertEquals(
                "CHUA_THANH_TOAN",
                h(s).getTrangThaiThanhToan()
            );
        }
    }

    @Test
    @DisplayName("UT-HD-09 | Hien thi trang thai chua thanh toan")
    void tc09() {
        assertEquals(
            "Chưa thanh toán",
            HoaDon.hienThiTrangThaiThanhToan("CHUA_THANH_TOAN")
        );
    }

    @Test
    @DisplayName("UT-HD-10 | Hien thi trang thai da thanh toan")
    void tc10() {
        assertEquals(
            "Đã thanh toán",
            HoaDon.hienThiTrangThaiThanhToan("DA_THANH_TOAN")
        );
    }

    @Test
    @DisplayName("UT-HD-11 | Hien thi trang thai da huy")
    void tc11() {
        assertEquals(
            "Đã hủy",
            HoaDon.hienThiTrangThaiThanhToan("DA_HUY")
        );
    }

    @Test
    @DisplayName("UT-HD-12 | Cap nhat ma phieu thue va trang thai")
    void tc12() {
        var h = h("CHUA_THANH_TOAN");

        h.setMaPhieuThue("PT002");
        h.setTrangThaiThanhToan("Đã thanh toán");

        assertEquals("PT002", h.getMaPhieuThue());
        assertEquals("DA_THANH_TOAN", h.getTrangThaiThanhToan());
    }

    @Test
    @DisplayName("UT-HD-13 | Lay gia tri cac khoan tien")
    void tc13() {
        var h = h("CHUA_THANH_TOAN");

        assertArrayEquals(
            new double[]{
                600000, 100000, 50000,
                20000, 30000, 200000, 540000
            },
            new double[]{
                h.getTienPhong(),
                h.getTienDichVu(),
                h.getTienHangHoa(),
                h.getPhuThu(),
                h.getGiamGia(),
                h.getTienCoc(),
                h.getTongTien()
            },
            0.001
        );
    }

    @Test
    @DisplayName("UT-HD-14 | Lay ngay nhan phong va ngay tra phong")
    void tc14() {
        var h = h("CHUA_THANH_TOAN");

        assertEquals(d("2026-12-01"), h.getNgayNhanPhong());
        assertEquals(d("2026-12-03"), h.getNgayTraPhong());
    }

    @Test
    @DisplayName("UT-HD-15 | Lay phuong thuc thanh toan")
    void tc15() {
        assertEquals(
            "Tiền mặt",
            h("CHUA_THANH_TOAN").getPhuongThucThanhToan()
        );
    }

    @Test
    @DisplayName("UT-HD-16 | Cap nhat ngay tra phong")
    void tc16() {
        var h = h("CHUA_THANH_TOAN");

        h.setNgayTraPhong(d("2026-12-04"));

        assertEquals(d("2026-12-04"), h.getNgayTraPhong());
    }

    @Test
    @DisplayName("UT-HD-17 | Cap nhat tong tien")
    void tc17() {
        var h = h("CHUA_THANH_TOAN");

        h.setTongTien(800000);

        assertEquals(800000, h.getTongTien(), 0.001);
    }

    @Test
    @DisplayName("UT-HD-18 | Cap nhat va chuan hoa trang thai")
    void tc18() {
        var h = h("CHUA_THANH_TOAN");

        h.setTrangThaiThanhToan("  Đã hủy  ");

        assertEquals("DA_HUY", h.getTrangThaiThanhToan());
    }

    @Test
    @DisplayName("UT-HD-19 | Xu ly trang thai khong xac dinh")
    void tc19() {
        assertEquals(
            "KHONG_XAC_DINH",
            HoaDon.chuanHoaTrangThaiThanhToan("  KHONG_XAC_DINH  ")
        );
    }

    @Test
    @DisplayName("UT-HD-20 | Hien thi trang thai null")
    void tc20() {
        assertEquals(
            "Chưa thanh toán",
            HoaDon.hienThiTrangThaiThanhToan(null)
        );
    }
}