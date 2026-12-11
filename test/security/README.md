# Kiểm thử Bảo mật (Security Testing)

Đánh giá an toàn thông tin cho ứng dụng Desktop Java Swing kết nối SQL Server qua JDBC, tập trung vào xác thực, phân quyền vai trò nhân sự khách sạn, an toàn truy vấn và bảo mật thông tin định danh khách lưu trú.

## Quy ước mã ca kiểm thử
- `SEC-AUTH-xx`: Xác thực tài khoản, mật khẩu BCrypt & CAPTCHA
- `SEC-RBAC-xx`: Phân quyền theo vai trò (`ADMIN`, `QUAN_LY`, `LE_TAN`)
- `SEC-SQLI-xx`: Chống SQL Injection & kiểm tra đầu vào độc hại
- `SEC-PRIV-xx`: Bảo vệ dữ liệu nhạy cảm của khách hàng & cấu hình kết nối
- `SEC-ABUSE-xx`: Chống lợi dụng/gian lận logic nghiệp vụ tài chính

## Cấu trúc thư mục theo bề mặt tấn công & nghiệp vụ
- `authentication/`: Độ mạnh băm `BCrypt`, chống vượt `CAPTCHA`, khóa/chống dò mật khẩu liên tiếp trên `LoginForm`.
- `authorization-rbac/`: Kiểm soát chặt quyền giữa `ADMIN` (quản trị tài khoản), `QUAN_LY` (danh mục, nhân sự, thống kê) và `LE_TAN` (đặt/thuê/trả phòng, tra cứu khách); chặn leo thang đặc quyền.
- `sql-injection-input/`: Thử nghiệm chèn chuỗi SQL đặc biệt, ký tự Unicode biên và tràn độ dài cột trên mọi ô tìm kiếm/nhập liệu (`KhachHang`, `Phong`, `PhieuThue`, `HoaDon`, `HangHoa`).
- `data-privacy-protection/`: Bảo vệ dữ liệu định danh khách lưu trú (`CCCD`, `SoDienThoai`, `Email`), không lộ mật khẩu SQL/tài khoản trong log console hoặc tệp xuất `HoaDon_*.html`.
- `business-logic-abuse/`: Ngăn nhập số lượng hàng hóa âm, tiền cọc/giảm giá âm, sửa lệch tổng tiền thanh toán hoặc tất toán lặp một hóa đơn.
- `payloads/`: Danh mục chuỗi dữ liệu thử nghiệm bảo mật (chỉ chạy trên CSDL kiểm thử cô lập `*_test` / `*_TEST`).
- `reports/`: Báo cáo đánh giá lỗ hổng, phân loại mức độ nghiêm trọng và biên bản khắc phục.
