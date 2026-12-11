# Kiểm thử Tính khả dụng (Usability & UX Testing)

Đánh giá mức độ dễ học, tốc độ thao tác, tính trực quan và khả năng phòng tránh sai sót của giao diện Java Swing đối với nhân viên lễ tân, thu ngân và quản lý khách sạn.

## Quy ước mã ca kiểm thử
- `USA-HEU-xx`: Đánh giá chuyên gia theo 10 nguyên tắc Heuristic của Nielsen
- `USA-NAV-xx`: Điều hướng màn hình & luồng phím tắt tại quầy lễ tân
- `USA-FRM-xx`: Trải nghiệm nhập biểu mẫu, cảnh báo lỗi & hộp thoại xác nhận
- `USA-EFF-xx`: Đo hiệu suất hoàn thành tác vụ thực tế của người dùng
- `USA-INV-xx`: Khả năng đọc hiểu & thẩm mỹ của phiếu hóa đơn HTML/bản in

## Cấu trúc thư mục
- `heuristics-evaluation/`: Độ nhận diện trực quan của lưới thẻ phòng (màu trạng thái *Trống / Đang thuê / Đã đặt / Bảo trì*), sự nhất quán thuật ngữ tiếng Việt trên toàn ứng dụng.
- `navigation-keyboard-flow/`: Thứ tự di chuyển phím `Tab`, xác nhận `Enter`, đóng `Esc`, luồng chuyển đổi giữa `TrangchuGUI`, `MenuGUI`, `SidebarGUI` và các màn hình nghiệp vụ.
- `forms-dialogs-feedback/`: Tính rõ ràng, lịch sự và hướng dẫn sửa lỗi cụ thể trên `CustomDialog`, `BookingSuccessDialog`, `CheckoutConfirmDialog`; cơ chế chống bấm nhầm *Xóa / Hủy phiếu*.
- `receptionist-task-efficiency/`: Kịch bản đo số thao tác chuột/phím và thời gian nhân viên lễ tân hoàn tất ca check-in khách lẻ, khách đoàn và check-out giờ cao điểm.
- `invoice-print-readability/`: Kiểm tra phông chữ tiếng Việt UTF-8, căn lề bảng chi phí, định dạng tiền tệ VNĐ trên tệp `HoaDon_<MaHD>.html` khi xem và in giấy A4/A5.
- `checklists-surveys/`: Bảng kiểm chuẩn UX và biểu mẫu khảo sát điểm khả dụng hệ thống (SUS - System Usability Scale).
- `reports/`: Tổng hợp vấn đề trải nghiệm người dùng, ảnh minh họa và đề xuất cải tiến giao diện.
