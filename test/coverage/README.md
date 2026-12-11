# Kiểm thử Bao phủ (Test & Code Coverage)

Đo lường và kiểm soát mức độ bao phủ toàn diện trên cả hai chiều: **Bao phủ mã nguồn hộp trắng (Code Coverage)** và **Bao phủ yêu cầu / luồng trạng thái nghiệp vụ hộp đen (Requirement & Business Coverage)**.

## Quy ước mã chỉ số & tài liệu
- `COV-LINE-xx`: Đo bao phủ dòng lệnh / câu lệnh (Statement / Line Coverage)
- `COV-BRCH-xx`: Đo bao phủ nhánh quyết định (Branch / Decision Coverage)
- `COV-MTHD-xx`: Đo bao phủ phương thức & lớp (Method / Class Coverage)
- `COV-REQ-xx`: Đối chiếu bao phủ yêu cầu phần mềm (`FR`, `BR`, `DR`, `NFR`)
- `COV-STAT-xx`: Bao phủ chuyển đổi trạng thái nghiệp vụ khách sạn

## Cấu trúc thư mục
- `code-coverage/`: Cấu hình và dữ liệu phân tích độ bao phủ mã nguồn (ví dụ qua JaCoCo Agent khi chạy Unit + Integration + System Test)
  - `statement-line/`: Thống kê tỷ lệ dòng lệnh đã được thực thi trong `src/data/` và `src/data/GUI/`.
  - `branch-decision/`: Đánh giá độ phủ các nhánh rẽ điều kiện trọng yếu (kiểm tra trùng lịch đặt phòng, ràng buộc tồn kho hàng hóa, công thức tính tổng tiền hóa đơn, kiểm tra quyền vai trò).
  - `method-class/`: Theo dõi các lớp và phương thức chưa có ca kiểm thử chạm tới (dead code / untested methods).
- `requirement-coverage/`: Ma trận truy vết yêu cầu (RTM) đảm bảo 100% yêu cầu chức năng & quy tắc nghiệp vụ đều gắn với ít nhất một ca kiểm thử.
- `state-transition-coverage/`: Kiểm soát độ phủ toàn bộ sơ đồ chuyển trạng thái của 3 thực thể cốt lõi:
  - `Phong`: `TRONG` <-> `DA_DAT` <-> `DANG_THUE` <-> `DANG_DON` / `BAO_TRI`
  - `PhieuThue`: `DA_DAT` -> `DANG_THUE` -> `DA_TRA` / `DA_HUY`
  - `HoaDon`: `CHUA_THANH_TOAN` -> `DA_THANH_TOAN` / `DA_HUY`
- `quality-gates/`: Ngưỡng tiêu chuẩn nghiệm thu độ bao phủ tối thiểu cho từng phân hệ.
- `reports/`: Báo cáo tổng hợp độ bao phủ (HTML/XML/CSV) qua từng chu kỳ kiểm thử.
