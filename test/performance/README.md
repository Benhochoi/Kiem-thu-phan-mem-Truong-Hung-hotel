# Kiểm thử Hiệu năng (Performance Testing)

Tổ chức và phân loại đầy đủ các kịch bản đo lường hiệu năng giao diện Swing EDT và chịu tải CSDL SQL Server (liên kết trực tiếp với bộ thực thi hiện có tại `test/data/HotelPerf.java`, `test/run_perf.ps1` và báo cáo `test/reports/latest/`).

## Quy ước mã ca kiểm thử
- `PERF-RT-xx` (`PERF-01..07`): Thời gian phản hồi giao diện người dùng (GUI Response Time)
- `PERF-LD-xx` (`PERF-08..12`): Kiểm thử tải đồng thời bình thường & tải cao (Load & Concurrency)
- `PERF-ST-xx` (`PERF-13..18`): Kiểm thử quá tải, đột biến lưu lượng & phục hồi (Stress & Spike)
- `PERF-EN-xx` (`PERF-19..20`): Kiểm thử độ bền vận hành dài hạn (Endurance / Soak)

## Cấu trúc thư mục
- `response-time-gui/`: Kịch bản đo độ trễ thao tác trên Swing EDT (Đăng nhập `<= 2000 ms`, Tìm kiếm KH / Thuê phòng / Trả phòng `<= 3000 ms`).
- `load-concurrency/`: Kịch bản nhiều quầy lễ tân truy vấn và giao dịch đồng thời trên SQL Server.
- `stress-spike/`: Kịch bản cao điểm nhận/trả phòng hàng loạt (lễ, Tết, đoàn đông) và đo thời gian phục hồi sau nghẽn.
- `endurance-soak/`: Kịch bản chạy lặp dài hạn kiểm soát rò rỉ bộ nhớ JVM Heap, GDI Swing Window/Timer và JDBC Connection Pool.
- `baselines-sla/`: Hồ sơ ngưỡng cam kết NFR/SLA và mốc hiệu năng chuẩn qua từng phiên bản.
- `reports/`: Lưu trữ biểu đồ phân vị (`Avg`, `P95`, `Max`), thông lượng (`Throughput`) và tỷ lệ lỗi (`Error Rate`).
