package data;


public abstract class Nguoi {
    // Các thuộc tính chung được chuyển lên lớp cha
    protected String hoTen;
    protected String email;
    protected java.sql.Date ngaySinh;
    protected String soDienThoai;
    protected String canCuocCongDan;


    // Constructor không tham số
    public Nguoi() {}


    // Constructor đầy đủ tham số để các lớp con gọi lại
    public Nguoi(String hoTen, String email, java.sql.Date ngaySinh, String soDienThoai, String canCuocCongDan) {
        this.hoTen = hoTen;
        this.email = email;
        this.ngaySinh = ngaySinh;
        this.soDienThoai = soDienThoai;
        this.canCuocCongDan = canCuocCongDan;
    }


    // Các hàm Getter và Setter chung cho cả 3 lớp
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }


    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }


    public java.sql.Date getNgaySinh() { return ngaySinh; }
    public void setNgaySinh(java.sql.Date ngaySinh) { this.ngaySinh = ngaySinh; }


    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }


    public String getCanCuocCongDan() { return canCuocCongDan; }
    public void setCanCuocCongDan(String canCuocCongDan) { this.canCuocCongDan = canCuocCongDan; }
}

