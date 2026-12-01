-- Chạy 001_schema.sql, sau đó 002_sample_data.sql trong SSMS hoặc bằng setup-database.ps1.
-- Database mặc định: PetStationDemo1. Cài mới / nâng cấp / chạy lại đều giữ dữ liệu hiện có.
-- Với tên database khác, dùng setup-database.ps1 -Database <ten> để thay đúng đích.
USE [master];
GO
IF DB_ID(N'PetStationDemo1') IS NULL
    CREATE DATABASE [PetStationDemo1] COLLATE Vietnamese_CI_AS;
GO
USE [PetStationDemo1];
GO
SET NOCOUNT ON;
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET ARITHABORT ON;
SET NUMERIC_ROUNDABORT OFF;

DECLARE @phienBan nvarchar(1000), @khoa int, @daKhoa bit=0;
BEGIN TRY
    EXEC @khoa=sys.sp_getapplock @Resource=N'PetStation.SchemaSetup',
        @LockMode='Exclusive', @LockOwner='Session', @LockTimeout=30000;
    IF @khoa<0 THROW 51000,N'Không thể khóa tác vụ thiết lập; hãy đóng ứng dụng và thử lại.',1;
    SET @daKhoa=1;
    IF OBJECT_ID(N'dbo.cai_dat',N'U') IS NOT NULL AND COL_LENGTH('dbo.cai_dat','ma_cai_dat') IS NOT NULL
        EXEC sys.sp_executesql N'SELECT @v=gia_tri FROM dbo.cai_dat WHERE ma_cai_dat=''PHIEN_BAN_CSDL'';',
            N'@v nvarchar(1000) OUTPUT',@v=@phienBan OUTPUT;

    IF EXISTS(SELECT 1 FROM sys.tables WHERE is_ms_shipped=0 AND name<>N'sysdiagrams')
    BEGIN
        IF @phienBan IS NULL OR @phienBan NOT IN (N'20261106',N'20261124',N'20261201')
            THROW 51000,N'Database không thuộc phiên bản được hỗ trợ. Không thay đổi dữ liệu.',1;
        IF @phienBan=N'20261124' AND (COL_LENGTH('dbo.chi_tiet_hoa_don','ma_dong') IS NULL
            OR COL_LENGTH('dbo.phan_bo_lo_hoa_don','gia_von') IS NULL
            OR OBJECT_ID(N'dbo.phan_bo_lo_hoa_don',N'U') IS NULL
            OR OBJECT_ID(N'dbo.chi_tiet_phieu_spa',N'U') IS NULL
            OR OBJECT_ID(N'dbo.doi_chieu_du_lieu',N'U') IS NULL)
            THROW 51000,N'Phiên bản ghi nhận không khớp cấu trúc. Cần đối chiếu trước khi tiếp tục.',1;

        IF @phienBan=N'20261201' AND (COL_LENGTH('dbo.chi_tiet_hoa_don','ma_hang_muc') IS NULL
            OR COL_LENGTH('dbo.chi_tiet_hoa_don','ma_dong') IS NOT NULL
            OR COL_LENGTH('dbo.chi_tiet_phieu_spa','ma_chi_tiet') IS NOT NULL
            OR OBJECT_ID(N'dbo.hang_muc_thanh_toan',N'U') IS NULL)
            THROW 51000,N'Phiên bản khóa ghép không khớp cấu trúc. Không thay đổi dữ liệu.',1;

        IF @phienBan IN (N'20261106',N'20261124')
        BEGIN
            -- Backup nằm trên máy SQL Server. Lỗi backup/VERIFYONLY sẽ dừng trước DDL.
            DECLARE @thuMuc nvarchar(4000)=CONVERT(nvarchar(4000),SERVERPROPERTY('InstanceDefaultBackupPath'));
            IF @thuMuc IS NULL THROW 51000,N'Chưa cấu hình thư mục backup của SQL Server.',1;
            IF RIGHT(@thuMuc,1) NOT IN (NCHAR(92),N'/') SET @thuMuc+=NCHAR(92);
            DECLARE @banSao nvarchar(4000)=@thuMuc+DB_NAME()+N'-before-setup-'
                +REPLACE(CONVERT(nvarchar(36),NEWID()),N'-',N'')+N'.bak';
            DECLARE @db sysname=DB_NAME();
            BACKUP DATABASE @db TO DISK=@banSao WITH COPY_ONLY,CHECKSUM;
            RESTORE VERIFYONLY FROM DISK=@banSao WITH CHECKSUM;
            PRINT N'Backup đã kiểm chứng: '+@banSao;
        END;
    END;

    BEGIN TRANSACTION;
    IF @phienBan IS NULL
    BEGIN
        -- DDL tách batch để SQL Server không bind tên cột mới vào cấu trúc cũ.
        EXEC sys.sp_executesql N'-- Dọn dẹp các SEQUENCE cũ nếu đã tồn tại
DROP SEQUENCE IF EXISTS dbo.[seq_ca_lam_viec];
DROP SEQUENCE IF EXISTS dbo.[seq_phong_hotel];
DROP SEQUENCE IF EXISTS dbo.[seq_nhan_vien];
DROP SEQUENCE IF EXISTS dbo.[seq_nha_cung_cap];
DROP SEQUENCE IF EXISTS dbo.[seq_khach_hang];
DROP SEQUENCE IF EXISTS dbo.[seq_thu_cung];
DROP SEQUENCE IF EXISTS dbo.[seq_san_pham];
DROP SEQUENCE IF EXISTS dbo.[seq_hop_dong_luu_tru];
DROP SEQUENCE IF EXISTS dbo.[seq_chuong_trinh_khuyen_mai];
DROP SEQUENCE IF EXISTS dbo.[seq_voucher];
DROP SEQUENCE IF EXISTS dbo.[seq_phieu_tiep_nhan_spa];
DROP SEQUENCE IF EXISTS dbo.[seq_goi_dich_vu_spa];
DROP SEQUENCE IF EXISTS dbo.[seq_lich_hen];
DROP SEQUENCE IF EXISTS dbo.[seq_lo_hang];
DROP SEQUENCE IF EXISTS dbo.[seq_phieu_nhap_kho];
DROP SEQUENCE IF EXISTS dbo.[seq_phieu_xuat_kho];
DROP SEQUENCE IF EXISTS dbo.[seq_bien_ban_kiem_ke];
DROP SEQUENCE IF EXISTS dbo.[seq_phieu_doi_tra];
DROP SEQUENCE IF EXISTS dbo.[seq_nhat_ky_cham_soc];
DROP SEQUENCE IF EXISTS dbo.[seq_yeu_cau_phe_duyet];
DROP SEQUENCE IF EXISTS dbo.[seq_phien_lam_viec];
DROP SEQUENCE IF EXISTS dbo.[seq_nhat_ky_he_thong];
DROP SEQUENCE IF EXISTS dbo.[seq_phieu_spa_treo];
DROP SEQUENCE IF EXISTS dbo.[seq_hoa_don_treo];
DROP SEQUENCE IF EXISTS dbo.[seq_hoa_don_treo_doi];
DROP SEQUENCE IF EXISTS dbo.[seq_ma_chung];




-- Khởi tạo các SEQUENCE sinh mã an toàn đồng thời cho từng đối tượng
CREATE SEQUENCE dbo.[seq_ca_lam_viec] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phong_hotel] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_nhan_vien] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_nha_cung_cap] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_khach_hang] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_thu_cung] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_san_pham] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_hop_dong_luu_tru] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_chuong_trinh_khuyen_mai] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_voucher] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phieu_tiep_nhan_spa] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_goi_dich_vu_spa] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_lich_hen] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_lo_hang] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phieu_nhap_kho] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phieu_xuat_kho] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_bien_ban_kiem_ke] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phieu_doi_tra] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_nhat_ky_cham_soc] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_yeu_cau_phe_duyet] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phien_lam_viec] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_nhat_ky_he_thong] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_phieu_spa_treo] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_hoa_don_treo] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_hoa_don_treo_doi] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;
CREATE SEQUENCE dbo.[seq_ma_chung] AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;


-- 1. Bảng ca làm việc
CREATE TABLE dbo.[ca_lam_viec] (
    [ma_ca] VARCHAR(20) NOT NULL,
    [ten_ca] NVARCHAR(60) NOT NULL,
    [gio_bat_dau] TIME(0) NOT NULL,
    [gio_ket_thuc] TIME(0) NOT NULL,
    CONSTRAINT [PK_ca_lam_viec] PRIMARY KEY CLUSTERED ([ma_ca])
);

-- 2. Bảng chương trình khuyến mãi
CREATE TABLE dbo.[chuong_trinh_khuyen_mai] (
    [ma_chuong_trinh] VARCHAR(30) NOT NULL,
    [ten] NVARCHAR(180) NOT NULL,
    [loai_giam] VARCHAR(20) NOT NULL,
    [gia_tri] DECIMAL(18,2) NOT NULL,
    [bat_dau] DATETIME2(7) NOT NULL,
    [ket_thuc] DATETIME2(7) NOT NULL,
    [nguon] VARCHAR(30) NOT NULL,
    [trang_thai] VARCHAR(20) NOT NULL DEFAULT (''HOAT_DONG''),
    [don_toi_thieu] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    CONSTRAINT [PK_chuong_trinh_khuyen_mai] PRIMARY KEY CLUSTERED ([ma_chuong_trinh]),
    CONSTRAINT [CK_chuong_trinh_khuyen_mai_1] CHECK ([don_toi_thieu]>=(0)),
    CONSTRAINT [CK_chuong_trinh_khuyen_mai_2] CHECK ([gia_tri]>(0)),
    CONSTRAINT [CK_chuong_trinh_khuyen_mai_loai_giam] CHECK ([loai_giam] IN (''PHAN_TRAM'', ''SO_TIEN'')),
    CONSTRAINT [CK_chuong_trinh_khuyen_mai_trang_thai] CHECK ([trang_thai] IN (''HOAT_DONG'', ''NGUNG_HOAT_DONG'')),
    CONSTRAINT [CK_km_ngay] CHECK ([ket_thuc]>[bat_dau])
);

-- 3. Bảng gói dịch vụ spa
CREATE TABLE dbo.[goi_dich_vu_spa] (
    [ma_goi] VARCHAR(30) NOT NULL,
    [ten_goi] NVARCHAR(180) NOT NULL,
    [mo_ta] NVARCHAR(1000) NULL,
    [thoi_gian_du_kien] INT NOT NULL,
    [bang_gia] NVARCHAR(1000) NULL,
    [trang_thai] VARCHAR(20) NOT NULL DEFAULT (''HOAT_DONG''),
    CONSTRAINT [PK_goi_dich_vu_spa] PRIMARY KEY CLUSTERED ([ma_goi]),
    CONSTRAINT [UQ_goi_dich_vu_spa_ten] UNIQUE NONCLUSTERED ([ten_goi]),
    CONSTRAINT [CK_goi_dich_vu_spa_1] CHECK ([thoi_gian_du_kien]>(0)),
    CONSTRAINT [CK_goi_dich_vu_spa_trang_thai] CHECK ([trang_thai] IN (''HOAT_DONG'', ''NGUNG_HOAT_DONG''))
);

-- 4. Bảng khách hàng
CREATE TABLE dbo.[khach_hang] (
    [ma_khach_hang] VARCHAR(20) NOT NULL,
    [ho_ten] NVARCHAR(120) NOT NULL,
    [so_dien_thoai] VARCHAR(15) NOT NULL,
    [dia_chi] NVARCHAR(300) NULL,
    [diem_tich_luy] INT NOT NULL DEFAULT ((0)),
    [hang_thanh_vien] NVARCHAR(20) NOT NULL DEFAULT (N''Thường''),
    [dang_hoat_dong] BIT NOT NULL DEFAULT ((1)),
    [email] NVARCHAR(160) NOT NULL DEFAULT (N''''),
    [ghi_chu] NVARCHAR(1000) NOT NULL DEFAULT (N''''),
    [ngay_tao] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    CONSTRAINT [PK_khach_hang] PRIMARY KEY CLUSTERED ([ma_khach_hang]),
    CONSTRAINT [UQ_khach_hang_phone] UNIQUE NONCLUSTERED ([so_dien_thoai]),
    CONSTRAINT [CK_khach_hang_1] CHECK ([diem_tich_luy]>=(0))
);

-- 5. Bảng nhà cung cấp
CREATE TABLE dbo.[nha_cung_cap] (
    [ma_nha_cung_cap] VARCHAR(20) NOT NULL,
    [ten] NVARCHAR(160) NOT NULL,
    [so_dien_thoai] VARCHAR(20) NOT NULL,
    [dia_chi] NVARCHAR(300) NULL,
    [nguoi_dai_dien] NVARCHAR(120) NULL,
    [nhom_mat_hang] NVARCHAR(200) NULL,
    [ghi_chu] NVARCHAR(500) NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DANG_HOP_TAC''),
    [ma_so_thue] VARCHAR(30) NULL,
    [dieu_khoan] NVARCHAR(100) NOT NULL DEFAULT (N''Trả ngay''),
    CONSTRAINT [PK_nha_cung_cap] PRIMARY KEY CLUSTERED ([ma_nha_cung_cap]),
    CONSTRAINT [CK_nha_cung_cap_trang_thai] CHECK ([trang_thai] IN (''DANG_HOP_TAC'', ''NGUNG_HOP_TAC''))
);

-- 6. Bảng nhân viên
CREATE TABLE dbo.[nhan_vien] (
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [ho_ten] NVARCHAR(120) NOT NULL,
    [so_dien_thoai] VARCHAR(15) NOT NULL,
    [chuc_vu] NVARCHAR(80) NOT NULL,
    [ngay_vao_lam] DATE NOT NULL,
    [dang_lam_viec] BIT NOT NULL DEFAULT ((1)),
    [cccd] VARCHAR(12) NULL,
    CONSTRAINT [PK_nhan_vien] PRIMARY KEY CLUSTERED ([ma_nhan_vien]),
    CONSTRAINT [UQ_nhan_vien_phone] UNIQUE NONCLUSTERED ([so_dien_thoai])
);

-- 7. Bảng lịch làm việc
CREATE TABLE dbo.[lich_lam_viec] (
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [ngay_lam] DATE NOT NULL,
    [ma_ca] VARCHAR(20) NOT NULL,
    [trang_thai] VARCHAR(20) NOT NULL DEFAULT (''DANG_MO''),
    [loai] VARCHAR(20) NOT NULL DEFAULT (''DI_LAM''),
    CONSTRAINT [PK_lich_lam_viec] PRIMARY KEY CLUSTERED ([ma_nhan_vien], [ngay_lam], [ma_ca]),
    CONSTRAINT [CK_lich_lam_viec_1] CHECK ([loai] IN (''DI_LAM'', ''NGHI_PHEP'')),
    CONSTRAINT [CK_lich_trang_thai] CHECK ([trang_thai] IN (''DANG_MO'', ''DA_KHOA'', ''DA_HUY''))
);

-- 8. Bảng phòng hotel
CREATE TABLE dbo.[phong_hotel] (
    [ma_phong] VARCHAR(20) NOT NULL,
    [loai_phong] NVARCHAR(80) NOT NULL,
    [gia_dem] DECIMAL(18,2) NOT NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''TRONG''),
    [suc_chua] INT NOT NULL DEFAULT ((1)),
    [ghi_chu] NVARCHAR(1000) NOT NULL DEFAULT (N''''),
    CONSTRAINT [PK_phong_hotel] PRIMARY KEY CLUSTERED ([ma_phong]),
    CONSTRAINT [CK_phong_hotel_1] CHECK ([gia_dem]>(0)),
    CONSTRAINT [CK_phong_hotel_2] CHECK ([suc_chua]>(0)),
    CONSTRAINT [CK_phong_hotel_trang_thai] CHECK ([trang_thai] IN (''TRONG'', ''DANG_O'', ''DANG_DON'', ''BAO_TRI''))
);

-- 9. Bảng sản phẩm / dịch vụ
CREATE TABLE dbo.[san_pham] (
    [ma_san_pham] VARCHAR(30) NOT NULL,
    [barcode] VARCHAR(80) NULL,
    [ten] NVARCHAR(180) NOT NULL,
    [nhom_hang] NVARCHAR(100) NOT NULL,
    [don_vi_tinh] NVARCHAR(30) NOT NULL,
    [gia_ban] DECIMAL(18,2) NOT NULL,
    [gia_nhap_gan_nhat] DECIMAL(18,2) NULL,
    [ton_toi_thieu] INT NOT NULL DEFAULT ((0)),
    [theo_doi_hsd] BIT NOT NULL DEFAULT ((0)),
    [anh] NVARCHAR(500) NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DANG_BAN''),
    [thuong_hieu] NVARCHAR(100) NULL,
    [mo_ta] NVARCHAR(1000) NULL,
    CONSTRAINT [PK_san_pham] PRIMARY KEY CLUSTERED ([ma_san_pham]),
    CONSTRAINT [UQ_san_pham_ten] UNIQUE NONCLUSTERED ([ten]),
    CONSTRAINT [CK_san_pham_1] CHECK ([gia_ban]>(0)),
    CONSTRAINT [CK_san_pham_2] CHECK ([gia_nhap_gan_nhat]>(0)),
    CONSTRAINT [CK_san_pham_3] CHECK ([ton_toi_thieu]>=(0)),
    CONSTRAINT [CK_san_pham_trang_thai] CHECK ([trang_thai] IN (''DANG_BAN'', ''NGUNG_BAN''))
);

-- 10. Bảng lô hàng
CREATE TABLE dbo.[lo_hang] (
    [ma_lo] VARCHAR(40) NOT NULL,
    [ma_san_pham] VARCHAR(30) NOT NULL,
    [so_lo] VARCHAR(60) NOT NULL,
    [ngay_nhap] DATE NULL,
    [han_su_dung] DATE NULL,
    [gia_nhap] DECIMAL(18,2) NULL,
    [so_luong_nhap] INT NULL,
    [so_luong_ton] INT NOT NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''SAN_SANG''),
    CONSTRAINT [PK_lo_hang] PRIMARY KEY CLUSTERED ([ma_lo]),
    CONSTRAINT [UQ_lo_hang] UNIQUE NONCLUSTERED ([ma_san_pham], [so_lo]),
    CONSTRAINT [CK_lo_hang_1] CHECK ([so_luong_ton]>=(0)),
    CONSTRAINT [CK_lo_hang_trang_thai] CHECK ([trang_thai] IN (''SAN_SANG'', ''HET_HAN'', ''TAM_KHOA'', ''HET_HANG''))
);

-- 11. Bảng tài khoản
CREATE TABLE dbo.[tai_khoan] (
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [ten_dang_nhap] VARCHAR(80) NOT NULL,
    [mat_khau_hash] VARCHAR(100) NOT NULL,
    [vai_tro] VARCHAR(40) NOT NULL,
    [quyen] NVARCHAR(1000) NULL,
    [trang_thai] VARCHAR(20) NOT NULL DEFAULT (''HOAT_DONG''),
    [so_lan_dang_nhap_sai] INT NOT NULL DEFAULT ((0)),
    [khoa_den] DATETIME2(7) NULL,
    [bat_buoc_doi_mat_khau] BIT NOT NULL DEFAULT ((1)),
    CONSTRAINT [PK_tai_khoan] PRIMARY KEY CLUSTERED ([ma_nhan_vien]),
    CONSTRAINT [UQ_tai_khoan_username] UNIQUE NONCLUSTERED ([ten_dang_nhap]),
    CONSTRAINT [CK_tai_khoan_trang_thai] CHECK ([trang_thai] IN (''HOAT_DONG'', ''TAM_KHOA'', ''NGUNG_HOAT_DONG'')),
    CONSTRAINT [CK_tai_khoan_vai_tro] CHECK ([vai_tro] IN (''QUAN_LY_CUA_HANG'', ''NHAN_VIEN_BAN_HANG'', ''NHAN_VIEN_KHO'', ''NHAN_VIEN_SPA_HOTEL''))
);

-- 12. Bảng biên bản kiểm kê
CREATE TABLE dbo.[bien_ban_kiem_ke] (
    [ma_bien_ban] VARCHAR(30) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [ky_kiem_ke] NVARCHAR(150) NOT NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DANG_KIEM''),
    [tao_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    CONSTRAINT [PK_bien_ban_kiem_ke] PRIMARY KEY CLUSTERED ([ma_bien_ban]),
    CONSTRAINT [CK_bien_ban_kiem_ke_trang_thai] CHECK ([trang_thai] IN (''DANG_KIEM'', ''CHO_DUYET'', ''DA_DUYET'', ''TU_CHOI''))
);

-- 13. Bảng cài đặt hệ thống
CREATE TABLE dbo.[cai_dat] (
    [ma_cai_dat] VARCHAR(100) NOT NULL,
    [gia_tri] NVARCHAR(1000) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NULL,
    [ngay_cap_nhat] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    CONSTRAINT [PK_cai_dat] PRIMARY KEY CLUSTERED ([ma_cai_dat])
);

-- 14. Bảng chi tiết kiểm kê
CREATE TABLE dbo.[chi_tiet_kiem_ke] (
    [ma_bien_ban] VARCHAR(30) NOT NULL,
    [ma_lo] VARCHAR(40) NOT NULL,
    [ton_he_thong] INT NOT NULL,
    [ton_thuc_te] INT NOT NULL,
    [chenh_lech] AS ([ton_thuc_te] - [ton_he_thong]),
    [nguyen_nhan] NVARCHAR(1000) NULL,
    CONSTRAINT [PK_chi_tiet_kiem_ke] PRIMARY KEY CLUSTERED ([ma_bien_ban], [ma_lo])
);

-- 15. Bảng nhật ký hệ thống
-- loai_su_kien chuẩn: LOGIN (Đăng nhập & Tài khoản), PAYMENT (Bán hàng & Thu ngân),
-- INVENTORY (Kho hàng), SERVICE (Spa & Lưu trú), APPROVAL (Phê duyệt),
-- CATALOG (Danh mục & Nhân sự), SYSTEM (Hệ thống)
-- ket_qua chuẩn: Thành công | Thất bại | Cảnh báo
CREATE TABLE dbo.[nhat_ky_he_thong] (
    [ma_nhat_ky] VARCHAR(30) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NULL,
    [hanh_dong] NVARCHAR(100) NOT NULL,
    [loai_doi_tuong] NVARCHAR(60) NULL,
    [ma_doi_tuong] VARCHAR(60) NULL,
    [ghi_chu] NVARCHAR(1000) NULL,
    [thoi_gian] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [loai_su_kien] VARCHAR(30) NULL DEFAULT (''SYSTEM''),
    [ket_qua] NVARCHAR(100) NULL DEFAULT (N''Thành công''),
    CONSTRAINT [PK_nhat_ky_he_thong] PRIMARY KEY CLUSTERED ([ma_nhat_ky])
);

-- 16. Bảng phiên làm việc
CREATE TABLE dbo.[phien_lam_viec] (
    [ma_phien] VARCHAR(30) NOT NULL,
    [ma_ca] VARCHAR(20) NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [mo_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [dong_luc] DATETIME2(7) NULL,
    [tien_dau_ca] DECIMAL(18,2) NOT NULL,
    [tien_thuc_te] DECIMAL(18,2) NULL,
    [chenh_lech] DECIMAL(18,2) NULL,
    [giai_trinh] NVARCHAR(1000) NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DANG_MO''),
    [ten_ca] NVARCHAR(80) NOT NULL DEFAULT (N''Ca làm việc''),
    [nguoi_nhan_ban_giao] VARCHAR(20) NULL,
    [hinh_thuc_ban_giao] VARCHAR(20) NULL,
    CONSTRAINT [PK_phien_lam_viec] PRIMARY KEY CLUSTERED ([ma_phien]),
    CONSTRAINT [CK_phien_lam_viec_1] CHECK ([tien_dau_ca]>=(0)),
    CONSTRAINT [CK_phien_hinh_thuc_ban_giao] CHECK ([hinh_thuc_ban_giao]=''BAN_GIAO'' OR [hinh_thuc_ban_giao]=''NOP_QUY''),
    CONSTRAINT [CK_phien_trang_thai] CHECK ([trang_thai] IN (''DANG_MO'', ''DA_KHOA'', ''DA_BAN_GIAO'', ''CHO_DUYET'', ''DA_DOI_SOAT''))
);

-- 17. Bảng hóa đơn
CREATE TABLE dbo.[hoa_don] (
    [ma_hoa_don] VARCHAR(40) NOT NULL,
    [ma_phien] VARCHAR(30) NULL,
    [ma_nhan_vien] VARCHAR(20) NULL,
    [ma_khach_hang] VARCHAR(20) NULL,
    [tong_tien] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [hinh_thuc_thanh_toan] VARCHAR(30) NOT NULL DEFAULT (''TIEN_MAT''),
    [tien_khach_dua] DECIMAL(18,2) NULL,
    [tien_thoi] DECIMAL(18,2) NULL,
    [diem_cong] INT NOT NULL DEFAULT ((0)),
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DA_THANH_TOAN''),
    [tao_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [thanh_toan_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [idempotency_key] VARCHAR(80) NULL,
    [tam_tinh] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [giam_gia] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [diem_dung] INT NOT NULL DEFAULT ((0)),
    [ma_voucher] VARCHAR(40) NULL,
    [ghi_chu] NVARCHAR(1000) NULL,
    CONSTRAINT [PK_hoa_don] PRIMARY KEY CLUSTERED ([ma_hoa_don]),
    CONSTRAINT [CK_hoa_don_1] CHECK ([tong_tien]>=(0)),
    CONSTRAINT [CK_hoa_don_trang_thai] CHECK ([trang_thai] IN (''DA_THANH_TOAN'', ''DA_HUY'', ''CHO_THANH_TOAN'', ''GIO_TREO''))
);

-- 18. Bảng chi tiết hóa đơn
CREATE TABLE dbo.[chi_tiet_hoa_don] (
    [ma_dong] BIGINT IDENTITY(1,1) NOT NULL,
    [ma_hoa_don] VARCHAR(40) NOT NULL,
    [ma_san_pham] VARCHAR(30) NULL,
    [ma_lo] VARCHAR(40) NULL,
    [so_luong] INT NOT NULL,
    [don_gia] DECIMAL(18,2) NOT NULL,
    [giam_gia] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [thue_gtgt] DECIMAL(5,2) NOT NULL DEFAULT ((0)),
    [ma_dich_vu] VARCHAR(40) NULL,
    [ten_hang] NVARCHAR(180) NULL,
    [thanh_tien] AS (([so_luong] * [don_gia]) - [giam_gia]),
    CONSTRAINT [PK_chi_tiet_hoa_don] PRIMARY KEY CLUSTERED ([ma_dong]),
    CONSTRAINT [CK_chi_tiet_hoa_don_1] CHECK ([giam_gia]>=(0)),
    CONSTRAINT [CK_chi_tiet_hoa_don_2] CHECK ([so_luong]>(0)),
    CONSTRAINT [CK_chi_tiet_hoa_don_gia] CHECK ([don_gia]>=(0))
);

-- 19. Bảng phiếu đổi trả
CREATE TABLE dbo.[phieu_doi_tra] (
    [ma_phieu] VARCHAR(30) NOT NULL,
    [ma_hoa_don] VARCHAR(40) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [chenh_lech] DECIMAL(18,2) NOT NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''CHO_XU_LY''),
    [tao_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [ly_do] NVARCHAR(1000) NULL,
    [loai_phieu] VARCHAR(20) NOT NULL DEFAULT (''TRA_HANG_CU''),
    [ma_hoa_don_thay_the] VARCHAR(40) NULL,
    [gia_tri_duoc_doi] BIGINT NULL,
    [khoa_thao_tac] VARCHAR(80) NULL,
    CONSTRAINT [PK_phieu_doi_tra] PRIMARY KEY CLUSTERED ([ma_phieu]),
    CONSTRAINT [CK_phieu_doi_tra_trang_thai] CHECK ([trang_thai] IN (''CHO_XU_LY'', ''HOAN_TAT'', ''TU_CHOI'', ''DA_HUY'')),
    CONSTRAINT [CK_phieu_doi_tra_loai_phieu] CHECK ([loai_phieu] IN (''DOI_HANG'', ''TRA_HANG'', ''TRA_HANG_CU''))
);

-- 20. Bảng chi tiết đổi trả
CREATE TABLE dbo.[chi_tiet_doi_tra] (
    [ma_phieu] VARCHAR(30) NOT NULL,
    [ma_hoa_don] VARCHAR(40) NOT NULL,
    [ma_san_pham] VARCHAR(30) NOT NULL,
    [ma_lo] VARCHAR(40) NOT NULL,
    [so_luong] INT NOT NULL,
    [tien_hoan] DECIMAL(18,2) NOT NULL,
    CONSTRAINT [PK_chi_tiet_doi_tra] PRIMARY KEY CLUSTERED ([ma_phieu], [ma_hoa_don], [ma_san_pham], [ma_lo]),
    CONSTRAINT [CK_chi_tiet_doi_tra_1] CHECK ([so_luong]>(0)),
    CONSTRAINT [CK_chi_tiet_doi_tra_2] CHECK ([tien_hoan]>=(0))
);

-- 21. Bảng phiếu nhập kho
CREATE TABLE dbo.[phieu_nhap_kho] (
    [ma_phieu_nhap] VARCHAR(30) NOT NULL,
    [ma_nha_cung_cap] VARCHAR(20) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [ngay_nhap] DATE NOT NULL,
    [tong_tien] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [trang_thai] VARCHAR(20) NOT NULL DEFAULT (''CHO_NHAP''),
    [da_tra] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    CONSTRAINT [PK_phieu_nhap_kho] PRIMARY KEY CLUSTERED ([ma_phieu_nhap]),
    CONSTRAINT [CK_phieu_nhap_kho_1] CHECK ([da_tra]>=(0)),
    CONSTRAINT [CK_phieu_nhap_kho_2] CHECK ([tong_tien]>=(0)),
    CONSTRAINT [CK_phieu_nhap_kho_trang_thai] CHECK ([trang_thai] IN (''CHO_NHAP'', ''DA_NHAP'', ''DA_HUY''))
);

-- 22. Bảng chi tiết phiếu nhập
CREATE TABLE dbo.[chi_tiet_phieu_nhap] (
    [ma_phieu_nhap] VARCHAR(30) NOT NULL,
    [ma_san_pham] VARCHAR(30) NOT NULL,
    [ma_lo] VARCHAR(40) NOT NULL,
    [han_su_dung] DATE NULL,
    [so_luong] INT NOT NULL,
    [gia_nhap] DECIMAL(18,2) NOT NULL,
    [thanh_tien] AS ([so_luong] * [gia_nhap]),
    CONSTRAINT [PK_chi_tiet_phieu_nhap] PRIMARY KEY CLUSTERED ([ma_phieu_nhap], [ma_san_pham], [ma_lo]),
    CONSTRAINT [CK_chi_tiet_phieu_nhap_1] CHECK ([gia_nhap]>(0)),
    CONSTRAINT [CK_chi_tiet_phieu_nhap_2] CHECK ([so_luong]>(0))
);

-- 23. Bảng phiếu xuất kho
CREATE TABLE dbo.[phieu_xuat_kho] (
    [ma_phieu_xuat] VARCHAR(30) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [loai_xuat] VARCHAR(40) NOT NULL,
    [ly_do] NVARCHAR(1000) NOT NULL,
    [tong_gia_tri] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''CHO_XUAT''),
    [tao_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    CONSTRAINT [PK_phieu_xuat_kho] PRIMARY KEY CLUSTERED ([ma_phieu_xuat]),
    CONSTRAINT [CK_phieu_xuat_kho_loai] CHECK ([loai_xuat] IN (''XUAT_HUY'', ''THANH_LY'', ''TRA_NHA_CUNG_CAP'', ''SU_DUNG_NOI_BO'')),
    CONSTRAINT [CK_phieu_xuat_kho_trang_thai] CHECK ([trang_thai] IN (''CHO_XUAT'', ''DA_XUAT'', ''TU_CHOI'', ''DA_HUY''))
);

-- 24. Bảng chi tiết phiếu xuất
CREATE TABLE dbo.[chi_tiet_phieu_xuat] (
    [ma_phieu_xuat] VARCHAR(30) NOT NULL,
    [ma_lo] VARCHAR(40) NOT NULL,
    [so_luong] INT NOT NULL,
    [gia_tri] DECIMAL(18,2) NOT NULL,
    CONSTRAINT [PK_chi_tiet_phieu_xuat] PRIMARY KEY CLUSTERED ([ma_phieu_xuat], [ma_lo]),
    CONSTRAINT [CK_chi_tiet_phieu_xuat_1] CHECK ([gia_tri]>=(0)),
    CONSTRAINT [CK_chi_tiet_phieu_xuat_2] CHECK ([so_luong]>(0))
);

-- 25. Bảng thú cưng
CREATE TABLE dbo.[thu_cung] (
    [ma_thu_cung] VARCHAR(20) NOT NULL,
    [ma_khach_hang] VARCHAR(20) NOT NULL,
    [ten] NVARCHAR(80) NOT NULL,
    [loai] NVARCHAR(15) NOT NULL,
    [giong] NVARCHAR(100) NULL,
    [gioi_tinh] NVARCHAR(10) NULL,
    [mau_long] NVARCHAR(80) NULL,
    [can_nang] DECIMAL(8,2) NULL,
    [tinh_trang_suc_khoe] NVARCHAR(1000) NULL,
    [di_ung_benh_ly] NVARCHAR(1000) NULL,
    [anh] NVARCHAR(500) NULL,
    [dang_theo_doi] BIT NOT NULL DEFAULT ((1)),
    [ngay_sinh] DATE NULL,
    [tinh_cach] NVARCHAR(500) NOT NULL DEFAULT (N''''),
    [tiem_chung] NVARCHAR(1000) NOT NULL DEFAULT (N''''),
    [so_mui_tiem] INT NOT NULL DEFAULT ((0)),
    [ngay_tiem_gan_nhat] DATE NULL,
    CONSTRAINT [PK_thu_cung] PRIMARY KEY CLUSTERED ([ma_thu_cung]),
    CONSTRAINT [CK_thu_cung_1] CHECK ([can_nang]>(0)),
    CONSTRAINT [CK_thu_cung_2] CHECK ([loai] IN (N''Chó'', N''Mèo''))
);

-- 25b. Bảng lịch sử tiêm phòng thú cưng
CREATE TABLE dbo.[lich_su_tiem_phong] (
    [ma_tiem_phong] BIGINT IDENTITY(1,1) NOT NULL,
    [ma_thu_cung] VARCHAR(20) NOT NULL,
    [ten_vaccine] NVARCHAR(200) NOT NULL,
    [ngay_tiem] DATE NOT NULL,
    [ngay_het_han] DATE NULL,
    [ghi_chu] NVARCHAR(500) NOT NULL DEFAULT (N''''),
    CONSTRAINT [PK_lich_su_tiem_phong] PRIMARY KEY CLUSTERED ([ma_tiem_phong])
);

-- 26. Bảng hợp đồng lưu trú
CREATE TABLE dbo.[hop_dong_luu_tru] (
    [ma_hop_dong] VARCHAR(30) NOT NULL,
    [ma_khach_hang] VARCHAR(20) NOT NULL,
    [ma_thu_cung] VARCHAR(20) NOT NULL,
    [ma_phong] VARCHAR(20) NOT NULL,
    [ngay_vao] DATETIME2(7) NOT NULL,
    [ngay_ra_du_kien] DATETIME2(7) NOT NULL,
    [ngay_ra_thuc_te] DATETIME2(7) NULL,
    [tien_coc] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [phuong_thuc_coc] VARCHAR(30) NULL DEFAULT (''TIEN_MAT''),
    [khoa_thu_coc] VARCHAR(120) NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DA_DAT''),
    [gia_dem] DECIMAL(18,2) NULL,
    [ghi_chu] NVARCHAR(1000) NOT NULL DEFAULT (N''''),
    [ma_hoa_don] VARCHAR(40) NULL,
    [da_nhan_coc] BIT NOT NULL DEFAULT ((0)),
    [nhan_coc_luc] DATETIME2(7) NULL,
    [nhan_coc_boi] VARCHAR(20) NULL,
    [ma_phien_nhan_coc] VARCHAR(30) NULL,
    [coc_yeu_cau] DECIMAL(18,2) NULL,
    [ly_do_doi_coc] NVARCHAR(1000) NULL,
    CONSTRAINT [PK_hop_dong_luu_tru] PRIMARY KEY CLUSTERED ([ma_hop_dong]),
    CONSTRAINT [CK_hop_dong_luu_tru_1] CHECK ([gia_dem]>(0)),
    CONSTRAINT [CK_hop_dong_luu_tru_trang_thai] CHECK ([trang_thai] IN (''DA_DAT'', ''DANG_O'', ''DA_TRA_PHONG'', ''DA_HUY''))
);

-- 27. Bảng lịch hẹn
CREATE TABLE dbo.[lich_hen] (
    [ma_lich_hen] VARCHAR(30) NOT NULL,
    [ma_khach_hang] VARCHAR(20) NOT NULL,
    [ma_thu_cung] VARCHAR(20) NOT NULL,
    [bat_dau] DATETIME2(7) NOT NULL,
    [ket_thuc] DATETIME2(7) NOT NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''DA_XAC_NHAN''),
    [ghi_chu] NVARCHAR(1000) NULL,
    [ma_nhan_vien] VARCHAR(20) NULL,
    [ma_goi] VARCHAR(30) NULL,
    CONSTRAINT [PK_lich_hen] PRIMARY KEY CLUSTERED ([ma_lich_hen]),
    CONSTRAINT [CK_lich_hen_trang_thai] CHECK ([trang_thai] IN (''DA_XAC_NHAN'', ''DANG_THUC_HIEN'', ''HOAN_TAT'', ''DA_HUY''))
);

-- 28. Bảng nhật ký chăm sóc
CREATE TABLE dbo.[nhat_ky_cham_soc] (
    [ma_nhat_ky] VARCHAR(30) NOT NULL,
    [ma_hop_dong] VARCHAR(30) NULL,
    [ma_phieu_spa] VARCHAR(30) NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [thoi_gian] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [an_uong] NVARCHAR(1000) NULL,
    [tinh_trang] NVARCHAR(1000) NOT NULL,
    [huong_dan_thuoc] NVARCHAR(1000) NULL,
    [da_thuc_hien] NVARCHAR(2000) NULL,
    [anh_truoc] NVARCHAR(1000) NULL,
    [anh_sau] NVARCHAR(1000) NULL,
    CONSTRAINT [PK_nhat_ky_cham_soc] PRIMARY KEY CLUSTERED ([ma_nhat_ky])
);

-- 29. Bảng phiếu tiếp nhận spa
CREATE TABLE dbo.[phieu_tiep_nhan_spa] (
    [ma_phieu] VARCHAR(30) NOT NULL,
    [ma_lich_hen] VARCHAR(30) NULL,
    [ma_thu_cung] VARCHAR(20) NOT NULL,
    [ma_goi] VARCHAR(30) NULL,
    [mo_ta_dich_vu] NVARCHAR(500) NULL,
    [don_gia] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [so_luong] INT NOT NULL DEFAULT ((1)),
    [can_nang_thuc_te] DECIMAL(8,2) NOT NULL,
    [tong_tien] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''TIEP_NHAN''),
    [tao_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [ma_nhan_vien] VARCHAR(20) NULL,
    [ghi_chu] NVARCHAR(1000) NOT NULL DEFAULT (N''''),
    [anh] NVARCHAR(500) NULL,
    [ma_hoa_don] VARCHAR(40) NULL,
    CONSTRAINT [PK_phieu_tiep_nhan_spa] PRIMARY KEY CLUSTERED ([ma_phieu]),
    CONSTRAINT [CK_phieu_tiep_nhan_spa_1] CHECK ([can_nang_thuc_te]>(0)),
    CONSTRAINT [CK_phieu_tiep_nhan_spa_trang_thai] CHECK ([trang_thai] IN (''TIEP_NHAN'', ''DANG_THUC_HIEN'', ''HOAN_TAT'', ''DA_THANH_TOAN'', ''DA_HUY''))
);

-- 30. Bảng voucher
CREATE TABLE dbo.[voucher] (
    [ma_voucher] VARCHAR(40) NOT NULL,
    [ma_khach_hang] VARCHAR(20) NULL,
    [menh_gia] DECIMAL(18,2) NOT NULL,
    [hieu_luc_den] DATETIME2(7) NOT NULL,
    [su_dung_luc] DATETIME2(7) NULL,
    [chi_ap_dung_spa] BIT NOT NULL DEFAULT ((1)),
    [so_luong] INT NOT NULL DEFAULT ((1)),
    [da_dung] INT NOT NULL DEFAULT ((0)),
    [don_toi_thieu] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
    [trang_thai] VARCHAR(20) NOT NULL DEFAULT (''CON_HAN''),
    [khoa_doi_diem] VARCHAR(80) NULL,
    CONSTRAINT [PK_voucher] PRIMARY KEY CLUSTERED ([ma_voucher]),
    CONSTRAINT [CK_voucher_1] CHECK ([da_dung]>=(0)),
    CONSTRAINT [CK_voucher_2] CHECK ([menh_gia]>(0)),
    CONSTRAINT [CK_voucher_3] CHECK ([so_luong]>=(0)),
    CONSTRAINT [CK_voucher_trang_thai] CHECK ([trang_thai] IN (''CON_HAN'', ''DA_DUNG'', ''HET_HAN'', ''DA_HUY''))
);

-- 31. Bảng yêu cầu phê duyệt
CREATE TABLE dbo.[yeu_cau_phe_duyet] (
    [ma_yeu_cau] VARCHAR(30) NOT NULL,
    [loai] VARCHAR(50) NOT NULL,
    [ma_nhan_vien_gui] VARCHAR(20) NOT NULL,
    [loai_doi_tuong] VARCHAR(50) NOT NULL,
    [ma_doi_tuong] VARCHAR(50) NOT NULL,
    [ly_do] NVARCHAR(1000) NOT NULL,
    [trang_thai] VARCHAR(30) NOT NULL DEFAULT (''CHO_DUYET''),
    [ma_nhan_vien_xu_ly] VARCHAR(20) NULL,
    [phan_hoi] NVARCHAR(1000) NULL,
    [gui_luc] DATETIME2(7) NOT NULL DEFAULT (sysdatetime()),
    [xu_ly_luc] DATETIME2(7) NULL,
    [noi_dung_truoc] NVARCHAR(MAX) NULL,
    [noi_dung_sau] NVARCHAR(MAX) NULL,
    [payload] NVARCHAR(MAX) NULL,
    CONSTRAINT [PK_yeu_cau_phe_duyet] PRIMARY KEY CLUSTERED ([ma_yeu_cau]),
    CONSTRAINT [CK_yeu_cau_phe_duyet_loai]
        CHECK ([loai] IN (''SUA_HOA_DON'', ''DOI_TRA'', ''XUAT_HUY'', ''KIEM_KE'', ''NGHI_PHEP'', ''GIA_BAN'')),
    CONSTRAINT [CK_yeu_cau_phe_duyet_loai_doi_tuong]
        CHECK ([loai_doi_tuong] IN (''DOI_GIA'', ''XUAT_HUY'', ''KIEM_KE'', ''DOI_TRA'', ''NGHI_PHEP'', ''GHI_CHU_HOA_DON'', ''HUY_HOA_DON'')),
    CONSTRAINT [CK_yeu_cau_phe_duyet_trang_thai]
        CHECK ([trang_thai] IN (''CHO_DUYET'', ''DA_DUYET'', ''TU_CHOI'', ''CAN_THEM_THONG_TIN'', ''DA_HUY''))
);

-- 32. Bảng lịch sử thu cọc hotel
CREATE TABLE dbo.[lich_su_thu_coc_hotel] (
    [ma_hop_dong] VARCHAR(30) NOT NULL,
    [khoa_thu_coc] VARCHAR(90) NOT NULL,
    [phuong_thuc] VARCHAR(30) NOT NULL,
    [so_tien] DECIMAL(18,2) NOT NULL,
    [khach_dua] DECIMAL(18,2) NOT NULL,
    [tien_thua] DECIMAL(18,2) NOT NULL CONSTRAINT [DF_lich_su_thu_coc_tien_thua] DEFAULT ((0)),
    [ma_phien] VARCHAR(30) NULL,
    [ma_nhan_vien_thu] VARCHAR(20) NULL,
    [tao_luc] DATETIME2(7) NOT NULL CONSTRAINT [DF_lich_su_thu_coc_tao_luc] DEFAULT (sysdatetime()),
    CONSTRAINT [PK_lich_su_thu_coc_hotel] PRIMARY KEY CLUSTERED ([ma_hop_dong], [khoa_thu_coc], [phuong_thuc]),
    CONSTRAINT [CK_lich_su_thu_coc_hotel_so_tien] CHECK ([so_tien]>=(0)),
    CONSTRAINT [CK_lich_su_thu_coc_hotel_khach_dua] CHECK ([khach_dua]>=[so_tien]),
    CONSTRAINT [CK_lich_su_thu_coc_hotel_tien_thua] CHECK ([tien_thua]>=(0))
);

-- 33. Bảng phiếu spa treo
CREATE TABLE dbo.[phieu_spa_treo] (
    [ma_phieu] VARCHAR(30) NOT NULL,
    [ma_nhan_vien] VARCHAR(20) NOT NULL,
    [ma_khach] VARCHAR(30) NOT NULL,
    [so_dien_thoai] NVARCHAR(100) NOT NULL,
    [ma_thu] VARCHAR(30) NOT NULL,
    [ma_goi] VARCHAR(30) NOT NULL,
    [ma_hen] VARCHAR(30) NOT NULL,
    [can_nang] NVARCHAR(100) NOT NULL,
    [tinh_trang] NVARCHAR(MAX) NOT NULL,
    [yeu_cau] NVARCHAR(MAX) NOT NULL,
    [cap_nhat_luc] DATETIME2(7) NOT NULL CONSTRAINT [DF_phieu_spa_treo_cap_nhat_luc] DEFAULT (sysdatetime()),
    CONSTRAINT [PK_phieu_spa_treo] PRIMARY KEY CLUSTERED ([ma_phieu])
);

-- 34. Bảng bộ đếm hóa đơn theo ngày (sinh mã HDyyMMddxxxx an toàn đồng thời)
CREATE TABLE dbo.[bo_dem_hoa_don_ngay] (
    [ngay] CHAR(6) NOT NULL,
    [so_thu_tu] INT NOT NULL,
    CONSTRAINT [PK_bo_dem_hoa_don_ngay] PRIMARY KEY CLUSTERED ([ngay]),
    CONSTRAINT [CK_bo_dem_hoa_don_ngay_so_thu_tu] CHECK ([so_thu_tu] >= (0))
);

ALTER TABLE dbo.[lich_lam_viec] ADD CONSTRAINT [FK_lich_lam_viec_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[lich_lam_viec] ADD CONSTRAINT [FK_lich_lam_viec_ca_lam_viec] FOREIGN KEY ([ma_ca]) REFERENCES dbo.[ca_lam_viec] ([ma_ca]);

ALTER TABLE dbo.[lo_hang] ADD CONSTRAINT [FK_lo_hang_san_pham] FOREIGN KEY ([ma_san_pham]) REFERENCES dbo.[san_pham] ([ma_san_pham]);

ALTER TABLE dbo.[tai_khoan] ADD CONSTRAINT [FK_tai_khoan_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[bien_ban_kiem_ke] ADD CONSTRAINT [FK_bien_ban_kiem_ke_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[cai_dat] ADD CONSTRAINT [FK_cai_dat_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[chi_tiet_kiem_ke] ADD CONSTRAINT [FK_chi_tiet_kiem_ke_bien_ban] FOREIGN KEY ([ma_bien_ban]) REFERENCES dbo.[bien_ban_kiem_ke] ([ma_bien_ban]);
ALTER TABLE dbo.[chi_tiet_kiem_ke] ADD CONSTRAINT [FK_chi_tiet_kiem_ke_lo_hang] FOREIGN KEY ([ma_lo]) REFERENCES dbo.[lo_hang] ([ma_lo]);

ALTER TABLE dbo.[nhat_ky_he_thong] ADD CONSTRAINT [FK_nhat_ky_he_thong_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[phien_lam_viec] ADD CONSTRAINT [FK_phien_lam_viec_ca_lam_viec] FOREIGN KEY ([ma_ca]) REFERENCES dbo.[ca_lam_viec] ([ma_ca]);
ALTER TABLE dbo.[phien_lam_viec] ADD CONSTRAINT [FK_phien_lam_viec_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[phien_lam_viec] ADD CONSTRAINT [FK_phien_lam_viec_nguoi_nhan_ban_giao] FOREIGN KEY ([nguoi_nhan_ban_giao]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[hoa_don] ADD CONSTRAINT [FK_hoa_don_phien_lam_viec] FOREIGN KEY ([ma_phien]) REFERENCES dbo.[phien_lam_viec] ([ma_phien]);
ALTER TABLE dbo.[hoa_don] ADD CONSTRAINT [FK_hoa_don_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[hoa_don] ADD CONSTRAINT [FK_hoa_don_khach_hang] FOREIGN KEY ([ma_khach_hang]) REFERENCES dbo.[khach_hang] ([ma_khach_hang]);
ALTER TABLE dbo.[hoa_don] ADD CONSTRAINT [FK_hoa_don_voucher] FOREIGN KEY ([ma_voucher]) REFERENCES dbo.[voucher] ([ma_voucher]);

ALTER TABLE dbo.[chi_tiet_hoa_don] ADD CONSTRAINT [FK_chi_tiet_hoa_don_hoa_don] FOREIGN KEY ([ma_hoa_don]) REFERENCES dbo.[hoa_don] ([ma_hoa_don]);
ALTER TABLE dbo.[chi_tiet_hoa_don] ADD CONSTRAINT [FK_chi_tiet_hoa_don_lo_hang] FOREIGN KEY ([ma_lo]) REFERENCES dbo.[lo_hang] ([ma_lo]);

ALTER TABLE dbo.[phieu_doi_tra] ADD CONSTRAINT [FK_phieu_doi_tra_hoa_don] FOREIGN KEY ([ma_hoa_don]) REFERENCES dbo.[hoa_don] ([ma_hoa_don]);
ALTER TABLE dbo.[phieu_doi_tra] ADD CONSTRAINT [FK_phieu_doi_tra_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[phieu_doi_tra] ADD CONSTRAINT [FK_phieu_doi_tra_hoa_don_thay_the] FOREIGN KEY ([ma_hoa_don_thay_the]) REFERENCES dbo.[hoa_don] ([ma_hoa_don]);

ALTER TABLE dbo.[chi_tiet_doi_tra] ADD CONSTRAINT [FK_chi_tiet_doi_tra_phieu_doi_tra] FOREIGN KEY ([ma_phieu]) REFERENCES dbo.[phieu_doi_tra] ([ma_phieu]);
ALTER TABLE dbo.[chi_tiet_doi_tra] ADD CONSTRAINT [FK_chi_tiet_doi_tra_hoa_don] FOREIGN KEY ([ma_hoa_don]) REFERENCES dbo.[hoa_don] ([ma_hoa_don]);
ALTER TABLE dbo.[chi_tiet_doi_tra] ADD CONSTRAINT [FK_chi_tiet_doi_tra_san_pham] FOREIGN KEY ([ma_san_pham]) REFERENCES dbo.[san_pham] ([ma_san_pham]);
ALTER TABLE dbo.[chi_tiet_doi_tra] ADD CONSTRAINT [FK_chi_tiet_doi_tra_lo_hang] FOREIGN KEY ([ma_lo]) REFERENCES dbo.[lo_hang] ([ma_lo]);

ALTER TABLE dbo.[phieu_nhap_kho] ADD CONSTRAINT [FK_phieu_nhap_kho_nha_cung_cap] FOREIGN KEY ([ma_nha_cung_cap]) REFERENCES dbo.[nha_cung_cap] ([ma_nha_cung_cap]);
ALTER TABLE dbo.[phieu_nhap_kho] ADD CONSTRAINT [FK_phieu_nhap_kho_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[chi_tiet_phieu_nhap] ADD CONSTRAINT [FK_chi_tiet_phieu_nhap_phieu_nhap] FOREIGN KEY ([ma_phieu_nhap]) REFERENCES dbo.[phieu_nhap_kho] ([ma_phieu_nhap]);
ALTER TABLE dbo.[chi_tiet_phieu_nhap] ADD CONSTRAINT [FK_chi_tiet_phieu_nhap_san_pham] FOREIGN KEY ([ma_san_pham]) REFERENCES dbo.[san_pham] ([ma_san_pham]);

ALTER TABLE dbo.[phieu_xuat_kho] ADD CONSTRAINT [FK_phieu_xuat_kho_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[chi_tiet_phieu_xuat] ADD CONSTRAINT [FK_chi_tiet_phieu_xuat_phieu_xuat] FOREIGN KEY ([ma_phieu_xuat]) REFERENCES dbo.[phieu_xuat_kho] ([ma_phieu_xuat]);
ALTER TABLE dbo.[chi_tiet_phieu_xuat] ADD CONSTRAINT [FK_chi_tiet_phieu_xuat_lo_hang] FOREIGN KEY ([ma_lo]) REFERENCES dbo.[lo_hang] ([ma_lo]);

ALTER TABLE dbo.[thu_cung] ADD CONSTRAINT [FK_thu_cung_khach_hang] FOREIGN KEY ([ma_khach_hang]) REFERENCES dbo.[khach_hang] ([ma_khach_hang]);
ALTER TABLE dbo.[lich_su_tiem_phong] ADD CONSTRAINT [FK_lich_su_tiem_phong_thu_cung] FOREIGN KEY ([ma_thu_cung]) REFERENCES dbo.[thu_cung] ([ma_thu_cung]);

ALTER TABLE dbo.[hop_dong_luu_tru] ADD CONSTRAINT [FK_hop_dong_luu_tru_khach_hang] FOREIGN KEY ([ma_khach_hang]) REFERENCES dbo.[khach_hang] ([ma_khach_hang]);
ALTER TABLE dbo.[hop_dong_luu_tru] ADD CONSTRAINT [FK_hop_dong_luu_tru_thu_cung] FOREIGN KEY ([ma_thu_cung]) REFERENCES dbo.[thu_cung] ([ma_thu_cung]);
ALTER TABLE dbo.[hop_dong_luu_tru] ADD CONSTRAINT [FK_hop_dong_luu_tru_phong] FOREIGN KEY ([ma_phong]) REFERENCES dbo.[phong_hotel] ([ma_phong]);
ALTER TABLE dbo.[hop_dong_luu_tru] ADD CONSTRAINT [FK_hop_dong_luu_tru_hoa_don] FOREIGN KEY ([ma_hoa_don]) REFERENCES dbo.[hoa_don] ([ma_hoa_don]);
ALTER TABLE dbo.[hop_dong_luu_tru] ADD CONSTRAINT [FK_hop_dong_luu_tru_nhan_vien_coc] FOREIGN KEY ([nhan_coc_boi]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[hop_dong_luu_tru] ADD CONSTRAINT [FK_hop_dong_luu_tru_phien_coc] FOREIGN KEY ([ma_phien_nhan_coc]) REFERENCES dbo.[phien_lam_viec] ([ma_phien]);

ALTER TABLE dbo.[lich_hen] ADD CONSTRAINT [FK_lich_hen_khach_hang] FOREIGN KEY ([ma_khach_hang]) REFERENCES dbo.[khach_hang] ([ma_khach_hang]);
ALTER TABLE dbo.[lich_hen] ADD CONSTRAINT [FK_lich_hen_thu_cung] FOREIGN KEY ([ma_thu_cung]) REFERENCES dbo.[thu_cung] ([ma_thu_cung]);
ALTER TABLE dbo.[lich_hen] ADD CONSTRAINT [FK_lich_hen_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[lich_hen] ADD CONSTRAINT [FK_lich_hen_goi_spa] FOREIGN KEY ([ma_goi]) REFERENCES dbo.[goi_dich_vu_spa] ([ma_goi]);

ALTER TABLE dbo.[nhat_ky_cham_soc] ADD CONSTRAINT [FK_nhat_ky_cham_soc_hop_dong] FOREIGN KEY ([ma_hop_dong]) REFERENCES dbo.[hop_dong_luu_tru] ([ma_hop_dong]);
ALTER TABLE dbo.[nhat_ky_cham_soc] ADD CONSTRAINT [FK_nhat_ky_cham_soc_phieu_spa] FOREIGN KEY ([ma_phieu_spa]) REFERENCES dbo.[phieu_tiep_nhan_spa] ([ma_phieu]);
ALTER TABLE dbo.[nhat_ky_cham_soc] ADD CONSTRAINT [FK_nhat_ky_cham_soc_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[phieu_tiep_nhan_spa] ADD CONSTRAINT [FK_phieu_tiep_nhan_spa_lich_hen] FOREIGN KEY ([ma_lich_hen]) REFERENCES dbo.[lich_hen] ([ma_lich_hen]);
ALTER TABLE dbo.[phieu_tiep_nhan_spa] ADD CONSTRAINT [FK_phieu_tiep_nhan_spa_thu_cung] FOREIGN KEY ([ma_thu_cung]) REFERENCES dbo.[thu_cung] ([ma_thu_cung]);
ALTER TABLE dbo.[phieu_tiep_nhan_spa] ADD CONSTRAINT [FK_phieu_tiep_nhan_spa_goi_spa] FOREIGN KEY ([ma_goi]) REFERENCES dbo.[goi_dich_vu_spa] ([ma_goi]);
ALTER TABLE dbo.[phieu_tiep_nhan_spa] ADD CONSTRAINT [FK_phieu_tiep_nhan_spa_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[phieu_tiep_nhan_spa] ADD CONSTRAINT [FK_phieu_tiep_nhan_spa_hoa_don] FOREIGN KEY ([ma_hoa_don]) REFERENCES dbo.[hoa_don] ([ma_hoa_don]);

ALTER TABLE dbo.[voucher] ADD CONSTRAINT [FK_voucher_khach_hang] FOREIGN KEY ([ma_khach_hang]) REFERENCES dbo.[khach_hang] ([ma_khach_hang]);

ALTER TABLE dbo.[yeu_cau_phe_duyet] ADD CONSTRAINT [FK_yeu_cau_phe_duyet_nguoi_gui] FOREIGN KEY ([ma_nhan_vien_gui]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);
ALTER TABLE dbo.[yeu_cau_phe_duyet] ADD CONSTRAINT [FK_yeu_cau_phe_duyet_nguoi_xu_ly] FOREIGN KEY ([ma_nhan_vien_xu_ly]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[lich_su_thu_coc_hotel] ADD CONSTRAINT [FK_lich_su_thu_coc_hotel_hop_dong] FOREIGN KEY ([ma_hop_dong]) REFERENCES dbo.[hop_dong_luu_tru] ([ma_hop_dong]);
ALTER TABLE dbo.[lich_su_thu_coc_hotel] ADD CONSTRAINT [FK_lich_su_thu_coc_hotel_phien] FOREIGN KEY ([ma_phien]) REFERENCES dbo.[phien_lam_viec] ([ma_phien]);
ALTER TABLE dbo.[lich_su_thu_coc_hotel] ADD CONSTRAINT [FK_lich_su_thu_coc_hotel_nhan_vien_thu] FOREIGN KEY ([ma_nhan_vien_thu]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

ALTER TABLE dbo.[phieu_spa_treo] ADD CONSTRAINT [FK_phieu_spa_treo_nhan_vien] FOREIGN KEY ([ma_nhan_vien]) REFERENCES dbo.[nhan_vien] ([ma_nhan_vien]);

CREATE INDEX [IX_hoa_don_phien_trang_thai] ON dbo.[hoa_don] ([ma_phien], [trang_thai]);
CREATE INDEX [IX_hoa_don_thoi_gian] ON dbo.[hoa_don] ([thanh_toan_luc] DESC);
CREATE UNIQUE INDEX [UX_hoa_don_idempotency] ON dbo.[hoa_don] ([idempotency_key]) WHERE ([idempotency_key] IS NOT NULL AND [idempotency_key]<>'''');
CREATE INDEX [IX_hotel_thoi_gian] ON dbo.[hop_dong_luu_tru] ([ma_phong], [ngay_vao], [ngay_ra_du_kien], [trang_thai]);
CREATE INDEX [IX_khach_hang_phone] ON dbo.[khach_hang] ([so_dien_thoai]);
CREATE INDEX [IX_lich_hen_thoi_gian] ON dbo.[lich_hen] ([bat_dau], [ket_thuc], [trang_thai]);
CREATE INDEX [IX_lich_ngay_ca] ON dbo.[lich_lam_viec] ([ngay_lam], [ma_ca]);
CREATE INDEX [IX_lo_hang_fefo] ON dbo.[lo_hang] ([ma_san_pham], [han_su_dung], [trang_thai]) INCLUDE ([so_luong_ton]);
CREATE INDEX [IX_audit_time] ON dbo.[nhat_ky_he_thong] ([thoi_gian] DESC);
CREATE INDEX [IX_nhat_ky_loai_thoi_gian] ON dbo.[nhat_ky_he_thong] ([loai_su_kien], [thoi_gian] DESC);
CREATE UNIQUE INDEX [UX_phien_dang_mo] ON dbo.[phien_lam_viec] ([ma_nhan_vien]) WHERE ([trang_thai]=''DANG_MO'');
CREATE UNIQUE INDEX [UX_doi_hang_khoa] ON dbo.[phieu_doi_tra] ([khoa_thao_tac]) WHERE ([khoa_thao_tac] IS NOT NULL);
CREATE UNIQUE INDEX [UX_doi_hang_hoa_don] ON dbo.[phieu_doi_tra] ([ma_hoa_don_thay_the]) WHERE ([ma_hoa_don_thay_the] IS NOT NULL);
CREATE INDEX [IX_spa_trang_thai_tao_luc] ON dbo.[phieu_tiep_nhan_spa] ([trang_thai], [tao_luc]);
CREATE UNIQUE INDEX [UX_san_pham_barcode] ON dbo.[san_pham] ([barcode]) WHERE ([barcode] IS NOT NULL AND [barcode]<>'''');
CREATE INDEX [IX_tai_khoan_username_status] ON dbo.[tai_khoan] ([ten_dang_nhap], [trang_thai]);
CREATE UNIQUE INDEX [UX_voucher_doi_diem] ON dbo.[voucher] ([khoa_doi_diem]) WHERE ([khoa_doi_diem] IS NOT NULL);
CREATE INDEX [IX_approval_status] ON dbo.[yeu_cau_phe_duyet] ([trang_thai], [gui_luc]);
CREATE INDEX [IX_lich_su_thu_coc_hotel_hop_dong] ON dbo.[lich_su_thu_coc_hotel] ([ma_hop_dong], [tao_luc] DESC);
CREATE INDEX [IX_lich_su_tiem_phong_thu_cung] ON dbo.[lich_su_tiem_phong] ([ma_thu_cung], [ngay_tiem] DESC);

-- Dòng hàng có thể là sản phẩm hoặc dịch vụ; không dùng mã sản phẩm giả cho dịch vụ.
ALTER TABLE dbo.chi_tiet_hoa_don ADD CONSTRAINT CK_dong_hoa_don_nguon CHECK
 ((ma_san_pham IS NOT NULL) OR (ma_dich_vu IS NOT NULL AND LEN(LTRIM(RTRIM(ma_dich_vu)))>0));
ALTER TABLE dbo.chi_tiet_hoa_don ADD CONSTRAINT FK_dong_hoa_don_san_pham
 FOREIGN KEY(ma_san_pham) REFERENCES dbo.san_pham(ma_san_pham);
CREATE UNIQUE INDEX UX_dong_hoa_don_san_pham ON dbo.chi_tiet_hoa_don(ma_hoa_don,ma_san_pham)
 WHERE ma_san_pham IS NOT NULL;
CREATE TABLE dbo.[phan_bo_lo_hoa_don] (
 ma_dong BIGINT NOT NULL,
 ma_lo VARCHAR(40) NOT NULL,
 so_luong INT NOT NULL CHECK(so_luong>0),
 gia_von DECIMAL(18,2) NOT NULL DEFAULT(0) CHECK(gia_von>=0),
 CONSTRAINT PK_phan_bo_lo_hoa_don PRIMARY KEY(ma_dong,ma_lo),
 CONSTRAINT FK_phan_bo_dong FOREIGN KEY(ma_dong) REFERENCES dbo.chi_tiet_hoa_don(ma_dong),
 CONSTRAINT FK_phan_bo_lo FOREIGN KEY(ma_lo) REFERENCES dbo.lo_hang(ma_lo)
);
CREATE INDEX IX_phan_bo_lo ON dbo.phan_bo_lo_hoa_don(ma_lo) INCLUDE(so_luong);
CREATE TABLE dbo.[chi_tiet_phieu_spa] (
 ma_chi_tiet BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
 ma_phieu VARCHAR(30) NOT NULL,
 ma_goi VARCHAR(30) NULL,
 ten_dich_vu NVARCHAR(1000) NOT NULL,
 don_gia DECIMAL(18,2) NOT NULL CHECK(don_gia>=0),
 so_luong INT NOT NULL CHECK(so_luong>0),
 can_doi_chieu BIT NOT NULL DEFAULT(0),
 CONSTRAINT FK_chi_tiet_spa_phieu FOREIGN KEY(ma_phieu) REFERENCES dbo.phieu_tiep_nhan_spa(ma_phieu),
 CONSTRAINT FK_chi_tiet_spa_goi FOREIGN KEY(ma_goi) REFERENCES dbo.goi_dich_vu_spa(ma_goi)
);
CREATE INDEX IX_chi_tiet_spa_phieu ON dbo.chi_tiet_phieu_spa(ma_phieu,ma_chi_tiet);
CREATE TABLE dbo.[doi_chieu_du_lieu] (
 loai VARCHAR(40) NOT NULL,
 ma_ban_ghi VARCHAR(80) NOT NULL,
 ly_do NVARCHAR(1000) NOT NULL,
 tao_luc DATETIME2 NOT NULL DEFAULT(SYSDATETIME()),
 CONSTRAINT PK_doi_chieu_du_lieu PRIMARY KEY(loai,ma_ban_ghi)
);

';
        EXEC sys.sp_executesql N'INSERT dbo.cai_dat(ma_cai_dat,gia_tri) VALUES(''PHIEN_BAN_CSDL'',''20261124'');';
        PRINT N'Đã tạo schema 20261124. Tiếp tục chạy 002_sample_data.sql.';
    END
    ELSE IF @phienBan=N'20261106'
    BEGIN
EXEC sys.sp_executesql N'ALTER TABLE dbo.chi_tiet_doi_tra DROP CONSTRAINT FK_chi_tiet_doi_tra_chi_tiet_hoa_don;
ALTER TABLE dbo.chi_tiet_hoa_don DROP CONSTRAINT PK_chi_tiet_hoa_don;
ALTER TABLE dbo.chi_tiet_hoa_don ADD ma_dong BIGINT IDENTITY(1,1) NOT NULL;
ALTER TABLE dbo.chi_tiet_hoa_don ALTER COLUMN ma_san_pham VARCHAR(30) NULL;
ALTER TABLE dbo.chi_tiet_hoa_don ADD CONSTRAINT PK_chi_tiet_hoa_don PRIMARY KEY(ma_dong);
IF EXISTS(SELECT 1 FROM dbo.chi_tiet_hoa_don c WHERE ma_san_pham IS NOT NULL
 AND NOT EXISTS(SELECT 1 FROM dbo.san_pham p WHERE p.ma_san_pham=c.ma_san_pham)
 AND (ma_dich_vu IS NULL OR LEN(LTRIM(RTRIM(ma_dich_vu)))=0))
 THROW 51000,N''Dòng hóa đơn không xác định được sản phẩm/dịch vụ; không tự sửa lịch sử.'',1;
UPDATE c SET ma_san_pham=NULL FROM dbo.chi_tiet_hoa_don c WHERE ma_san_pham IS NOT NULL
 AND NOT EXISTS(SELECT 1 FROM dbo.san_pham p WHERE p.ma_san_pham=c.ma_san_pham);
ALTER TABLE dbo.chi_tiet_doi_tra ADD CONSTRAINT FK_chi_tiet_doi_tra_hoa_don
 FOREIGN KEY(ma_hoa_don) REFERENCES dbo.hoa_don(ma_hoa_don);
ALTER TABLE dbo.chi_tiet_doi_tra ADD CONSTRAINT FK_chi_tiet_doi_tra_san_pham
 FOREIGN KEY(ma_san_pham) REFERENCES dbo.san_pham(ma_san_pham);

';
EXEC sys.sp_executesql N'-- Dòng hàng có thể là sản phẩm hoặc dịch vụ; không dùng mã sản phẩm giả cho dịch vụ.
ALTER TABLE dbo.chi_tiet_hoa_don ADD CONSTRAINT CK_dong_hoa_don_nguon CHECK
 ((ma_san_pham IS NOT NULL) OR (ma_dich_vu IS NOT NULL AND LEN(LTRIM(RTRIM(ma_dich_vu)))>0));
ALTER TABLE dbo.chi_tiet_hoa_don ADD CONSTRAINT FK_dong_hoa_don_san_pham
 FOREIGN KEY(ma_san_pham) REFERENCES dbo.san_pham(ma_san_pham);
CREATE UNIQUE INDEX UX_dong_hoa_don_san_pham ON dbo.chi_tiet_hoa_don(ma_hoa_don,ma_san_pham)
 WHERE ma_san_pham IS NOT NULL;
CREATE TABLE dbo.[phan_bo_lo_hoa_don] (
 ma_dong BIGINT NOT NULL,
 ma_lo VARCHAR(40) NOT NULL,
 so_luong INT NOT NULL CHECK(so_luong>0),
 gia_von DECIMAL(18,2) NOT NULL DEFAULT(0) CHECK(gia_von>=0),
 CONSTRAINT PK_phan_bo_lo_hoa_don PRIMARY KEY(ma_dong,ma_lo),
 CONSTRAINT FK_phan_bo_dong FOREIGN KEY(ma_dong) REFERENCES dbo.chi_tiet_hoa_don(ma_dong),
 CONSTRAINT FK_phan_bo_lo FOREIGN KEY(ma_lo) REFERENCES dbo.lo_hang(ma_lo)
);
CREATE INDEX IX_phan_bo_lo ON dbo.phan_bo_lo_hoa_don(ma_lo) INCLUDE(so_luong);
CREATE TABLE dbo.[chi_tiet_phieu_spa] (
 ma_chi_tiet BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
 ma_phieu VARCHAR(30) NOT NULL,
 ma_goi VARCHAR(30) NULL,
 ten_dich_vu NVARCHAR(1000) NOT NULL,
 don_gia DECIMAL(18,2) NOT NULL CHECK(don_gia>=0),
 so_luong INT NOT NULL CHECK(so_luong>0),
 can_doi_chieu BIT NOT NULL DEFAULT(0),
 CONSTRAINT FK_chi_tiet_spa_phieu FOREIGN KEY(ma_phieu) REFERENCES dbo.phieu_tiep_nhan_spa(ma_phieu),
 CONSTRAINT FK_chi_tiet_spa_goi FOREIGN KEY(ma_goi) REFERENCES dbo.goi_dich_vu_spa(ma_goi)
);
CREATE INDEX IX_chi_tiet_spa_phieu ON dbo.chi_tiet_phieu_spa(ma_phieu,ma_chi_tiet);
CREATE TABLE dbo.[doi_chieu_du_lieu] (
 loai VARCHAR(40) NOT NULL,
 ma_ban_ghi VARCHAR(80) NOT NULL,
 ly_do NVARCHAR(1000) NOT NULL,
 tao_luc DATETIME2 NOT NULL DEFAULT(SYSDATETIME()),
 CONSTRAINT PK_doi_chieu_du_lieu PRIMARY KEY(loai,ma_ban_ghi)
);

';
EXEC sys.sp_executesql N'-- Không tự dựng phân bổ nhiều lô đã mất. Chặn hủy/đổi cho đến khi được đối chiếu.
INSERT dbo.doi_chieu_du_lieu(loai,ma_ban_ghi,ly_do)
 SELECT ''PHAN_BO_LO'',CONVERT(varchar(80),ma_dong),N''Dòng lịch sử chưa có phân bổ lô xác thực.''
 FROM dbo.chi_tiet_hoa_don c JOIN dbo.hoa_don h ON h.ma_hoa_don=c.ma_hoa_don
 WHERE c.ma_san_pham IS NOT NULL AND h.trang_thai=''DA_THANH_TOAN'';
INSERT dbo.chi_tiet_phieu_spa(ma_phieu,ma_goi,ten_dich_vu,don_gia,so_luong,can_doi_chieu)
 SELECT p.ma_phieu,p.ma_goi,COALESCE(p.mo_ta_dich_vu,g.ten_goi,N''Dịch vụ Spa''),p.tong_tien,1,
 CASE WHEN p.mo_ta_dich_vu LIKE N''%;%'' THEN 1 ELSE 0 END
 FROM dbo.phieu_tiep_nhan_spa p LEFT JOIN dbo.goi_dich_vu_spa g ON g.ma_goi=p.ma_goi
 WHERE p.ma_goi IS NOT NULL OR p.tong_tien>0;
UPDATE dbo.cai_dat SET gia_tri=''20261124'',ngay_cap_nhat=SYSDATETIME() WHERE ma_cai_dat=''PHIEN_BAN_CSDL'';
';
        PRINT N'Đã nâng cấp lên 20261124, giữ dữ liệu hiện có. Tiếp tục chạy 002_sample_data.sql.';
    END
    ELSE IF @phienBan=N'20261201' PRINT N'Schema 20261201 đã sẵn sàng; không thay đổi dữ liệu.';
    IF @phienBan IS NULL OR @phienBan IN (N'20261106',N'20261124')
    BEGIN
EXEC sys.sp_executesql N'
-- Khóa mượn cho dòng hóa đơn đa loại: hóa đơn + hạng mục trong danh mục chung.
IF EXISTS(SELECT 1 FROM dbo.san_pham p JOIN dbo.goi_dich_vu_spa g ON g.ma_goi=p.ma_san_pham)
 OR EXISTS(SELECT 1 FROM dbo.san_pham WHERE ma_san_pham=''HOTEL-ROOM'')
 OR EXISTS(SELECT 1 FROM dbo.goi_dich_vu_spa WHERE ma_goi=''HOTEL-ROOM'')
 THROW 51000,N''Mã sản phẩm/gói dịch vụ bị trùng không gian mã hạng mục.'',1;
CREATE TABLE dbo.[hang_muc_thanh_toan] (
 ma_hang_muc VARCHAR(30) NOT NULL,
 ma_san_pham VARCHAR(30) NULL,
 ma_goi VARCHAR(30) NULL,
 loai VARCHAR(10) NOT NULL,
 CONSTRAINT PK_hang_muc_thanh_toan PRIMARY KEY(ma_hang_muc),
 CONSTRAINT UQ_hang_muc_san_pham UNIQUE(ma_hang_muc,ma_san_pham),
 CONSTRAINT FK_hang_muc_san_pham FOREIGN KEY(ma_san_pham) REFERENCES dbo.san_pham(ma_san_pham),
 CONSTRAINT FK_hang_muc_goi FOREIGN KEY(ma_goi) REFERENCES dbo.goi_dich_vu_spa(ma_goi),
 CONSTRAINT CK_hang_muc_nguon CHECK(
  (loai=''SAN_PHAM'' AND ma_san_pham IS NOT NULL AND ma_hang_muc=ma_san_pham AND ma_goi IS NULL)
  OR (loai=''SPA'' AND ma_goi IS NOT NULL AND ma_hang_muc=ma_goi AND ma_san_pham IS NULL)
  OR (loai=''HOTEL'' AND ma_hang_muc=''HOTEL-ROOM'' AND ma_san_pham IS NULL AND ma_goi IS NULL))
);
INSERT dbo.hang_muc_thanh_toan SELECT ma_san_pham,ma_san_pham,NULL,''SAN_PHAM'' FROM dbo.san_pham;
INSERT dbo.hang_muc_thanh_toan SELECT ma_goi,NULL,ma_goi,''SPA'' FROM dbo.goi_dich_vu_spa;
IF EXISTS(SELECT 1 FROM dbo.chi_tiet_hoa_don WHERE ma_san_pham IS NULL AND ma_dich_vu=''HOTEL-ROOM'')
 INSERT dbo.hang_muc_thanh_toan VALUES(''HOTEL-ROOM'',NULL,NULL,''HOTEL'');

IF EXISTS(SELECT 1 FROM dbo.chi_tiet_hoa_don c WHERE NOT EXISTS(
 SELECT 1 FROM dbo.hang_muc_thanh_toan h
 WHERE h.ma_hang_muc=COALESCE(c.ma_san_pham,NULLIF(c.ma_dich_vu,''''))))
 THROW 51000,N''Dòng hóa đơn lịch sử thiếu mã sản phẩm/gói dịch vụ xác thực. Cần đối chiếu trước khi chuyển khóa.'',1;
IF EXISTS(SELECT 1 FROM dbo.chi_tiet_phieu_spa WHERE ma_goi IS NULL)
 THROW 51000,N''Chi tiết Spa lịch sử thiếu mã gói. Cần đối chiếu trước khi chuyển khóa.'',1;
-- Không tự đổi đơn giá/tên/thuế lịch sử để gộp hai dòng khác nhau.
IF EXISTS(SELECT 1 FROM dbo.chi_tiet_hoa_don
 GROUP BY ma_hoa_don,COALESCE(ma_san_pham,NULLIF(ma_dich_vu,''''))
 HAVING MIN(don_gia)<>MAX(don_gia) OR MIN(thue_gtgt)<>MAX(thue_gtgt)
 OR COUNT(DISTINCT CONVERT(varbinary(360),COALESCE(ten_hang,N'''')))>1
 OR SUM(CONVERT(bigint,so_luong))>2147483647)
 THROW 51000,N''Dòng hóa đơn cùng hạng mục khác giá/tên/thuế hoặc vượt số lượng. Cần đối chiếu, không tự sửa lịch sử.'',1;
IF EXISTS(SELECT 1 FROM dbo.chi_tiet_phieu_spa GROUP BY ma_phieu,ma_goi
 HAVING MIN(don_gia)<>MAX(don_gia)
 OR COUNT(DISTINCT CONVERT(varbinary(2000),ten_dich_vu))>1
 OR SUM(CONVERT(bigint,so_luong))>2147483647)
 THROW 51000,N''Gói Spa trùng nhưng khác giá/tên hoặc vượt số lượng. Cần đối chiếu trước khi chuyển khóa.'',1;

SELECT ma_hoa_don,CONVERT(varchar(40),COALESCE(ma_san_pham,NULLIF(ma_dich_vu,''''))) ma_hang_muc,
 MAX(ma_san_pham) ma_san_pham,MAX(ma_lo) ma_lo,CONVERT(int,SUM(CONVERT(bigint,so_luong))) so_luong,
 MAX(don_gia) don_gia,SUM(giam_gia) giam_gia,MAX(thue_gtgt) thue_gtgt,
 MAX(ma_dich_vu) ma_dich_vu,MAX(ten_hang) ten_hang
INTO #dong_hoa_don_ghep FROM dbo.chi_tiet_hoa_don
GROUP BY ma_hoa_don,COALESCE(ma_san_pham,NULLIF(ma_dich_vu,''''));
SELECT c.ma_hoa_don,CONVERT(varchar(40),COALESCE(c.ma_san_pham,NULLIF(c.ma_dich_vu,''''))) ma_hang_muc,
 a.ma_lo,a.so_luong,a.gia_von
INTO #phan_bo_ghep FROM dbo.phan_bo_lo_hoa_don a JOIN dbo.chi_tiet_hoa_don c ON c.ma_dong=a.ma_dong;
SELECT ma_phieu,ma_goi,MAX(ten_dich_vu) ten_dich_vu,MAX(don_gia) don_gia,
 CONVERT(int,SUM(CONVERT(bigint,so_luong))) so_luong,CONVERT(bit,MAX(CONVERT(int,can_doi_chieu))) can_doi_chieu
INTO #spa_ghep FROM dbo.chi_tiet_phieu_spa GROUP BY ma_phieu,ma_goi;
ALTER TABLE dbo.doi_chieu_du_lieu ALTER COLUMN ma_ban_ghi VARCHAR(200) NOT NULL;
UPDATE d SET ma_ban_ghi=c.ma_hoa_don+''|''+COALESCE(c.ma_san_pham,NULLIF(c.ma_dich_vu,''''))
FROM dbo.doi_chieu_du_lieu d JOIN dbo.chi_tiet_hoa_don c ON CONVERT(varchar(80),c.ma_dong)=d.ma_ban_ghi
WHERE d.loai=''PHAN_BO_LO'';
DROP TABLE dbo.phan_bo_lo_hoa_don;
DROP TABLE dbo.chi_tiet_hoa_don;
DROP TABLE dbo.chi_tiet_phieu_spa;
EXEC sys.sp_executesql N''
CREATE TABLE dbo.[chi_tiet_hoa_don] (
 ma_hoa_don VARCHAR(40) NOT NULL,
 ma_hang_muc VARCHAR(30) NOT NULL,
 ma_san_pham VARCHAR(30) NULL,
 ma_lo VARCHAR(40) NULL,
 so_luong INT NOT NULL,
 don_gia DECIMAL(18,2) NOT NULL,
 giam_gia DECIMAL(18,2) NOT NULL DEFAULT(0),
 thue_gtgt DECIMAL(5,2) NOT NULL DEFAULT(0),
 ma_dich_vu VARCHAR(40) NULL,
 ten_hang NVARCHAR(180) NULL,
 thanh_tien AS ((so_luong*don_gia)-giam_gia),
 CONSTRAINT PK_chi_tiet_hoa_don PRIMARY KEY(ma_hoa_don,ma_hang_muc),
 CONSTRAINT FK_dong_hoa_don_hoa_don FOREIGN KEY(ma_hoa_don) REFERENCES dbo.hoa_don(ma_hoa_don),
 CONSTRAINT FK_dong_hoa_don_hang_muc FOREIGN KEY(ma_hang_muc) REFERENCES dbo.hang_muc_thanh_toan(ma_hang_muc),
 CONSTRAINT FK_dong_hoa_don_san_pham FOREIGN KEY(ma_san_pham) REFERENCES dbo.san_pham(ma_san_pham),
 CONSTRAINT FK_dong_hang_muc_san_pham FOREIGN KEY(ma_hang_muc,ma_san_pham)
  REFERENCES dbo.hang_muc_thanh_toan(ma_hang_muc,ma_san_pham),
 CONSTRAINT FK_chi_tiet_hoa_don_lo_hang FOREIGN KEY(ma_lo) REFERENCES dbo.lo_hang(ma_lo),
 CONSTRAINT CK_dong_hoa_don_nguon CHECK(
  (ma_san_pham IS NOT NULL AND ma_hang_muc=ma_san_pham)
  OR (ma_san_pham IS NULL AND ma_dich_vu IS NOT NULL AND ma_hang_muc=ma_dich_vu)),
 CONSTRAINT CK_chi_tiet_hoa_don_1 CHECK(giam_gia>=0),
 CONSTRAINT CK_chi_tiet_hoa_don_2 CHECK(so_luong>0),
 CONSTRAINT CK_chi_tiet_hoa_don_gia CHECK(don_gia>=0)
);
CREATE UNIQUE INDEX UX_lo_hang_san_pham_ma ON dbo.lo_hang(ma_san_pham,ma_lo);
CREATE TABLE dbo.[phan_bo_lo_hoa_don] (
 ma_hoa_don VARCHAR(40) NOT NULL,
 ma_hang_muc VARCHAR(30) NOT NULL,
 ma_lo VARCHAR(40) NOT NULL,
 so_luong INT NOT NULL CHECK(so_luong>0),
 gia_von DECIMAL(18,2) NOT NULL DEFAULT(0) CHECK(gia_von>=0),
 CONSTRAINT PK_phan_bo_lo_hoa_don PRIMARY KEY(ma_hoa_don,ma_hang_muc,ma_lo),
 CONSTRAINT FK_phan_bo_dong FOREIGN KEY(ma_hoa_don,ma_hang_muc)
  REFERENCES dbo.chi_tiet_hoa_don(ma_hoa_don,ma_hang_muc),
 CONSTRAINT FK_phan_bo_lo FOREIGN KEY(ma_hang_muc,ma_lo) REFERENCES dbo.lo_hang(ma_san_pham,ma_lo)
);
CREATE INDEX IX_phan_bo_lo ON dbo.phan_bo_lo_hoa_don(ma_lo) INCLUDE(so_luong);
CREATE TABLE dbo.[chi_tiet_phieu_spa] (
 ma_phieu VARCHAR(30) NOT NULL,
 ma_goi VARCHAR(30) NOT NULL,
 ten_dich_vu NVARCHAR(1000) NOT NULL,
 don_gia DECIMAL(18,2) NOT NULL CHECK(don_gia>=0),
 so_luong INT NOT NULL CHECK(so_luong>0),
 can_doi_chieu BIT NOT NULL DEFAULT(0),
 CONSTRAINT PK_chi_tiet_phieu_spa PRIMARY KEY(ma_phieu,ma_goi),
 CONSTRAINT FK_chi_tiet_spa_phieu FOREIGN KEY(ma_phieu) REFERENCES dbo.phieu_tiep_nhan_spa(ma_phieu),
 CONSTRAINT FK_chi_tiet_spa_goi FOREIGN KEY(ma_goi) REFERENCES dbo.goi_dich_vu_spa(ma_goi)
);
'';
EXEC sys.sp_executesql N''
INSERT dbo.chi_tiet_hoa_don(ma_hoa_don,ma_hang_muc,ma_san_pham,ma_lo,so_luong,don_gia,giam_gia,thue_gtgt,ma_dich_vu,ten_hang)
 SELECT ma_hoa_don,ma_hang_muc,ma_san_pham,ma_lo,so_luong,don_gia,giam_gia,thue_gtgt,ma_dich_vu,ten_hang FROM #dong_hoa_don_ghep;
INSERT dbo.phan_bo_lo_hoa_don SELECT ma_hoa_don,ma_hang_muc,ma_lo,so_luong,gia_von FROM #phan_bo_ghep;
INSERT dbo.chi_tiet_phieu_spa SELECT ma_phieu,ma_goi,ten_dich_vu,don_gia,so_luong,can_doi_chieu FROM #spa_ghep;
ALTER TABLE dbo.chi_tiet_doi_tra ADD CONSTRAINT FK_doi_tra_dong_hoa_don
 FOREIGN KEY(ma_hoa_don,ma_san_pham) REFERENCES dbo.chi_tiet_hoa_don(ma_hoa_don,ma_hang_muc);
UPDATE dbo.cai_dat SET gia_tri=''''20261201'''',ngay_cap_nhat=SYSDATETIME() WHERE ma_cai_dat=''''PHIEN_BAN_CSDL'''';
'';
';
        PRINT N'Đã chuyển sang khóa ghép 20261201, giữ giá và số lượng lịch sử.';
    END;
    COMMIT TRANSACTION;
    EXEC sys.sp_releaseapplock @Resource=N'PetStation.SchemaSetup',@LockOwner='Session';
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    IF @daKhoa=1 EXEC sys.sp_releaseapplock @Resource=N'PetStation.SchemaSetup',@LockOwner='Session';
    THROW;
END CATCH;
GO
