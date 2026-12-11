# Hướng dẫn sử dụng & chỉnh sửa Bộ Kiểm Thử Hiệu Năng Nâng Cấp (`test/`)

Bộ kiểm thử đã được nâng cấp theo đúng kiến trúc của `Hotel_Performance_Upgrade` và hiệu chỉnh tương thích 100% với mã nguồn hiện tại của dự án (`package data.GUI`, mật khẩu băm `BCrypt`, bảng `KhachHangGUI` kế thừa `BaseTableGUI`, và 3 hộp thoại `CustomDialog` / `BookingSuccessDialog` / `CheckoutConfirmDialog`).

- **Tầng `GUI` (`PERF-01..07`, `17`, `18`, `20`):** Mở cửa sổ Swing thật trên màn hình, điền dữ liệu, kích hoạt nút bấm thật trên `EDT` và đo tới khi giao diện đích hiển thị/vẽ xong.
- **Tầng `JDBC` (`PERF-08..16`, `19`):** Tạo tải đa luồng bằng **Java Multi-threaded JDBC Harness** (trong báo cáo Word ghi đúng tên công cụ này, **không ghi Apache JMeter**).
- **An toàn dữ liệu tuyệt đối:** Luôn chạy trên CSDL bản sao `Quanlykhachsan_test`, không đụng vào CSDL gốc `Quanlykhachsan`.

---

## 1. Các lệnh chạy (Mở PowerShell tại `d:\monhoc\ky 4\quanlynhanghi_khachsan`)

> **Lưu ý khi chạy các ca GUI:** Vì cửa sổ Swing thật sẽ tự bật lên, tự nhập liệu và tự bấm nút trên màn hình, bạn **không dùng chuột/bàn phím bấm vào cửa sổ khách sạn** trong lúc đang đo.

### A. Chạy thử trước một vài ca GUI hoặc JDBC
```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -Cases PERF-01,PERF-02,PERF-03,PERF-04
```
Chạy thử ca thuê phòng, trả phòng và thanh toán trên giao diện thật:
```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -Cases PERF-05,PERF-06,PERF-07
```
*(Lưu ý: `PERF-13` tự chạy nối tiếp sinh luôn `PERF-14`; `PERF-15` tự chạy nối tiếp sinh luôn `PERF-16`. Khi chạy lẻ chỉ cần truyền `PERF-13` hoặc `PERF-15`).*

### B. Chạy nhanh toàn bộ 20 ca (giữ đủ 100% mẫu GUI, rút gọn thời gian chờ JDBC để kiểm tra kịch bản)
```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -Quick -ResetDb
```

### C. Chạy ĐẦY ĐỦ 100% thời lượng chuẩn báo cáo Word (dùng để lấy số liệu nộp bài, gồm `PERF-19` 30 phút)
```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_perf.ps1 -ResetDb -Screenshots
```
- Cờ `-ResetDb`: Tự động sao chép lại snapshot sạch từ `Quanlykhachsan` sang `Quanlykhachsan_test` trước khi chạy (chỉ mất ~0.1 giây).
- Cờ `-Screenshots`: Tự chụp ảnh màn hình mẫu đầu tiên của các ca GUI vào thư mục `screenshots/` làm minh chứng.

### D. Tính lại bảng tổng hợp độc lập từ log thô bằng Python
```powershell
python .\test\summarize.py .\test\reports\latest
```

---

## 2. Vị trí các file kết quả & bằng chứng để nộp kèm báo cáo

Sau mỗi lần chạy, toàn bộ bằng chứng nằm tại `test\reports\Run_<thời_gian>\` và được copy sẵn ra **`test\reports\latest\`**:
- `raw_samples_log.csv`: Nhật ký từng mẫu đo đến từng mili-giây (`start_utc`, `end_utc`, `thread`, `elapsed_ms`, `start_point`, `end_point`) — bằng chứng xác thực cách tạo tải và đo thời gian.
- `phase_runs.csv` & `phase_summary.csv`: Chi tiết thời gian và thông lượng từng bậc tải (`5 → 10 → 20 → 50` luồng, pha đột biến và pha phục hồi).
- `case_runs.csv` & `fixture.txt`: Trạng thái hoàn tất từng ca và thông tin dữ liệu thử nghiệm.
- `ket_qua_hieu_nang_recomputed.md` & `ket_qua_hieu_nang_recomputed.csv`: Bảng kết quả tổng hợp tính trực tiếp từ `raw_samples_log.csv` để đưa vào Mục 3.2.5 của báo cáo Word.

---

## 3. Cách chỉnh sửa cấu hình khi cần

Mở [HotelPerf.java](file:///d:/monhoc/ky%204/quanlynhanghi_khachsan/test/data/HotelPerf.java) (ngay phần **1. VÙNG CẤU HÌNH DỄ CHỈNH SỬA** ở đầu file, dòng 33–57):
- Chỉnh số mẫu đo: `SAMPLES_RESPONSE = 30`, `SAMPLES_SEARCH_STABILITY = 100`, `PAIRS_LOGIN_LOGOUT = 50`, `PAIRS_RENT_CHECKOUT = 50`, `MIN_CUSTOMERS = 1000`.
- Chỉnh số luồng JDBC: `THREADS_NORMAL = 5`, `THREADS_HIGH = 10`, `THREADS_MAX = 50`, `STRESS_STEPS = {5, 10, 20, 50}`.
- Chỉnh thông tin kết nối SQL / tài khoản ADMIN khi chạy lệnh qua tham số của [run_perf.ps1](file:///d:/monhoc/ky%204/quanlynhanghi_khachsan/test/run_perf.ps1): `-DbHost`, `-DbPort`, `-TestDb`, `-DbUser`, `-DbPassword`, `-AppUser`, `-AppPassword`.
