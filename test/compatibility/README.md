# Kiểm thử Tính tương thích (Compatibility Testing)

Đảm bảo phần mềm **Quản lý Nhà nghỉ - Khách sạn** vận hành ổn định, hiển thị đúng bố cục và lưu trữ chuẩn tiếng Việt trên các cấu hình máy trạm quầy lễ tân, phiên bản JDK, SQL Server và trình duyệt in hóa đơn khác nhau.

## Quy ước mã ca kiểm thử
- `CMP-OS-xx`: Tương thích Hệ điều hành & thiết lập vùng (Locale/Timezone)
- `CMP-JVM-xx`: Tương thích phiên bản Java Runtime / JDK
- `CMP-DB-xx`: Tương thích phiên bản SQL Server & JDBC Driver
- `CMP-DPI-xx`: Tương thích độ phân giải màn hình & tỷ lệ phóng (DPI Scaling)
- `CMP-BRW-xx`: Tương thích trình duyệt hiển thị/in hóa đơn HTML

## Cấu trúc thư mục
- `os-platforms/`: Kiểm chứng trên Windows 10 / Windows 11, phân quyền ghi thư mục xuất hóa đơn (`user.home/HoaDon`), định dạng ngày tháng & dấu phân cách số theo Windows Regional Settings (`vi-VN`, `en-US`).
- `jvm-runtimes/`: Đối chiếu chạy trên JDK 17 LTS, JDK 21 LTS, giao diện Swing Look & Feel và cấu hình module `java.desktop`.
- `database-engines/`: Tương thích SQL Server 2019 / 2022 / Express Edition, Collation tiếng Việt có dấu (`NVARCHAR`), cấu hình mã hóa kết nối TLS/SSL của `mssql-jdbc`.
- `display-dpi-resolution/`: Kiểm tra không vỡ khung, không cắt chữ các màn hình nhiều trường (`ThuePhongGUI`, `TraPhongGUI`, `ThongKeGUI`) ở độ phân giải `1366x768`, `1920x1080` với Windows Scaling `100%`, `125%`, `150%`.
- `browser-invoice-output/`: Kiểm tra kết xuất và hộp thoại in PDF tệp `HoaDon_<MaHD>.html` trên Microsoft Edge, Google Chrome và Mozilla Firefox.
- `environment-matrix/`: Ma trận tổ hợp môi trường phần cứng/phần mềm mục tiêu.
- `reports/`: Biên bản đối chiếu và ảnh chụp màn hình trên từng cấu hình thử nghiệm.
