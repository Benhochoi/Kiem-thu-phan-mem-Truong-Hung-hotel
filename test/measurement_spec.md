# Đặc tả phép đo hiệu năng – Khách sạn Trường Hưng (Phiên bản 2.0)

## 1. Phạm vi và phân định chính xác tầng đo

Bộ kiểm thử hiệu năng độc lập `data.HotelPerf` (`test/data/HotelPerf.java`) được biên dịch cùng mã nguồn thật của dự án (`src/data/*.java` và `src/data/GUI/*.java`), **không chỉnh sửa bất kỳ phương thức nghiệp vụ hay giao diện nào trong `src/`**. Khi biên dịch bản kiểm thử, chỉ riêng lớp kết nối được thay bằng adapter `test/config/quanlynhanghi_khachsan.java` nhằm bắt buộc trỏ vào cơ sở dữ liệu bản sao có hậu tố `_test` (ví dụ `Quanlykhachsan_test`), bảo vệ tuyệt đối CSDL gốc.

Bộ kiểm thử phân tách minh bạch hai tầng đo:
1. **Tầng ứng dụng – Giao diện người dùng thực tế (`layer = GUI`):** Kiểm thử giao diện Java Swing End-to-End bằng sự kiện lập trình trên `Event Dispatch Thread` (`EDT`) trên màn hình desktop thật cho các ca `PERF-01..07`, `PERF-17`, `PERF-18`, `PERF-20`.
2. **Tầng cơ sở dữ liệu (`layer = JDBC`):** Kiểm thử truy vấn đồng thời bằng **Java Multi-threaded JDBC Harness** (`ExecutorService` + `mssql-jdbc`) cho các ca `PERF-08..16`, `PERF-19`. **Không sử dụng Apache JMeter** và không đồng nhất số luồng JDBC với số người dùng thao tác trên giao diện Swing.

---

## 2. Đặc tả điểm bắt đầu và điểm kết thúc đo ở tầng GUI (`EDT`)

- Mở cửa sổ Swing thật (`LoginForm`, `MenuGUI`, `QuanLyGUI` → `KhachHangGUI`, `ThuePhongGUI`, `TraPhongGUI`), nạp dữ liệu thật từ `Quanlykhachsan_test` và điền sẵn dữ liệu biểu mẫu trước thời điểm bấm giờ (trừ từ khóa tìm kiếm của các ca tìm kiếm).
- Mọi thao tác tương tác giao diện chạy trên `AWT-EventQueue` (`EDT`), luồng điều phối (`main`) chờ ở ngoài `EDT` nên không làm nghẽn `SwingWorker` hoặc `javax.swing.Timer`.
- `System.nanoTime()` dùng để đo `elapsed_ms`; `Instant.now()` (UTC, độ chính xác tới mili-giây) ghi dấu thời gian bắt đầu và kết thúc thực tế. Đồng hồ bắt đầu ngay trước khi gửi sự kiện lên `EDT` và chỉ dừng sau khi trạng thái giao diện đích đã đạt, đóng hộp thoại modal, hoàn tất cập nhật bảng/biểu mẫu và đồng bộ vẽ Swing (`paintImmediately` + `Toolkit.sync()`).
- Các hộp thoại modal tự vẽ của phiên bản 2.0 (`BookingSuccessDialog`, `CheckoutConfirmDialog`, `CustomDialog`) được xử lý tự động bằng `javax.swing.Timer(20 ms)` trên `EDT` (nằm trong thời gian đo). Hộp thoại báo lỗi hoặc không mong đợi sẽ làm mẫu đo ghi nhận thất bại (`success = false`). Các truy vấn SQL đối chiếu tính đúng đắn của dữ liệu/tiền/tồn kho được thực hiện **sau khi đã dừng đồng hồ** nên không làm sai lệch `elapsed_ms`.
- Mặc định trong phiên chạy tự động, `Desktop.browse` được chặn qua `DesktopPeer` proxy (`-Dhotel.nobrowser=true`) để tránh bật hơn 110 tab trình duyệt ngoài làm nhiễu tài nguyên máy, nhưng toàn bộ quá trình dựng HTML hóa đơn và ghi tệp `HoaDon_<MaHD>.html` ra đĩa (`test-home/HoaDon/`) vẫn chạy thật 100% (có thể bật mở trình duyệt thật bằng cờ `-AllowBrowser`).

| Mã ca | Số mẫu | Điểm bắt đầu bấm giờ (`start_point`) | Điểm kết thúc dừng đồng hồ (`end_point`) & Xác minh sau đo |
| :--- | ---: | :--- | :--- |
| `PERF-01` | 30 | Trước khi gửi `btnLogin.doClick(0)` lên EDT (đã nhập user ADMIN BCrypt, mật khẩu đúng, CAPTCHA thật) | `MenuGUI` hiển thị thật trên màn hình (`isShowing() == true`), `LoginForm` đã đóng (bao gồm `SwingWorker` xác thực BCrypt + `Timer 600 ms` + khởi tạo & vẽ `MenuGUI`) |
| `PERF-02` | 30 | Trước khi gửi `btnLogin.doClick(0)` với mật khẩu sai | `statusLabel` trên `LoginForm` hiển thị `"Sai tên đăng nhập hoặc mật khẩu!"` và đồng bộ vẽ Swing |
| `PERF-03` | 30 | Trước khi gán mã khách hàng tồn tại vào `searchField` của `KhachHangGUI` (`BaseTableGUI`) | `TableRowSorter` lọc tập ≥ 1.000 dòng trên `JTable`, hiển thị đúng 1 dòng khớp mã khách hàng, đồng bộ vẽ `JTable` |
| `PERF-04` | 30 | Trước khi gán mã không tồn tại vào `searchField` | `JTable` cập nhật về `0` dòng hiển thị, đồng bộ vẽ `JTable` |
| `PERF-05` | 30 | Trước khi nhấn `✓ Xác Nhận Thuê Phòng` trên `ThuePhongGUI` | Giao dịch lưu xong, `BookingSuccessDialog` bật lên và đóng, form reset & `loadPhong()` hoàn tất, đồng bộ vẽ. Xác minh CSDL: `PhieuThue = DANG_THUE`, `HoaDon = CHUA_THANH_TOAN`, `Phong = Đang thuê` |
| `PERF-06` | 30 | Trước khi nhấn `✓ Thanh Toán & Xuất Hóa Đơn` trên `TraPhongGUI` (không thêm hàng hóa) | Xác nhận `CheckoutConfirmDialog`, giao dịch trả phòng & thanh toán kết hợp hoàn tất, xuất tệp HTML, đóng `CustomDialog` (`Thành Công` & `Xuất Hóa Đơn`), `loadHoaDonTuCSDL()` & đồng bộ vẽ. Xác minh `500.000đ` và trạng thái 3 bảng |
| `PERF-07` | 30 | Trước khi nhấn `✓ Thanh Toán & Xuất Hóa Đơn` (phiếu có cọc `100.000đ`, đã chọn thêm 2 hàng hóa qua hộp thoại `Chọn hàng hóa sử dụng`) | Như `PERF-06`; xác minh thêm tổng thanh toán lưu đúng `430.000đ` và tồn kho giảm đúng `2` đơn vị |
| `PERF-17` | 100 | Trước mỗi lần gán mã hợp lệ vào `searchField` trên cùng một cửa sổ `QuanLyGUI` (`KhachHangGUI` ≥ 1.000 dòng) | Kiểm tra kết quả lọc đúng 1 dòng và đồng bộ vẽ suốt 100 lần liên tiếp |
| `PERF-18` | 100 | 50 lần nhấn `ĐĂNG NHẬP` xen kẽ 50 lần nhấn `ĐĂNG XUẤT` (xác nhận `CustomDialog`) | `MenuGUI` hoặc `LoginForm` mới hiển thị hoàn tất, cửa sổ phiên cũ đã đóng |
| `PERF-20` | 100 | 50 lần nhấn thuê phòng (`ThuePhongGUI`) + 50 lần nhấn trả phòng & thanh toán tương ứng (`TraPhongGUI`) | Xác minh đồng bộ trạng thái `PhieuThue (DA_TRA)`, `HoaDon (DA_THANH_TOAN)`, `Phong (Trống)` cho toàn bộ 50 cặp giao dịch |

---

## 3. Đặc tả mô hình tải CSDL (`JDBC`)

- Mỗi luồng worker (`pool-thread-1..N`) mở sẵn một kết nối JDBC riêng trước khi bắt đầu cửa sổ tải.
- Mỗi mẫu đo bắt đầu trước `prepareStatement` / `executeQuery` và kết thúc sau khi đọc hết `ResultSet` và đóng `PreparedStatement`.
- Không dùng `Thread.sleep` giả lập độ trễ giữa các truy vấn của luồng đang hoạt động (vòng lặp kín); các luồng chưa đến ngưỡng kích hoạt trong pha `Ramp-Up` hoặc đã hạ tải sẽ tạm nghỉ ngoài tập luồng hoạt động.

| Mã ca | Luồng mục tiêu | Ramp-up / Duy trì (giây) | Nội dung truy vấn JDBC |
| :--- | :--- | :--- | :--- |
| `PERF-08` | 5 | 10 / 60 | Truy vấn thông tin xác thực tài khoản từ `dbo.TaiKhoan` |
| `PERF-09` | 5 | 10 / 60 | Tra cứu khách hàng theo khóa xoay vòng trên tập ≥ 1.000 bản ghi |
| `PERF-10` | 10 | 20 / 120 | Tra cứu khách hàng theo khóa xoay vòng trên tập ≥ 1.000 bản ghi |
| `PERF-11` | 10 | 20 / 120 | Hỗn hợp truy vấn đọc `Phong`, `HoaDon` và `KhachHang` |
| `PERF-12` | 5 → 10 → 20 → 50 | 1 / 60 mỗi bậc | Tra cứu khách hàng tăng tải theo 4 bậc liên tiếp |
| `PERF-13` | 50 | 30 / 120 | Tra cứu khách hàng ở mức quá tải 50 luồng |
| `PERF-14` | 50 → 5 | 1 / 60 | Pha phục hồi ngay sau `PERF-13` trên cùng pool kết nối |
| `PERF-15` | 5 → 50 | 1 / 30 | Tăng đột biến từ nền 5 luồng (khởi động 10s không tính mẫu) lên 50 luồng trong 1 giây |
| `PERF-16` | 50 → 5 | 1 / 60 | Pha phục hồi ngay sau `PERF-15` trên cùng pool kết nối |
| `PERF-19` | 5 | 0 / 1800 | Hỗn hợp truy vấn đọc liên tục trong 30 phút (1.800 giây) |

---

## 4. Tệp nhật ký bằng chứng và công thức tính lại độc lập (`summarize.py`)

Mỗi lần thực thi sinh ra một thư mục riêng `test/reports/Run_<yyyyMMdd_HHmmss>/` (và bản sao tại `test/reports/latest/`) gồm:
1. `raw_samples_log.csv`: Toàn bộ mẫu đo thô (`test_id, phase, layer, sample_id, thread, start_utc, end_utc, elapsed_ms, success, start_point, end_point, error`).
2. `phase_runs.csv`: Thời điểm bắt đầu/kết thúc thực tế và cấu hình luồng của từng pha tải JDBC.
3. `case_runs.csv`: Thời gian thực tế toàn ca (gồm cả setup/cleanup) và trạng thái hoàn tất.
4. `fixture.txt`: Định danh phiên chạy, tên CSDL `_test`, số lượng bản ghi khách hàng thực tế và các mã dữ liệu thử.
5. `ket_qua_hieu_nang_recomputed.csv`, `ket_qua_hieu_nang_recomputed.md` và `phase_summary.csv`: Được tính toán lại hoàn toàn độc lập từ `raw_samples_log.csv` bằng lệnh `python test/summarize.py <thư_mục_chạy>`:
   - `P95` tính theo phương pháp *nearest-rank*: phần tử thứ $\lceil 0.95 \times n \rceil$ của dãy `elapsed_ms` tăng dần.
   - `Throughput` tầng GUI = `số mẫu / tổng thời gian các thao tác đo (giây)`.
   - `Throughput` tầng JDBC = `số mẫu / tổng thời gian cửa sổ pha tải (giây)`.
   - Các ca khám phá giới hạn chịu tải/ổn định (`PERF-12`, `PERF-13`, `PERF-15`, `PERF-19`) được gắn nhãn `REVIEW` để người kiểm thử đối chiếu số liệu suy giảm và khả năng phục hồi (`PERF-14`, `PERF-16`) trước khi kết luận trong báo cáo Word.
