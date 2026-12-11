# Kiểm tra đã thực hiện

Nguồn đối chiếu: quanlynhanghi_khachsan(1).rar và 33 ca trong Markdown đã dán (1)(3).md.

- Đã biên dịch toàn bộ các lớp Java của dự án cùng mã test/support bằng Eclipse ECJ 3.38.0, mức Java 21, trên OpenJDK 21. JDBC/chart libs lấy từ dự án gốc.
- Đã chạy JUnit Platform Console 1.11.4: 68 unit tests found, 68 started, 68 successful, 0 failed, 0 aborted.
- Đã kiểm tra khám phá ca tích hợp: đúng 33 phương thức. Khi không bật chế độ tích hợp, cả 33 ABORTED có lý do; 0 thành công. Đây chỉ là kiểm tra cơ chế chặn chạy sai môi trường, không phải chạy 33 nghiệp vụ.
- Chưa chạy các truy vấn setup/assertion trên SQL Server, chưa thao tác GUI Windows, chưa chạy script PowerShell trên Windows do không có các môi trường này ở đây.
- Dữ liệu kết quả thực tế trên máy bạn nằm trong reports sau khi chạy. Không sao chép số unit đạt ở đây sang kết quả tích hợp.
