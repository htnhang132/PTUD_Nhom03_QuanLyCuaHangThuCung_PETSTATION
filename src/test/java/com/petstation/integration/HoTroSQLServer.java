package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.thucHienGiaoDich;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.database.CauHinhCSDL;
import com.petstation.database.KetNoiCSDL;
import com.petstation.database.ThaoTacSQL;
import com.petstation.dto.GioHang;
import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.PhuongThuc;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.service.banhang.BanHangService;
import com.petstation.service.banhang.GioHangService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.service.luutru.LuuTruService;
import com.petstation.service.spa.LapPhieuSpaService;
import com.petstation.service.spa.SpaService;

import org.junit.jupiter.api.BeforeAll;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Dữ liệu mẫu dùng chung; mọi tình huống luôn rollback và đóng phiên. */
abstract class HoTroSQLServer {

    protected final BanHangService banHang = new BanHangService();

    protected final SpaService spa = new SpaService();

    protected final LuuTruService hotel = new LuuTruService();

    protected String nv, kh, sp, lo1, lo2, thu, goi1, goi2, phong, vc;

    @BeforeAll
    protected static void cauHinh() {
        CauHinhCSDL cfg = CauHinhCSDL.nap();
        assertThat(cfg.url())
                .containsPattern(
                        "(?i)databaseName=PetStationIntegrationTest(?:_[A-Za-z0-9]+)?(?:;|$)");
        ThaoTacSQL.cauHinh(new KetNoiCSDL(cfg));
    }

    protected void tinhHuong(Runnable kiemThu) {
        try {
            thucHienGiaoDich(
                    c -> {
                        taoDuLieuMau();
                        kiemThu.run();
                        throw new HoanTac();
                    });
        } catch (HoanTac duKien) {
            // Fixtures are rolled back, including successful nested service transactions.
        } finally {
            PhienDangNhapService.macDinh().datPhienDangNhap(null);
        }
    }

    protected void taoDuLieuMau() {
        String s = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        nv = "NV" + s;
        kh = "KH" + s;
        sp = "SP" + s;
        lo1 = "L1" + s;
        lo2 = "L2" + s;
        thu = "TC" + s;
        goi1 = "G1" + s;
        goi2 = "G2" + s;
        phong = "P" + s;
        vc = ("VC" + s).toUpperCase(Locale.ROOT);
        taoNhanVienVaCa(s);
        taoKhachHangVaTonKho(s);
        taoDichVuVaVoucher(s);
        datPhien(EnumSet.allOf(Quyen.class));
    }

    private void taoNhanVienVaCa(String s) {
        capNhat(
                "INSERT nhan_vien(ma_nhan_vien,ho_ten,so_dien_thoai,chuc_vu,ngay_vao_lam)"
                        + " VALUES(?,N'Test Manager',?,N'Cửa hàng trưởng',GETDATE())",
                nv,
                s);
        capNhat(
                "INSERT"
                    + " tai_khoan(ma_nhan_vien,ten_dang_nhap,mat_khau_hash,vai_tro,bat_buoc_doi_mat_khau)"
                    + " VALUES(?,?,?,'QUAN_LY_CUA_HANG',0)",
                nv,
                nv,
                "test-hash");
        capNhat(
                "INSERT"
                    + " phien_lam_viec(ma_phien,ma_nhan_vien,ma_ca,ten_ca,mo_luc,tien_dau_ca,trang_thai)"
                    + " VALUES(?,?,'CA01',N'Ca sáng',SYSDATETIME(),0,'DANG_MO')",
                "CA" + s,
                nv);
    }

    private void taoKhachHangVaTonKho(String s) {
        capNhat(
                "INSERT khach_hang(ma_khach_hang,ho_ten,so_dien_thoai,diem_tich_luy)"
                        + " VALUES(?,N'Test Customer',?,500)",
                kh,
                "0" + s);
        capNhat(
                "INSERT san_pham(ma_san_pham,ten,nhom_hang,don_vi_tinh,gia_ban,gia_nhap_gan_nhat)"
                        + " VALUES(?,?,N'Phụ kiện',N'Cái',120000,50000)",
                sp,
                "Test " + s);
        capNhat(
                "INSERT"
                    + " lo_hang(ma_lo,ma_san_pham,so_lo,ngay_nhap,han_su_dung,so_luong_nhap,so_luong_ton)"
                    + " VALUES(?,?,?,GETDATE(),DATEADD(day,30,GETDATE()),2,2)",
                lo1,
                sp,
                lo1);
        capNhat(
                "INSERT"
                    + " lo_hang(ma_lo,ma_san_pham,so_lo,ngay_nhap,han_su_dung,so_luong_nhap,so_luong_ton)"
                    + " VALUES(?,?,?,GETDATE(),DATEADD(day,60,GETDATE()),8,8)",
                lo2,
                sp,
                lo2);
    }

    private void taoDichVuVaVoucher(String s) {
        capNhat(
                "INSERT thu_cung(ma_thu_cung,ma_khach_hang,ten,loai,ngay_sinh,can_nang)"
                        + " VALUES(?,?,N'Test pet',N'Chó',DATEADD(year,-1,GETDATE()),4)",
                thu,
                kh);
        capNhat(
                "INSERT lich_su_tiem_phong(ma_thu_cung,ten_vaccine,ngay_tiem) VALUES(?,N'Mũi"
                        + " 1',DATEADD(day,-90,GETDATE())),(?,N'Mũi 2',DATEADD(day,-30,GETDATE()))",
                thu,
                thu);
        capNhat(
                "INSERT goi_dich_vu_spa(ma_goi,ten_goi,thoi_gian_du_kien,bang_gia)"
                        + " VALUES(?,?,45,'DOG:0-100:150000'),(?,?,30,'DOG:0-100:200000')",
                goi1,
                "Bath " + s,
                goi2,
                "Groom " + s);
        capNhat(
                "INSERT phong_hotel(ma_phong,loai_phong,gia_dem,suc_chua) VALUES(?,N'Tiêu"
                        + " chuẩn',200000,1)",
                phong);
        capNhat(
                "INSERT"
                    + " voucher(ma_voucher,menh_gia,hieu_luc_den,so_luong,ma_khach_hang,chi_ap_dung_spa)"
                    + " VALUES(?,10000,DATEADD(day,30,GETDATE()),1,?,0)",
                vc,
                kh);
    }

    protected void datPhien(EnumSet<Quyen> quyen) {
        TaiKhoan tk = new TaiKhoan(nv);
        tk.setVaiTro(VaiTro.QUAN_LY_CUA_HANG);
        PhienDangNhapService.macDinh()
                .datPhienDangNhap(new PhienDangNhap(tk, new NhanVien(nv), quyen));
    }

    protected GioHang gio(int soLuong) {
        GioHang g = new GioHangService().tao();
        g.setCacDong(List.of(new GioHang.DongHang(sp, "Test product", 120000, soLuong)));
        g.setKhachHang(kh, "Test Customer", 500);
        return g;
    }

    protected String thu(GioHang g) {
        g.xacNhanDaNhanTien(PhuongThuc.TIEN_MAT, true);
        return banHang.thanhToan(g, PhuongThuc.TIEN_MAT, g.tinhTong(), nv).getSoHoaDon();
    }

    protected String phieuSpa() {
        return new LapPhieuSpaService()
                .luuNhieuDichVu(thu, List.of(goi1, goi2), null, 4, "Bình thường", "", false);
    }

    private static final class HoanTac extends RuntimeException {}
}
