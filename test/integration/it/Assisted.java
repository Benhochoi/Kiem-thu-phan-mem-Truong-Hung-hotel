package it;
import support.TestDb;
import data.Phong;
import org.junit.jupiter.api.Assumptions;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import java.awt.GraphicsEnvironment;
import java.time.LocalDate;
final class Assisted {
 static final String BILL="HD90001";
 static void prompt(String title,String text){
  JTextArea a=new JTextArea(text,24,95);a.setEditable(false);a.setLineWrap(true);a.setWrapStyleWord(true);a.setCaretPosition(0);
  int result=JOptionPane.showOptionDialog(null,new JScrollPane(a),title,JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE,null,new String[]{"Đã thực hiện, tiếp tục","Bị chặn / hủy"},"Đã thực hiện, tiếp tục");
  Assumptions.assumeTrue(result==0,"BLOCKED: người kiểm thử chưa hoàn thành bước thao tác");
 }
 static void observe(String expected,Path evidence)throws Exception{
  JTextArea a=new JTextArea("QUAN SÁT THỦ CÔNG (không phải assertion giao diện tự động):\n"+expected+"\n\nChọn ĐẠT chỉ khi đã trực tiếp kiểm tra đầy đủ giao diện. Nếu chưa thực hiện, chọn BỊ CHẶN.",18,95);a.setEditable(false);a.setLineWrap(true);a.setWrapStyleWord(true);
  int r=JOptionPane.showOptionDialog(null,new JScrollPane(a),"Kết quả quan sát giao diện",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,new String[]{"ĐẠT qua quan sát","KHÔNG ĐẠT","BỊ CHẶN"},"BỊ CHẶN");
  String note=JOptionPane.showInputDialog(null,"Ghi hiện tượng thực tế và đường dẫn ảnh minh chứng (không nhập mật khẩu):");
  Files.writeString(evidence,"UI observation: "+r+"\n"+String.valueOf(note));
  Assumptions.assumeTrue(r==0||r==1,"BLOCKED: chưa đánh giá giao diện");
  assertEquals(0,r,"Quan sát giao diện không đạt; xem evidence");
  Assumptions.assumeTrue(note!=null&&note.trim().length()>=10,"BLOCKED: thiếu ghi nhận quan sát (ít nhất 10 ký tự)");
 }
 static void eq(double x,double y){assertEquals(x,y,0.001);}
 static double count(String table)throws Exception{return TestDb.num("SELECT COUNT(*) FROM dbo."+table);}
 static void stock(String code,int value)throws Exception{eq(value,TestDb.num("SELECT SoLuong FROM dbo.HangHoa WHERE MaHangHoa=?",code));}
 static Map<String,String> bill()throws Exception{var rs=TestDb.rows("SELECT * FROM dbo.HoaDon WHERE MaHoaDon=?",BILL);assertEquals(1,rs.size());return rs.get(0);}
 static void paid()throws Exception{
  var b=bill();assertEquals("DA_THANH_TOAN",b.get("TrangThaiThanhToan"));assertEquals(LocalDate.now().toString(),b.get("NgayTraPhong"));
  assertEquals("DA_TRA",TestDb.scalar("SELECT TrangThai FROM dbo.PhieuThue WHERE MaPhieuThue='PT90001'"));
  var rooms=TestDb.rows("SELECT p.TinhTrang FROM dbo.Phong p JOIN dbo.ChiTietPhieuThue ct ON p.MaPhong=ct.MaPhong WHERE ct.MaPhieuThue='PT90001'");assertFalse(rooms.isEmpty());for(var r:rooms)assertTrue(Phong.isTrong(r.get("TinhTrang")),r.toString());
  eq(1,TestDb.num("SELECT COUNT(*) FROM dbo.HoaDon WHERE MaPhieuThue='PT90001'"));
 }
 static void same(Map<String,List<Map<String,String>>> before,Map<String,List<Map<String,String>>> after){assertEquals(before,after,"Dữ liệu nghiệp vụ thay đổi ngoài mong đợi");}
 static double revenue()throws Exception{return TestDb.num("SELECT COALESCE(SUM(TongTien),0) FROM dbo.HoaDon WHERE TrangThaiThanhToan='DA_THANH_TOAN' AND NgayTraPhong=CAST(GETDATE() AS date)");}
 static void trigger(String id)throws Exception{
  String table,condition;
  if(id.equals("IT-TP-10")){table="ChiTietPhieuThue";condition="1=1";}
  else if(id.equals("IT-TT-06")){table="HoaDon";condition="TrangThaiThanhToan='DA_THANH_TOAN'";}
  else if(id.equals("IT-TT-07")){table="PhieuThue";condition="TrangThai='DA_TRA'";}
  else return;
  TestDb.sql("CREATE TRIGGER dbo.JUNIT_InjectFailure ON dbo."+table+" AFTER INSERT, UPDATE AS BEGIN SET NOCOUNT ON; IF EXISTS(SELECT 1 FROM inserted WHERE "+condition+") THROW 51001, 'JUNIT controlled failure', 1; END");
 }
 static void rental(String state,int rooms,int invoices,double roomMoney,Map<String,List<Map<String,String>>> before)throws Exception{
  var old=new HashSet<String>();for(var r:before.get("PhieuThue"))old.add(r.get("MaPhieuThue"));
  var fresh=TestDb.rows("SELECT * FROM dbo.PhieuThue").stream().filter(r->!old.contains(r.get("MaPhieuThue"))).toList();assertEquals(1,fresh.size(),"Phải tạo đúng một phiếu mới");
  var r=fresh.get(0);String key=r.get("MaPhieuThue");String customer=TestDb.scalar("SELECT MaKhachHang FROM dbo.KhachHang");assertEquals(customer,r.get("MaKhachHang"));assertEquals("NV_IT01",r.get("MaNhanVien"));assertEquals(state,r.get("TrangThai"));eq(2,Double.parseDouble(r.get("SoNguoi")));eq(0,Double.parseDouble(r.get("TienCoc")));
  var ds=TestDb.rows("SELECT * FROM dbo.ChiTietPhieuThue WHERE MaPhieuThue=?",key);assertEquals(rooms,ds.size());
  var ids=new HashSet<String>();for(var row:ds){ids.add(row.get("MaPhong"));eq(row.get("MaPhong").equals("P_IT01")?300000:400000,Double.parseDouble(row.get("DonGiaPhongTaiThoiDiem")));}
  assertEquals(rooms==1?Set.of("P_IT01"):Set.of("P_IT01","P_IT02"),ids);
  var hs=TestDb.rows("SELECT * FROM dbo.HoaDon WHERE MaPhieuThue=?",key);assertEquals(invoices,hs.size());
  if(invoices==1){var h=hs.get(0);assertEquals("CHUA_THANH_TOAN",h.get("TrangThaiThanhToan"));assertEquals(customer,h.get("MaKhachHang"));eq(roomMoney,Double.parseDouble(h.get("TienPhong")));}
  for(String p:ids){String tt=TestDb.scalar("SELECT TinhTrang FROM dbo.Phong WHERE MaPhong=?",p);assertTrue(state.equals("DA_DAT")?Phong.isTrong(tt):Phong.isDangThue(tt));}
 }
 static void run(String id)throws Exception{
  Assumptions.assumeTrue("true".equals(System.getProperty("it.enabled")),"BLOCKED: chạy bằng run-it.ps1");
  Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),"BLOCKED: cần desktop Swing");
  String[] plan=Files.readAllLines(Path.of("support/cases.tsv")).stream().map(s->s.split("\t",-1)).filter(a->a[0].equals(id)).findFirst().orElseThrow();
  Path out=Path.of(System.getProperty("it.evidence","reports/integration"));Files.createDirectories(out);
  String details=String.join("\n\n",plan).replace("\\n","\n");
  prompt(id+" — đọc ca và chuẩn bị",details+"\n\nDB: "+TestDb.name()+"\nTài khoản: it_admin hoặc it_user / Test@2026.\nChưa thực hiện bước làm thay đổi dữ liệu. DB đã có fixture tương ứng.\nĐơn vị dữ liệu: KH_IT01, NV_IT01, P_IT01/P_IT02, HH_IT01/HH_IT02.\nCác ca trả phòng dùng PT90001 và HD90001. Không chạy thao tác khác ngoài ca đang xét.");
  if(id.equals("IT-HH-06")){
   prompt(id,"Trên ứng dụng: chọn HD90001, thêm 5 HH_IT01 nhưng CHƯA thanh toán. Bấm tiếp tục để bộ test giảm tồn thật xuống 3.");TestDb.sql("UPDATE dbo.HangHoa SET SoLuong=3 WHERE MaHangHoa='HH_IT01'");
  }else if(id.equals("IT-HH-07")){
   prompt(id,"Chọn HD90001, thêm 2 HH_IT01 và 2 HH_IT02, CHƯA thanh toán. Tiếp tục để bộ test giảm tồn HH_IT02 xuống 1.");TestDb.sql("UPDATE dbo.HangHoa SET SoLuong=1 WHERE MaHangHoa='HH_IT02'");
  }else if(id.equals("IT-TP-09")){
   prompt(id,"Mở thuê phòng, chọn P_IT01 khi còn trống, điền KH_IT01/NV_IT01, D đến D+2, 2 người; CHƯA lưu. Tiếp tục để bộ test đổi phòng sang bảo trì.");TestDb.sql("UPDATE dbo.Phong SET TinhTrang='BAO_TRI' WHERE MaPhong='P_IT01'");
  }else if(id.equals("IT-TT-05")||id.equals("IT-TT-09")){
   prompt(id,"Trước khi lấy baseline: chọn HD90001, thêm 2 HH_IT01 và thanh toán thành công lần thứ nhất. Giữ cửa sổ cũ nếu thử xử lý lặp. Với TT-09 chưa thực hiện thêm thao tác xuất lại. Bấm tiếp tục sau lần thanh toán đầu.");paid();stock("HH_IT01",8);
  }
  var before=TestDb.snapshot();double rev0=revenue();Files.writeString(out.resolve(id+"-before.txt"),before.toString());
  try{
   trigger(id);
   String action=plan[4].replace("\\n","\n");
   if(id.equals("IT-HH-06")||id.equals("IT-HH-07"))action="Tồn kho đã được thay đổi bởi bộ test. Chỉ nhấn xác nhận thanh toán với danh sách hàng đã chọn; quan sát lỗi.";
   if(id.equals("IT-TP-09"))action="Phòng đã chuyển bảo trì. Nhấn lưu lượt thuê trên cửa sổ đang giữ lựa chọn cũ.";
   if(id.equals("IT-TT-05"))action="Chỉ thử thanh toán LẠI hóa đơn vừa trả (danh sách mới và cửa sổ cũ). Không tạo phiếu khác.";
   if(id.equals("IT-TT-09"))action="Mở lại/in/xuất hóa đơn HD90001 đã thanh toán. Đối chiếu khách, phòng và mọi khoản tiền; không thanh toán thêm.";
   if(id.equals("IT-TT-08"))action="Thống kê ban đầu R0="+rev0+". Đăng nhập ADMIN; chọn HD90001, thêm 2 HH_IT01, thanh toán. Mở lại thống kê ngày hôm nay.";
   if(id.equals("IT-TP-01"))action+="\nGUI tự sinh mã khách mới: ghi lại mã đó và dùng chính mã vừa tạo để thuê P_IT01, D đến D+2, 2 người, cọc 0, không dịch vụ. JUnit sẽ đối chiếu mã khách thực tế vừa được thêm.";
   if(id.equals("IT-DN-05"))action+="\nTài khoản mới: it_new / Test@2026, LE_TAN, NV_IT01.";
   if(id.equals("IT-DN-06"))action+="\nĐổi vai trò của it_user từ QUAN_LY sang LE_TAN.";
   if(id.equals("IT-TT-02")||id.equals("IT-TT-04"))action+="\nCác khoản tiền/tiền cọc hoặc lịch sử hàng đã được seed. Chỉ thêm 2 HH_IT01 trước thanh toán.";
   prompt(id+" — thực hiện trên ứng dụng",action+"\n\nNếu gặp lỗi chưa đúng mong đợi, vẫn tiếp tục để JUnit kiểm tra; không sửa dữ liệu bằng SQL cho khớp đáp án.\nVới DN-07 hãy khôi phục kết nối và thử lại trước khi tiếp tục.");
   var after=TestDb.snapshot();Files.writeString(out.resolve(id+"-after.txt"),after.toString());
   switch(id){
    case "IT-DN-01" -> assertEquals("ADMIN",TestDb.scalar("SELECT role FROM dbo.TaiKhoan WHERE username='it_user'"));
    case "IT-DN-02","IT-DN-03","IT-DN-07" -> same(before,after);
    case "IT-DN-04" -> {eq(before.get("KhachHang").size()+1,count("KhachHang"));assertEquals(before.get("Phong"),after.get("Phong"));assertEquals(before.get("TaiKhoan"),after.get("TaiKhoan"));}
    case "IT-DN-05" -> {eq(1,TestDb.num("SELECT COUNT(*) FROM dbo.TaiKhoan WHERE username='it_new'"));assertEquals("LE_TAN",TestDb.scalar("SELECT role FROM dbo.TaiKhoan WHERE username='it_new'"));}
    case "IT-DN-06" -> assertEquals("LE_TAN",TestDb.scalar("SELECT role FROM dbo.TaiKhoan WHERE username='it_user'"));
    case "IT-TP-01" -> {eq(1,count("KhachHang"));rental("DANG_THUE",1,1,600000,before);}
    case "IT-TP-02" -> rental("DANG_THUE",1,1,600000,before);
    case "IT-TP-03" -> {rental("DA_DAT",1,0,0,before);assertEquals(LocalDate.now().plusDays(3).toString(),TestDb.scalar("SELECT NgayNhanPhong FROM dbo.PhieuThue"));assertEquals(LocalDate.now().plusDays(5).toString(),TestDb.scalar("SELECT NgayTraDuKien FROM dbo.PhieuThue"));}
    case "IT-TP-04" -> {assertEquals("DANG_THUE",TestDb.scalar("SELECT TrangThai FROM dbo.PhieuThue WHERE MaPhieuThue='PT90001'"));assertTrue(Phong.isDangThue(TestDb.scalar("SELECT TinhTrang FROM dbo.Phong WHERE MaPhong='P_IT01'")));eq(1,count("HoaDon"));assertEquals("PT90001",TestDb.scalar("SELECT MaPhieuThue FROM dbo.HoaDon"));assertEquals("CHUA_THANH_TOAN",TestDb.scalar("SELECT TrangThaiThanhToan FROM dbo.HoaDon"));}
    case "IT-TP-05","IT-TP-06","IT-TP-09","IT-TP-10" -> same(before,after);
    case "IT-TP-07" -> {rental("DA_DAT",1,0,0,before);var old=before.get("PhieuThue").get(0);assertEquals(old,TestDb.rows("SELECT * FROM dbo.PhieuThue WHERE MaPhieuThue='PT90001'").get(0));var n=TestDb.rows("SELECT * FROM dbo.PhieuThue WHERE MaPhieuThue<>'PT90001'").get(0);assertEquals(LocalDate.now().plusDays(5).toString(),n.get("NgayNhanPhong"));assertEquals(LocalDate.now().plusDays(7).toString(),n.get("NgayTraDuKien"));}
    case "IT-TP-08" -> rental("DANG_THUE",2,1,1400000,before);
    case "IT-HH-01","IT-HH-02","IT-HH-03","IT-HH-05" -> {same(before,after);stock("HH_IT01",10);}
    case "IT-HH-04" -> {paid();stock("HH_IT01",8);eq(40000,Double.parseDouble(bill().get("TienHangHoa")));}
    case "IT-HH-06" -> {same(before,after);stock("HH_IT01",3);}
    case "IT-HH-07" -> {same(before,after);stock("HH_IT01",10);stock("HH_IT02",1);}
    case "IT-TT-01" -> {paid();stock("HH_IT01",10);eq(600000,Double.parseDouble(bill().get("TongTien")));}
    case "IT-TT-02","IT-TT-08" -> {paid();var h=bill();String[] cols={"TienPhong","TienDichVu","TienHangHoa","PhuThu","GiamGia","TienCoc","TongTien"};double[] expected={600000,100000,40000,20000,30000,200000,530000};for(int i=0;i<cols.length;i++)eq(expected[i],Double.parseDouble(h.get(cols[i])));stock("HH_IT01",8);eq(rev0+530000,revenue());}
    case "IT-TT-03" -> {paid();eq(2,count("ChiTietPhieuThue"));eq(1400000,Double.parseDouble(bill().get("TienPhong")));}
    case "IT-TT-04" -> {paid();eq(100000,Double.parseDouble(bill().get("TienHangHoa")));stock("HH_IT01",8);stock("HH_IT02",1);}
    case "IT-TT-05","IT-TT-09" -> {same(before,after);paid();stock("HH_IT01",8);eq(rev0,revenue());}
    case "IT-TT-06","IT-TT-07" -> same(before,after);
    default -> fail("Mã chưa có assertion: "+id);
   }
   observe(plan[5].replace("\\n","\n"),out.resolve(id+"-ui-observation.txt"));
  }finally{
   try{Files.writeString(out.resolve(id+"-final.txt"),TestDb.snapshot().toString());}finally{TestDb.sql("DROP TRIGGER IF EXISTS dbo.JUNIT_InjectFailure");}
  }
 }
}
