package data;
import java.sql.Date;
class Fixtures {
 static Date d(String s){return Date.valueOf(s);}
 static Phong p(){return new Phong("P101","Phòng 101","Đơn","TRONG",300000,2);}
 static HoaDon h(String s){return new HoaDon("HD001","PT001","KH001","P101","NV001",d("2026-12-01"),d("2026-12-03"),600000,100000,50000,20000,30000,200000,540000,"Tiền mặt",s);}
 static KhachHang k(){return new KhachHang("KH001","Nguyễn Văn An","an@example.com",d("2000-01-01"),"0901234567","001200000001");}
 static NhaCungCap n(){return new NhaCungCap("NCC001","Công ty Minh An","Trần Minh","minh@example.com","Hà Nội",d("1985-05-10"),"0912345678");}
 static NhanVien v(){return new NhanVien("NV001","Lê Văn Nam","nam@example.com",d("1995-06-15"),"0923456789","001195000001",8000000);}
 static NhanVien v(String s){return new NhanVien("NV001","Lê Văn Nam","nam@example.com",d("1995-06-15"),"0923456789","001195000001",8000000,s);}
}
