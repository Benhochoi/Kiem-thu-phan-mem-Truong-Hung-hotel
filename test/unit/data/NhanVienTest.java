package data;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.Date;
@Tag("unit")
class NhanVienTest extends Fixtures {
 @Test @DisplayName("NV_TC01 | Chức vụ mặc định") void tc01() {
  assertEquals("Nhân viên phục vụ",v().getChucVu());
 }
 @Test @DisplayName("NV_TC02 | Constructor có chức vụ") void tc02() {
  assertEquals("Quản lý",v("Quản lý").getChucVu());
 }
 @Test @DisplayName("NV_TC03 | Getter chức vụ") void tc03() {
  assertEquals("Lễ tân",v("Lễ tân").getChucVu());
 }
 @Test @DisplayName("NV_TC04 | Chức vụ null") void tc04() {
  assertEquals("",v((String)null).getChucVu());
 }
 @Test @DisplayName("NV_TC05 | Getter HoTen") void tc05() {
  assertEquals("Lê Văn Nam",v().getHoTen());
 }
 @Test @DisplayName("NV_TC06 | Getter Email") void tc06() {
  assertEquals("nam@example.com",v().getEmail());
 }
 @Test @DisplayName("NV_TC07 | Getter NgaySinh") void tc07() {
  assertEquals(d("1995-06-15"),v().getNgaySinh());
 }
 @Test @DisplayName("NV_TC08 | Getter SoDienThoai") void tc08() {
  assertEquals("0923456789",v().getSoDienThoai());
 }
 @Test @DisplayName("NV_TC09 | Getter CanCuocCongDan") void tc09() {
  assertEquals("001195000001",v().getCanCuocCongDan());
 }
 @Test @DisplayName("NV_TC10 | Constructor null") void tc10() {
  var v=new NhanVien("NV001",null,null,null,null,null,8000000);assertNull(v.getHoTen());assertNull(v.getEmail());assertNull(v.getNgaySinh());assertNull(v.getSoDienThoai());assertNull(v.getCanCuocCongDan());assertEquals("Nhân viên phục vụ",v.getChucVu());
 }
 @Test @DisplayName("NV_TC11 | Kế thừa") void tc11() {
  Nguoi person=assertInstanceOf(Nguoi.class,v());assertEquals("Lê Văn Nam",person.getHoTen());
 }
 @Test @DisplayName("NV_TC12 | Thông tin sau khởi tạo") void tc12() {
  var v=v("Kế toán");assertEquals("Lê Văn Nam",v.getHoTen());assertEquals("nam@example.com",v.getEmail());assertEquals(d("1995-06-15"),v.getNgaySinh());assertEquals("0923456789",v.getSoDienThoai());assertEquals("001195000001",v.getCanCuocCongDan());assertEquals("Kế toán",v.getChucVu());
 }
}
