CREATE TABLE NhanVien (
    MaNhanVien      VARCHAR(10)    NOT NULL PRIMARY KEY,
    HoTen           NVARCHAR(100)  NOT NULL,
    Email           NVARCHAR(100)  NULL,
    NgaySinh        DATE           NULL,
    SoDienThoai     VARCHAR(20)    NULL,
    CanCuocCongDan  VARCHAR(20)    NULL,
    Luong           DECIMAL(18,0)  NULL,
    ChucVu          NVARCHAR(50)   NULL DEFAULT N'Nhân viên phục vụ'
);
GO
CREATE TABLE TaiKhoan (
    username    VARCHAR(50)   NOT NULL PRIMARY KEY,
    password    VARCHAR(100)  NOT NULL,
    role        NVARCHAR(20)  NOT NULL DEFAULT N'NHANVIEN',
    MaNhanVien  VARCHAR(10)   NULL,
    CONSTRAINT FK_TaiKhoan_NhanVien FOREIGN KEY (MaNhanVien) REFERENCES NhanVien(MaNhanVien)
);
GO
CREATE TABLE KhachHang (
    MaKhachHang     VARCHAR(10)   NOT NULL PRIMARY KEY,
    TenKhachHang    NVARCHAR(100) NOT NULL,
    HoTen           NVARCHAR(100) NOT NULL,
    Email           NVARCHAR(100) NULL,
    NgaySinh        DATE          NULL,
    SoDienThoai     VARCHAR(20)   NULL,
    CanCuocCongDan  VARCHAR(20)   NULL,
    GioiTinh        NVARCHAR(10)  NULL,
    DiaChi          NVARCHAR(255) NULL
);
GO
CREATE TABLE NhaCungCap (
    MaNhaCungCap VARCHAR(10)   NOT NULL PRIMARY KEY,
    TenNCC       NVARCHAR(100) NULL,
    HoTen        NVARCHAR(100) NOT NULL,
    Email        NVARCHAR(100) NULL,
    NgaySinh     DATE          NULL,
    SoDienThoai  VARCHAR(20)   NULL,
    DiaChi       NVARCHAR(200) NULL,
    GhiChu       NVARCHAR(255) NULL
);
GO
CREATE TABLE Phong (
    MaPhong       VARCHAR(10)   NOT NULL PRIMARY KEY,
    LoaiPhong     NVARCHAR(50)  NULL,
    TinhTrang     NVARCHAR(30)  NULL,
    GiaPhong      DECIMAL(18,0) NULL,
    TenPhong      NVARCHAR(100) NULL,
    SoNguoiToiDa  INT           NOT NULL DEFAULT 2,
    GhiChu        NVARCHAR(255) NULL,
    CONSTRAINT CK_Phong_SucChua CHECK (SoNguoiToiDa > 0),
    CONSTRAINT CK_Phong_Gia CHECK (GiaPhong IS NULL OR GiaPhong >= 0)
);
GO
CREATE TABLE HangHoa (
    MaHangHoa      VARCHAR(10)   NOT NULL PRIMARY KEY,
    TenHangHoa     NVARCHAR(100) NULL,
    SoLuong         INT          NOT NULL DEFAULT 0,
    NgayNhapHang    DATE         NULL,
    HanSuDung       DATE         NULL,
    DonGiaNhap      DECIMAL(18,2) NOT NULL DEFAULT 0,
    DonGiaBan       DECIMAL(18,2) NOT NULL DEFAULT 0,
    DonViTinh       NVARCHAR(50) NULL,
    MaNhaCungCap    VARCHAR(10)  NULL,
    CONSTRAINT FK_HangHoa_NCC FOREIGN KEY (MaNhaCungCap) REFERENCES NhaCungCap(MaNhaCungCap),
    CONSTRAINT CK_HangHoa_SoLuong CHECK (SoLuong >= 0),
    CONSTRAINT CK_HangHoa_GiaNhap CHECK (DonGiaNhap >= 0),
    CONSTRAINT CK_HangHoa_GiaBan CHECK (DonGiaBan >= 0)
);
GO
CREATE TABLE PhieuThue (
    MaPhieuThue    VARCHAR(10)   NOT NULL PRIMARY KEY,
    MaKhachHang    VARCHAR(10)   NOT NULL,
    MaPhong        VARCHAR(10)   NOT NULL,
    MaNhanVien     VARCHAR(10)   NOT NULL,
    NgayNhanPhong  DATE          NOT NULL,
    NgayTraDuKien  DATE          NULL,
    NgayTraThucTe  DATE          NULL,
    SoNguoi        INT           NOT NULL DEFAULT 1,
    TienCoc        DECIMAL(18,2) NOT NULL DEFAULT 0,
    TrangThai      NVARCHAR(30)  NOT NULL DEFAULT N'DANG_THUE',
    CONSTRAINT FK_PT_KH    FOREIGN KEY (MaKhachHang) REFERENCES KhachHang(MaKhachHang),
    CONSTRAINT FK_PT_Phong FOREIGN KEY (MaPhong) REFERENCES Phong(MaPhong),
    CONSTRAINT FK_PT_NV    FOREIGN KEY (MaNhanVien) REFERENCES NhanVien(MaNhanVien),
    CONSTRAINT CK_PT_SoNguoi CHECK (SoNguoi > 0),
    CONSTRAINT CK_PT_TienCoc CHECK (TienCoc >= 0)
);
GO
CREATE TABLE ChiTietPhieuThue (
    MaPhieuThue              VARCHAR(10)    NOT NULL,
    MaPhong                  VARCHAR(10)    NOT NULL,
    DonGiaPhongTaiThoiDiem   DECIMAL(18,2)  NOT NULL DEFAULT 0,
    CONSTRAINT PK_ChiTietPhieuThue PRIMARY KEY (MaPhieuThue, MaPhong),
    CONSTRAINT FK_CTPT_PhieuThue FOREIGN KEY (MaPhieuThue) REFERENCES PhieuThue(MaPhieuThue),
    CONSTRAINT FK_CTPT_Phong     FOREIGN KEY (MaPhong) REFERENCES Phong(MaPhong),
    CONSTRAINT CK_CTPT_DonGia CHECK (DonGiaPhongTaiThoiDiem >= 0)
);
GO
CREATE TABLE DichVuPhu (
    MaDichVu   VARCHAR(10)    NOT NULL PRIMARY KEY,
    TenDichVu  NVARCHAR(100)  NOT NULL,
    DonGia     DECIMAL(18,2)  NOT NULL DEFAULT 0,
    MoTa       NVARCHAR(255)  NULL,
    TrangThai  NVARCHAR(20)   NOT NULL DEFAULT N'Hoat dong',
    CONSTRAINT CK_DVP_DonGia   CHECK (DonGia  >= 0)
);
GO
CREATE TABLE ChiTietDichVuPhieuThue (
    MaPhieuThue    VARCHAR(10)    NOT NULL,
    MaDichVu       VARCHAR(10)    NOT NULL,
    SoLuong        INT            NOT NULL DEFAULT 1,
    DonGiaThoiDiem DECIMAL(18,2)  NOT NULL DEFAULT 0,
    CONSTRAINT PK_CTDVPT    PRIMARY KEY (MaPhieuThue, MaDichVu),
    CONSTRAINT FK_CTDVPT_PT FOREIGN KEY (MaPhieuThue) REFERENCES PhieuThue(MaPhieuThue),
    CONSTRAINT FK_CTDVPT_DV FOREIGN KEY (MaDichVu)    REFERENCES DichVuPhu(MaDichVu),
    CONSTRAINT CK_CTDVPT_SL CHECK (SoLuong        >  0),
    CONSTRAINT CK_CTDVPT_DG CHECK (DonGiaThoiDiem >= 0)
);
GO
CREATE TABLE SuDungHangHoa (
    MaSuDungHangHoa        VARCHAR(10)    NOT NULL PRIMARY KEY,
    MaPhieuThue            VARCHAR(10)    NOT NULL,
    MaHangHoa              VARCHAR(10)    NOT NULL,
    SoLuong                INT            NOT NULL,
    DonGiaBanTaiThoiDiem   DECIMAL(18,2)  NOT NULL,
    ThanhTien              DECIMAL(18,2)  NOT NULL,
    NgaySuDung             DATETIME       NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_SDH_PT FOREIGN KEY (MaPhieuThue) REFERENCES PhieuThue(MaPhieuThue),
    CONSTRAINT FK_SDH_HH FOREIGN KEY (MaHangHoa) REFERENCES HangHoa(MaHangHoa),
    CONSTRAINT CK_SDH_SoLuong CHECK (SoLuong > 0),
    CONSTRAINT CK_SDH_DonGia CHECK (DonGiaBanTaiThoiDiem >= 0),
    CONSTRAINT CK_SDH_ThanhTien CHECK (ThanhTien >= 0)
);
GO
CREATE TABLE HoaDon (
    MaHoaDon              VARCHAR(10)    NOT NULL PRIMARY KEY,
    MaPhieuThue           VARCHAR(10)    NULL,
    MaKhachHang           VARCHAR(10)    NOT NULL,
    MaPhong               VARCHAR(10)    NOT NULL,
    MaNhanVien            VARCHAR(10)    NULL,
    NgayNhanPhong         DATE           NULL,
    NgayTraPhong          DATE           NULL,
    NgayLap               DATETIME       NULL DEFAULT GETDATE(),
    TienPhong             DECIMAL(18,2)  NOT NULL DEFAULT 0,
    TienDichVu            DECIMAL(18,2)  NOT NULL DEFAULT 0,
    TienHangHoa           DECIMAL(18,2)  NOT NULL DEFAULT 0,
    PhuThu                DECIMAL(18,2)  NOT NULL DEFAULT 0,
    GiamGia               DECIMAL(18,2)  NOT NULL DEFAULT 0,
    TienCoc               DECIMAL(18,2)  NOT NULL DEFAULT 0,
    TongTien              DECIMAL(18,2)  NOT NULL DEFAULT 0,
    PhuongThucThanhToan   NVARCHAR(50)   NULL,
    TrangThaiThanhToan    NVARCHAR(50)   NOT NULL DEFAULT N'CHUA_THANH_TOAN',
    CONSTRAINT FK_HoaDon_PT    FOREIGN KEY (MaPhieuThue) REFERENCES PhieuThue(MaPhieuThue),
    CONSTRAINT FK_HoaDon_KH    FOREIGN KEY (MaKhachHang) REFERENCES KhachHang(MaKhachHang),
    CONSTRAINT FK_HoaDon_Phong FOREIGN KEY (MaPhong) REFERENCES Phong(MaPhong),
    CONSTRAINT FK_HoaDon_NV    FOREIGN KEY (MaNhanVien) REFERENCES NhanVien(MaNhanVien),
    CONSTRAINT CK_HD_TienPhong CHECK (TienPhong >= 0),
    CONSTRAINT CK_HD_TienDichVu CHECK (TienDichVu >= 0),
    CONSTRAINT CK_HD_TienHangHoa CHECK (TienHangHoa >= 0),
    CONSTRAINT CK_HD_TongTien CHECK (TongTien >= 0)
);
GO
CREATE TABLE ChiTietHoaDon (
    MaHoaDon  VARCHAR(10)   NOT NULL,
    MaHangHoa VARCHAR(10)   NOT NULL,
    SoLuong   INT           NOT NULL DEFAULT 1,
    Gia       DECIMAL(18,0) NOT NULL,
    CONSTRAINT PK_ChiTietHoaDon PRIMARY KEY (MaHoaDon, MaHangHoa),
    CONSTRAINT FK_CTHD_HoaDon FOREIGN KEY (MaHoaDon) REFERENCES HoaDon(MaHoaDon),
    CONSTRAINT FK_CTHD_HangHoa FOREIGN KEY (MaHangHoa) REFERENCES HangHoa(MaHangHoa),
    CONSTRAINT CK_CTHD_SoLuong CHECK (SoLuong > 0),
    CONSTRAINT CK_CTHD_Gia CHECK (Gia >= 0)
);
GO
CREATE UNIQUE INDEX UX_HoaDon_MaPhieuThue
ON HoaDon(MaPhieuThue)
WHERE MaPhieuThue IS NOT NULL;
GO
CREATE INDEX IX_Phong_TinhTrang ON Phong(TinhTrang);
GO
CREATE INDEX IX_PhieuThue_TrangThai_Ngay ON PhieuThue(TrangThai, NgayNhanPhong, NgayTraDuKien);
GO
CREATE INDEX IX_CTPT_MaPhong ON ChiTietPhieuThue(MaPhong);
GO
CREATE INDEX IX_CTDVPT_MaDichVu ON ChiTietDichVuPhieuThue(MaDichVu);
GO
CREATE INDEX IX_HoaDon_TrangThai_NgayTra ON HoaDon(TrangThaiThanhToan, NgayTraPhong);
GO
