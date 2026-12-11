package it;

import org.junit.jupiter.api.*;

@Tag("integration")
@TestMethodOrder(MethodOrderer.MethodName.class)
public class HotelIntegrationTest {

    private static void executeCase(String id) throws Exception {
        if ("true".equalsIgnoreCase(System.getProperty("it.assisted"))) {
            Assisted.run(id);
        } else {
            AutoIntegration.run(id);
        }
    }

    @Test @DisplayName("IT-DN-01 | AUTO | Đăng nhập → CSDL → giao diện theo vai trò.") void IT_DN_01() throws Exception { executeCase("IT-DN-01"); }
    @Test @DisplayName("IT-DN-02 | AUTO | Kết quả xác thực thất bại từ CSDL được phản ánh đúng trên giao diện.") void IT_DN_02() throws Exception { executeCase("IT-DN-02"); }
    @Test @DisplayName("IT-DN-03 | AUTO | Xử lý truy vấn không tìm thấy tài khoản.") void IT_DN_03() throws Exception { executeCase("IT-DN-03"); }
    @Test @DisplayName("IT-DN-04 | AUTO | Vai trò đăng nhập → quyền thao tác bảng dữ liệu.") void IT_DN_04() throws Exception { executeCase("IT-DN-04"); }
    @Test @DisplayName("IT-DN-05 | AUTO | Tạo tài khoản → lưu CSDL → sử dụng để đăng nhập.") void IT_DN_05() throws Exception { executeCase("IT-DN-05"); }
    @Test @DisplayName("IT-DN-06 | AUTO | Cập nhật vai trò trong CSDL → quyền ở lần đăng nhập tiếp theo.") void IT_DN_06() throws Exception { executeCase("IT-DN-06"); }
    @Test @DisplayName("IT-DN-07 | AUTO | Lỗi kết nối SQL Server → xử lý lỗi đăng nhập.") void IT_DN_07() throws Exception { executeCase("IT-DN-07"); }

    @Test @DisplayName("IT-TP-01 | AUTO | Khách hàng mới → dữ liệu dùng trong thuê phòng.") void IT_TP_01() throws Exception { executeCase("IT-TP-01"); }
    @Test @DisplayName("IT-TP-02 | AUTO | Thuê ngay → phiếu thuê → chi tiết phòng → hóa đơn tạm.") void IT_TP_02() throws Exception { executeCase("IT-TP-02"); }
    @Test @DisplayName("IT-TP-03 | AUTO | Đặt trước → lưu lịch thuê, chưa nhận phòng.") void IT_TP_03() throws Exception { executeCase("IT-TP-03"); }
    @Test @DisplayName("IT-TP-04 | AUTO | Nhận phòng từ phiếu đặt → phòng và hóa đơn.") void IT_TP_04() throws Exception { executeCase("IT-TP-04"); }
    @Test @DisplayName("IT-TP-05 | AUTO | Kiểm tra mã khách hàng trước khi lưu phiếu thuê.") void IT_TP_05() throws Exception { executeCase("IT-TP-05"); }
    @Test @DisplayName("IT-TP-06 | AUTO | Danh sách phòng → kiểm tra lịch thuê trong CSDL.") void IT_TP_06() throws Exception { executeCase("IT-TP-06"); }
    @Test @DisplayName("IT-TP-07 | AUTO | Kiểm tra biên giữa hai lịch đặt phòng.") void IT_TP_07() throws Exception { executeCase("IT-TP-07"); }
    @Test @DisplayName("IT-TP-08 | AUTO | Một phiếu thuê → nhiều phòng và chi tiết phòng.") void IT_TP_08() throws Exception { executeCase("IT-TP-08"); }
    @Test @DisplayName("IT-TP-09 | AUTO | Phòng thay đổi sau khi được tải lên giao diện.") void IT_TP_09() throws Exception { executeCase("IT-TP-09"); }
    @Test @DisplayName("IT-TP-10 | AUTO | Lỗi ghi thành phần sau → hoàn tác toàn bộ giao dịch thuê.") void IT_TP_10() throws Exception { executeCase("IT-TP-10"); }

    @Test @DisplayName("IT-HH-01 | AUTO | CSDL hàng hóa → danh sách lựa chọn trên màn hình trả phòng.") void IT_HH_01() throws Exception { executeCase("IT-HH-01"); }
    @Test @DisplayName("IT-HH-02 | AUTO | Chọn hàng hóa vượt tồn kho.") void IT_HH_02() throws Exception { executeCase("IT-HH-02"); }
    @Test @DisplayName("IT-HH-03 | AUTO | Chọn cùng hàng hóa nhiều lần → cộng số lượng.") void IT_HH_03() throws Exception { executeCase("IT-HH-03"); }
    @Test @DisplayName("IT-HH-04 | AUTO | Thanh toán → trừ tồn kho đúng một lần.") void IT_HH_04() throws Exception { executeCase("IT-HH-04"); }
    @Test @DisplayName("IT-HH-05 | AUTO | Hủy xác nhận thanh toán → không cập nhật CSDL.") void IT_HH_05() throws Exception { executeCase("IT-HH-05"); }
    @Test @DisplayName("IT-HH-06 | AUTO | Tồn kho thay đổi giữa lúc chọn hàng và thanh toán.") void IT_HH_06() throws Exception { executeCase("IT-HH-06"); }
    @Test @DisplayName("IT-HH-07 | AUTO | Trừ kho nhiều mặt hàng → hoàn tác khi một mặt hàng thất bại.") void IT_HH_07() throws Exception { executeCase("IT-HH-07"); }

    @Test @DisplayName("IT-TT-01 | AUTO | Thanh toán → cập nhật hóa đơn, phiếu thuê và phòng.") void IT_TT_01() throws Exception { executeCase("IT-TT-01"); }
    @Test @DisplayName("IT-TT-02 | AUTO | Tổng hợp các khoản tiền từ phòng, dịch vụ, hàng hóa, giảm giá và cọc.") void IT_TT_02() throws Exception { executeCase("IT-TT-02"); }
    @Test @DisplayName("IT-TT-03 | AUTO | Trả một phiếu thuê nhiều phòng → cập nhật toàn bộ phòng liên kết.") void IT_TT_03() throws Exception { executeCase("IT-TT-03"); }
    @Test @DisplayName("IT-TT-04 | AUTO | Hàng hóa đã ghi trước đó + hàng mới chọn → tổng tiền hàng hóa.") void IT_TT_04() throws Exception { executeCase("IT-TT-04"); }
    @Test @DisplayName("IT-TT-05 | AUTO | Thanh toán lại một hóa đơn đã hoàn tất.") void IT_TT_05() throws Exception { executeCase("IT-TT-05"); }
    @Test @DisplayName("IT-TT-06 | AUTO | Cập nhật hóa đơn thất bại → không trả phòng thành công riêng lẻ.") void IT_TT_06() throws Exception { executeCase("IT-TT-06"); }
    @Test @DisplayName("IT-TT-07 | AUTO | Lỗi ở bước cập nhật sau hóa đơn → rollback toàn giao dịch.") void IT_TT_07() throws Exception { executeCase("IT-TT-07"); }
    @Test @DisplayName("IT-TT-08 | AUTO | Hóa đơn đã thanh toán → dữ liệu thống kê doanh thu.") void IT_TT_08() throws Exception { executeCase("IT-TT-08"); }
    @Test @DisplayName("IT-TT-09 | AUTO | Hóa đơn đã lưu → đọc lại thông tin khách hàng, phòng và bản in.") void IT_TT_09() throws Exception { executeCase("IT-TT-09"); }
}
