# Phạm vi 33 ca tích hợp có người thao tác

Tất cả ca yêu cầu quan sát GUI và ghi nhận thủ công; không coi chúng là tự động hoàn toàn.

| Mã | Assertion CSDL tự động | Phần cần thao tác/quan sát |
|---|---|---|
| IT-DN-01 | Vai trò ADMIN của tài khoản | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-DN-02 | Dữ liệu nghiệp vụ không đổi | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-DN-03 | Dữ liệu nghiệp vụ không đổi | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-DN-04 | Thêm đúng một khách; phòng và tài khoản không đổi | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-DN-05 | Một tài khoản mới đúng vai trò | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-DN-06 | Vai trò mới LE_TAN | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-DN-07 | Dữ liệu nghiệp vụ không đổi sau khôi phục | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-01 | Khách mới liên kết đúng phiếu, chi tiết, phòng, hóa đơn | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-02 | Một phiếu/chi tiết/hóa đơn; giá, tiền phòng và trạng thái | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-03 | Phiếu DA_DAT, ngày đặt, chưa có hóa đơn, phòng trống | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-04 | Phiếu nhận phòng, hóa đơn tạm, trạng thái phòng | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-05 | Không thay đổi dữ liệu | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-06 | Không thay đổi dữ liệu | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-07 | Lịch mới sát biên, lịch cũ giữ nguyên | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-08 | Hai phòng, hai chi tiết, một hóa đơn, tiền phòng 1400000 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-09 | Dữ liệu không đổi sau khi fixture đổi bảo trì | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TP-10 | Rollback sau trigger lỗi: dữ liệu như baseline | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-01 | DB không đổi trước thanh toán, tồn 10 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-02 | DB không đổi, tồn 10 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-03 | DB không đổi, tồn 10 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-04 | Tồn 8, tiền hàng 40000, thanh toán và trả phòng đồng bộ | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-05 | Tất cả dữ liệu không đổi | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-06 | Rollback, tồn giữ ở 3 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-HH-07 | Rollback cả hai hàng, tồn 10 và 1 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-01 | Trạng thái trả/thanh toán/phòng; tiền 600000 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-02 | Từng khoản tiền, tổng 530000, tồn 8 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-03 | Cả hai phòng trống, tiền phòng 1400000 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-04 | Tiền hàng 100000, tồn hàng cũ không trừ lại | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-05 | DB và doanh thu không đổi sau thử thanh toán lại | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-06 | Rollback sau lỗi cập nhật hóa đơn | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-07 | Rollback sau lỗi cập nhật phiếu | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-08 | Tổng tiền 530000, doanh thu DB tăng đúng, tồn 8 | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
| IT-TT-09 | DB không đổi khi xem/in lại; trạng thái đã thanh toán | Thực hiện các bước và đối chiếu giao diện theo cases.tsv; ghi nhận thực tế, không tự động xác minh ảnh. |
