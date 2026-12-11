package data;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.Date;
@Tag("unit")
class NhaCungCapTest extends Fixtures {
 @Test @DisplayName("UT-NCC-01 | Constructor") void tc01() {
  var n=n();assertNotNull(n);assertEquals("NCC001",n.getMaNhaCungCap());assertEquals("Công ty Minh An",n.getTenNCC());assertEquals("Hà Nội",n.getDiaChi());
 }
 @Test @DisplayName("UT-NCC-02 | Getter MaNhaCungCap") void tc02() {
  assertEquals("NCC001",n().getMaNhaCungCap());
 }
 @Test @DisplayName("UT-NCC-03 | Getter TenNCC") void tc03() {
  assertEquals("Công ty Minh An",n().getTenNCC());
 }
 @Test @DisplayName("UT-NCC-04 | Getter DiaChi") void tc04() {
  assertEquals("Hà Nội",n().getDiaChi());
 }
 @Test @DisplayName("UT-NCC-05 | Getter HoTen") void tc05() {
  assertEquals("Trần Minh",n().getHoTen());
 }
 @Test @DisplayName("UT-NCC-06 | Getter Email") void tc06() {
  assertEquals("minh@example.com",n().getEmail());
 }
 @Test @DisplayName("UT-NCC-07 | Getter NgaySinh") void tc07() {
  assertEquals(d("1985-05-10"),n().getNgaySinh());
 }
 @Test @DisplayName("UT-NCC-08 | Getter SoDienThoai") void tc08() {
  assertEquals("0912345678",n().getSoDienThoai());
 }
 @Test @DisplayName("UT-NCC-09 | CCCD mặc định") void tc09() {
  assertNull(n().getCanCuocCongDan());
 }
 @Test @DisplayName("UT-NCC-10 | Constructor null") void tc10() {
  var n=new NhaCungCap(null,null,null,null,null,null,null);assertNotNull(n);assertNull(n.getMaNhaCungCap());assertNull(n.getTenNCC());assertNull(n.getDiaChi());assertNull(n.getHoTen());assertNull(n.getEmail());assertNull(n.getNgaySinh());assertNull(n.getSoDienThoai());assertNull(n.getCanCuocCongDan());
 }
 @Test @DisplayName("UT-NCC-11 | Kế thừa") void tc11() {
  Nguoi person=assertInstanceOf(Nguoi.class,n());assertEquals("Trần Minh",person.getHoTen());
 }
 @Test @DisplayName("UT-NCC-12 | Toàn bộ thông tin") void tc12() {
  var n=n();assertEquals("NCC001",n.getMaNhaCungCap());assertEquals("Công ty Minh An",n.getTenNCC());assertEquals("Hà Nội",n.getDiaChi());assertEquals("Trần Minh",n.getHoTen());assertEquals("minh@example.com",n.getEmail());assertEquals(d("1985-05-10"),n.getNgaySinh());assertEquals("0912345678",n.getSoDienThoai());assertNull(n.getCanCuocCongDan());
 }
}
