# Bộ kiểm thử JUnit 5 — quản lý khách sạn

## Bộ này gồm gì?

- 68 unit test tự động, giữ nguyên UT-PHONG-01..09, UT-HD-01..20, UT-KH-01..15, UT-NCC-01..12, NV_TC01..12.
- 33 ca tích hợp **có người thao tác (assisted)**, giữ nguyên IT-DN-01..07, IT-TP-01..10, IT-HH-01..07, IT-TT-01..09 trong tài liệu gửi kèm.
- JUnit Platform Console 1.11.4 / Jupiter 5.11.4 đã kèm trong lib, không cần Maven/Gradle hoặc tải JUnit để chạy.
- Các assertion tích hợp truy vấn CSDL thật trước/sau; giao diện và thao tác bằng người dùng. Đây KHÔNG phải bộ tự động hóa toàn bộ GUI bằng Robot/AssertJ.
- Hướng dẫn quan sát được lấy từ chính 33 dòng trong tài liệu. Mỗi ca có `@DisplayName` giữ nguyên mã.

## 1. Cấu trúc thư mục kiểm thử thống nhất (`test\`)

Toàn bộ 3 tầng kiểm thử đã được gom chung vào thư mục `test\` của dự án:

```
d:\monhoc\ky 4\quanlynhanghi_khachsan\
    src\
    lib\
    test\
        unit\               # 68 Unit Test (JUnit 5)
        integration\        # 33 Kiểm thử tích hợp (JUnit 5 + CSDL thật)
        data\HotelPerf.java # 20 Kiểm thử hiệu năng (GUI EDT + JDBC)
        run_unit.ps1
        run_it.ps1
        run_perf.ps1
```

Mở PowerShell tại thư mục gốc dự án (`d:\monhoc\ky 4\quanlynhanghi_khachsan`). Kiểm tra:

```powershell
java -version
javac -version
```

Cần **JDK 21**, không chỉ JRE. Thư mục `lib` của dự án đã có sẵn JDBC SQL Server, `jfreechart`, `jcommon` và `junit-platform-console-standalone-1.11.4.jar`.

## 2. Chạy 68 unit test (không cần SQL Server)

```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_unit.ps1
```

Hoặc gọi trực tiếp từ `test\unit`:

```powershell
powershell -ExecutionPolicy Bypass -File .\test\unit\run-unit.ps1
```

Kết quả XML nằm ở `test\unit\reports`. Terminal hiển thị từng mã ca và thống kê.
Các ca nhiều dữ liệu vẫn là một phương thức @Test; có 68 phương thức, không gán số lượt dữ liệu thành số mã ca mới.

### Minh chứng unit test

Chụp terminal có tên lớp/mã ca và phần cuối `68 tests found`, `68 tests successful`, `0 tests failed`. Ghi kết quả thật của máy bạn, không dùng số liệu trong hướng dẫn thay cho lần chạy của bạn.

## 3. Chạy 33 ca tích hợp — TỰ ĐỘNG 100% (Mặc định)

Mặc định `run_it.ps1` chạy **tự động hoàn toàn trên giao diện Swing EDT + SQL Server thật** (tự khởi tạo CSDL test riêng `Quanlykhachsan_JUnit_AUTO_<timestamp>_TEST`, tự mở cửa sổ Swing, điền biểu mẫu, bấm nút, kiểm chứng hộp thoại + đối chiếu snapshot CSDL trước/sau và tự dọn CSDL tạm sau khi lưu báo cáo vào `test\integration\reports\latest`):

1. **Chạy tự động một mạch toàn bộ 33 ca tích hợp (`IT-DN-01..07`, `IT-TP-01..10`, `IT-HH-01..07`, `IT-TT-01..09`):**

```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1
```

2. **Chạy tự động 1 hoặc một vài ca cụ thể:**

```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -CaseId IT-TP-02
powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -CaseId IT-DN-07,IT-TP-10,IT-HH-06,IT-TT-08
```

3. **Tùy chọn kết nối SQL Server khác (hoặc giữ lại DB test trong SSMS bằng `-KeepDb`, hoặc chạy chế độ bấm tay cũ bằng `-Assisted`):**

```powershell
powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -Server "localhost:1433" -User "sa" -Password "11111111" -KeepDb
powershell -ExecutionPolicy Bypass -File .\test\run_it.ps1 -CaseId IT-TP-02 -Assisted
```

Dùng địa chỉ/cổng thực tế có thể kết nối, không mặc định IP ví dụ là đúng. Script hỏi mật khẩu ẩn; không lưu mật khẩu vào file.

### Trình tự mỗi ca

1. Script biên dịch nguồn và test.
2. Tạo **CSDL mới theo ca và thời gian chạy**, ví dụ `Quanlykhachsan_JUnit_IT_TP_02_20261202_170000_123_TEST`. Nếu đã tồn tại thì dừng, không xóa/ghi đè.
3. Tạo schema từ các lệnh CREATE TABLE và CREATE INDEX trong file SQL nguồn, rồi seed dữ liệu riêng cho ca. Không nhập dữ liệu mẫu người thật từ SQL gốc.
4. Tự mở ứng dụng đã build để trỏ đúng CSDL này. Chỉ thao tác trên cửa sổ vừa được script mở; không dùng ứng dụng đang chạy trước đó.
5. JUnit mở hộp thoại hướng dẫn. Chuyển qua cửa sổ ứng dụng để thực hiện. Có thể dùng Alt+Tab. Hộp thoại của JUnit và ứng dụng là hai tiến trình khác nhau.
6. Bấm tiếp tục **sau khi** đã thực hiện các bước. Với các ca đổi tồn kho, đổi trạng thái phòng, bộ test có bước chờ chuẩn bị riêng trước khi thay dữ liệu.
7. JUnit so sánh CSDL. Nếu sai: test FAIL. Nếu dữ liệu đúng: còn bước xác nhận quan sát GUI.
8. Chọn ĐẠT/KHÔNG ĐẠT/BỊ CHẶN cho quan sát giao diện, nhập ghi nhận thực tế và đường dẫn ảnh (nếu đã chụp). Ghi nhận phải có ít nhất 10 ký tự. Hộp thoại không tự chụp hay kiểm tra nội dung ảnh.
9. Kết quả và snapshot nằm trong `reports\<mã-ca>-<thời-gian>`. Script đóng tiến trình ứng dụng kiểm thử khi kết thúc.

**PASS tích hợp nghĩa là assertion CSDL đạt + người kiểm thử xác nhận phần GUI đạt. Không phải GUI đã được tự động kiểm tra.**
Nếu hủy/chưa đủ điều kiện, JUnit báo ABORTED (XML có thể ghi skipped). Phải ghi báo cáo là **bị chặn/chưa hoàn thành**, không tính vào số ca đạt. Chỉ nhìn mã thoát 0 của console là chưa đủ vì có thể toàn bộ test bị aborted.

### Tài khoản và fixture

- `it_admin` / `Test@2026`: ADMIN, dùng quản lý/thuê/trả/thống kê.
- `it_user` / `Test@2026`: ADMIN trong IT-DN-01, QUAN_LY trong IT-DN-06, LE_TAN ở các ca khác.
- Tạo tài khoản mới `it_new` / `Test@2026` trong IT-DN-05.
- Nhân viên: NV_IT01. Khách: KH_IT01, trừ IT-TP-01 phải thêm khách qua ứng dụng và dùng mã tự sinh.
- Phòng P_IT01: 300000/đêm; P_IT02: 400000/đêm; sức chứa 2.
- HH_IT01: giá 20000, tồn 10. HH_IT02: giá 15000, tồn 5.
- Các ca trả phòng/hàng hóa dùng phiếu PT90001, hóa đơn HD90001, ngày nhận cách ngày chạy 2 ngày.
- TT-02/TT-08 đã có dịch vụ 100000, phụ thu 20000, giảm giá 30000, cọc 200000; bạn thêm 2 HH_IT01 để tổng thanh toán 530000.
- TT-04 đã có lịch sử 60000 tiền hàng HH_IT02 và tồn HH_IT02 còn 1. Chỉ chọn thêm 2 HH_IT01.
- TT-08 có thêm hóa đơn chưa thanh toán và đã hủy, mỗi hóa đơn 999999, để phát hiện cộng nhầm doanh thu.
- D là ngày thực tế chạy, nhập theo định dạng giao diện; nên hoàn thành một ca trong cùng ngày. Đồng hồ máy Java và SQL Server cần cùng ngày.

### Một số ca có nhiều giai đoạn

- IT-HH-06: bạn chọn 5 HH_IT01, JUnit giảm tồn thật xuống 3 rồi bạn xác nhận thanh toán.
- IT-HH-07: chọn 2 hàng mỗi loại, JUnit giảm tồn HH_IT02 xuống 1 rồi xác nhận.
- IT-TP-09: bạn chọn phòng khi còn trống; JUnit đổi sang bảo trì trước khi bạn lưu.
- IT-TP-10: JUnit tạo trigger gây lỗi khi ghi chi tiết phiếu thuê.
- IT-TT-06: trigger gây lỗi khi hóa đơn chuyển đã thanh toán.
- IT-TT-07: trigger gây lỗi khi phiếu thuê chuyển đã trả.
- IT-TT-05: bạn phải thanh toán thật lần đầu với 2 HH_IT01, JUnit xác nhận baseline đã trả/tồn 8, rồi bạn thử thao tác lại.
- IT-TT-09: thanh toán thật lần đầu, sau đó chỉ xem/in/xuất lại hóa đơn; kiểm tra không phát sinh thêm thay đổi.

Trigger lỗi tên `dbo.JUNIT_InjectFailure` chỉ tạo trong DB test và được gỡ ở finally. Nếu tắt cưỡng bức Java, trigger có thể còn: DB đó được giữ nguyên để điều tra, không dùng làm DB nghiệp vụ. Lần chạy mới dùng DB mới.

## 4. Cấu trúc mã

| File/thư mục | Nội dung |
|---|---|
| `test/unit/data/PhongTest.java` | 9 ca UT-PHONG |
| `test/unit/data/HoaDonTest.java` | 20 ca UT-HD |
| `test/unit/data/KhachHangTest.java` | 15 ca UT-KH |
| `test/unit/data/NhaCungCapTest.java` | 12 ca UT-NCC |
| `test/unit/data/NhanVienTest.java` | 12 ca NV_TC |
| `test/unit/data/Fixtures.java` | Dữ liệu dùng chung cho unit test |
| `test/integration/it/HotelIntegrationTest.java` | 33 phương thức giữ nguyên mã IT |
| `test/integration/it/Assisted.java` | Các bước thao tác, assertion CSDL và ghi nhận quan sát |
| `test/integration/support/TestDb.java` | Kết nối JDBC, kiểm tra tên DB, snapshot |
| `test/integration/support/SetupDatabase.java` | Tạo CSDL mới và dữ liệu theo ca |
| `test/integration/support/schema.sql` | Schema và index từ SQL nguồn, không chứa USE/DROP DB gốc |
| `test/integration/support/cases.tsv` | Nội dung 33 ca do bạn gửi |
| `test/integration/build.ps1` | Build bản chạy kiểm thử Unit + Integration |

`build.ps1` KHÔNG sửa src gốc. Nó thay riêng lớp cấu hình `data.quanlynhanghi_khachsan` trong bản build bằng kết nối nhận biến môi trường JUNIT_*. Tất cả mã nghiệp vụ khác vẫn được biên dịch từ dự án của bạn. Do đó kết quả không kiểm tra IP/mật khẩu hard-code của lớp kết nối gốc; bộ này kiểm tra nghiệp vụ với JDBC trỏ DB test.

Không dùng constructor HoaDon có tự truy vấn nhân viên mặc định trong unit test; dùng constructor đủ 16 tham số để kiểm thử độc lập.

## 5. Những giới hạn và vấn đề cần ghi đúng trong báo cáo

- Không có test giả lập "đã đạt" bằng cách ghi thẳng trạng thái mong đợi rồi chỉ đọc lại. SQL setup chỉ chuẩn bị fixture; thao tác được kiểm thử phải đi qua ứng dụng thực tế.
- Phần GUI được người kiểm thử quan sát; các ca đăng nhập và hàng hóa tạm cần phần quan sát này vì dữ liệu tạm không hiện trong CSDL. Đọc `PHAM_VI_33_CA.md` để biết từng ca tự động kiểm tra phần nào.
- 68 unit test không chứng minh đã kiểm tra công thức tổng tiền hoặc bao phủ 100% mã nguồn.
- `schema.sql` đi theo file SQL được gửi, có thể khác CSDL đang dùng trên máy bạn. Mọi sai khác cần ghi rõ, không tự sửa schema để cho test xanh.
- Có sai lệch thấy từ nguồn: `KhachHang.themKhachHang()` chỉ INSERT HoTen, nhưng SQL nguồn định nghĩa `TenKhachHang NOT NULL` không default. IT-TP-01 và bước thêm khách IT-DN-04 có thể thất bại do sai lệch này. Đây là lỗi cần ghi nhận nếu tái hiện, không đổi kỳ vọng thành chấp nhận thất bại.
- IT-TP-01 dùng mã khách do GUI tự sinh; assertion đối chiếu với bản ghi khách mới thực sự. Không yêu cầu gõ mã KH_IT01 vào ô không cho sửa.
- Các ca expected không thay đổi CSDL có thể vẫn phát hiện thay đổi do ứng dụng tự cập nhật schema/migrate dữ liệu. Snapshot chỉ gồm bảng nghiệp vụ liên quan và tài khoản (không lưu mật khẩu).
- Không có SQL Server tại môi trường đã tạo bộ này: chưa xác nhận kết quả thực thi của 33 ca tích hợp hoặc script Windows. Xem VALIDATION.md.

## 6. Chụp minh chứng tích hợp

Mỗi ca nên có:

1. Giao diện trước/sau thao tác hoặc thông báo lỗi.
2. Truy vấn đối chiếu dữ liệu trong đúng DB ghi ở `reports/.../database.txt`.
3. Terminal JUnit có mã ca và kết quả.
4. Với rollback: ảnh thông báo lỗi và dữ liệu trước/sau không bị cập nhật dở dang.

Không cộng ca ABORTED vào PASS. Không dùng kết quả 68 unit thay cho 33 integration.

## 7. Dữ liệu sau kiểm thử

Mỗi lần chạy để lại DB test và báo cáo cho bạn chụp/đối chiếu. Bộ này không tự xóa DB. Sau khi đã lưu minh chứng, bạn có thể xóa đúng DB có tên trong database.txt qua SSMS. Không xóa DB gốc Quanlykhachsan.

JUnit được phân phối dưới EPL-2.0; bản jar kèm có LICENSE/NOTICE của dự án.
