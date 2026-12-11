# Kiến trúc Tổ chức Thư mục Kiểm thử Toàn diện (`test/`)

Hệ thống thư mục kiểm thử của dự án **Quản lý Nhà nghỉ - Khách sạn Trường Hưng** được thiết kế chuẩn hóa gồm **8 loại hình kiểm thử** độc lập, tách biệt rõ giữa **Kịch bản/Phạm vi nghiệp vụ — Dữ liệu mẫu/Tiêu chuẩn — Kết quả & Bằng chứng (`reports/`)**, đảm bảo không can thiệp mã nguồn gốc `src/` và không chạm vào CSDL vận hành `Quanlykhachsan`.

---

## 1. Bảng tổng hợp 8 phân hệ kiểm thử & Quy ước mã định danh

| STT | Loại kiểm thử | Thư mục gốc | Tiền tố mã ca | Trạng thái & Vai trò |
| :-: | :--- | :--- | :---: | :--- |
| 1 | **Kiểm thử Đơn vị** *(Unit)* | `test/unit/` | `UT-*` | Đã vận hành tự động (68 ca JUnit 5 cho các lớp thực thể & chuẩn hóa trạng thái) |
| 2 | **Kiểm thử Tích hợp** *(Integration)* | `test/integration/` | `IT-*` | Đã vận hành tự động (33 ca Swing EDT + JDBC + SQL Server kiểm thử cô lập) |
| 3 | **Kiểm thử Hệ thống** *(System / E2E)* | `test/system/` | `SYS-*` | Quy trình nghiệp vụ khép kín đầu-cuối, Smoke, Regression & Chịu lỗi hệ thống |
| 4 | **Kiểm thử Hiệu năng** *(Performance)* | `test/performance/` *(kết nối `HotelPerf`)* | `PERF-*` | Đã vận hành 20 ca đo phản hồi EDT, Load, Stress/Spike & Endurance/Soak |
| 5 | **Kiểm thử Bảo mật** *(Security)* | `test/security/` | `SEC-*` | Xác thực BCrypt/CAPTCHA, phân quyền RBAC 3 vai trò, chống SQLi, bảo vệ CCCD/SĐT |
| 6 | **Kiểm thử Tính khả dụng** *(Usability)* | `test/usability/` | `USA-*` | Đánh giá Heuristic, tốc độ thao tác quầy lễ tân, luồng phím tắt, độ rõ hóa đơn in |
| 7 | **Kiểm thử Tính tương thích** *(Compatibility)* | `test/compatibility/` | `CMP-*` | Đa cấu hình Windows 10/11, JDK 17/21, SQL Server, độ phân giải DPI & trình duyệt |
| 8 | **Kiểm thử Bao phủ** *(Coverage)* | `test/coverage/` | `COV-*` | Đo bao phủ mã nguồn (Line/Branch/Method), bao phủ yêu cầu RTM & sơ đồ trạng thái |

---

## 2. Nguyên tắc bảo quản, mở rộng và cập nhật

1. **Quy tắc 3 tầng nhất quán trong mỗi loại kiểm thử:**
   - **Các thư mục con theo nghiệp vụ:** Lưu đặc tả kịch bản, checklist hoặc mã nguồn test tương ứng đúng luồng khách sạn (*Đăng nhập/Phân quyền, Đặt/Nhận phòng, Khách đoàn, Hàng hóa/Minibar, Trả phòng/Hóa đơn, Thống kê doanh thu*).
   - **Thư mục tài nguyên nền (`fixtures/`, `support/`, `payloads/`, `baselines-sla/`, `environment-matrix/`, `quality-gates/`):** Lưu dữ liệu đầu vào cố định, cấu hình môi trường và ngưỡng tiêu chuẩn để tái sử dụng.
   - **Thư mục đầu ra (`reports/`):** Chỉ lưu kết quả thực thi, log, XML/CSV và ảnh chụp minh chứng. Khi dọn dẹp chỉ cần làm sạch `reports/` mà không ảnh hưởng kịch bản gốc.
2. **Cô lập tuyệt đối dữ liệu thật:**
   - Mọi kịch bản có thao tác CSDL (`integration`, `system`, `performance`, `security`) bắt buộc chỉ chạy trên CSDL hậu tố `*_test` hoặc `Quanlykhachsan_JUnit_*_TEST`.
3. **Tương thích IDE (Eclipse / VS Code):**
   - Tệp `.classpath` đã cấu hình `excluding` sẵn cho các cây thư mục mở rộng chưa biên dịch Java trực tiếp, đảm bảo IDE không cảnh báo sai package. Khi bổ sung code JUnit mới cho bất kỳ phân hệ nào, chỉ cần khai báo thư mục nguồn tương ứng vào `build.ps1` / `.classpath`.
