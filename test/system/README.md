# Kiểm thử Hệ thống (System Testing)

Kiểm chứng toàn bộ hệ thống **Quản lý Nhà nghỉ - Khách sạn Trường Hưng** ở mức đầu-cuối (End-to-End) trên môi trường đóng gói hoàn chỉnh như vận hành thực tế tại quầy lễ tân và bộ phận quản lý.

## Quy ước mã ca kiểm thử
- `SYS-E2E-xx`: Quy trình nghiệp vụ khép kín đầu-cuối
- `SYS-SMK-xx`: Kiểm thử khói (Smoke / Sanity) sau mỗi bản dựng
- `SYS-REG-xx`: Kiểm thử hồi quy sau khi sửa lỗi (`DEF-*`)
- `SYS-REC-xx`: Kiểm thử chịu lỗi và phục hồi hệ thống

## Cấu trúc thư mục theo nghiệp vụ
- `e2e-workflows/`
  - `walkin-stay-checkout/`: Khách vãng lai nhận phòng trực tiếp -> dịch vụ phụ / minibar -> thanh toán -> xuất hóa đơn HTML -> ghi nhận doanh thu.
  - `reservation-booking-lifecycle/`: Đặt phòng trước (`DA_DAT`) -> kiểm tra giữ lịch -> nhận phòng (`DANG_THUE`) hoặc hủy phiếu giải phóng phòng.
  - `group-multi-room-stay/`: Khách đoàn thuê gộp nhiều phòng trên 1 phiếu thuê -> đặt cọc / phụ thu -> trả phòng đồng loạt.
  - `inventory-minibar-supply/`: Nhà cung cấp -> nhập hàng hóa vào kho -> khách tiêu dùng tại phòng -> đối soát trừ tồn kho.
  - `shift-closing-revenue-report/`: Chốt ca lễ tân -> quản lý đối soát hóa đơn đã thanh toán & biểu đồ thống kê doanh thu (`ThongKeGUI`).
- `smoke-sanity/`: Kịch bản kiểm tra nhanh các chức năng cốt lõi trước khi bàn giao bản build.
- `regression/`: Tập ca kiểm thử hồi quy chống tái phát lỗi cũ.
- `recovery-fault-tolerance/`: Xử lý mất kết nối SQL Server đột ngột, đóng ứng dụng bất ngờ, khôi phục phiên làm việc.
- `fixtures/`: Bộ dữ liệu mẫu quy mô vận hành khách sạn thực tế.
- `reports/`: Biên bản nghiệm thu, nhật ký chạy và ảnh/video minh chứng.
