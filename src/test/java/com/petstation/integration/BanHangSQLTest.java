package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.layGiaTriDon;
import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dao.banhang.impl.PhieuDoiTraDAOImpl;
import com.petstation.dto.GioHang;
import com.petstation.model.chung.LoaiNghiepVu;
import com.petstation.model.chung.Quyen;
import com.petstation.service.banhang.BanHangService;
import com.petstation.service.banhang.GioHangService;
import com.petstation.service.chung.NghiepVuService;
import com.petstation.service.kho.KiemKeService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.EnumSet;
import java.util.List;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class BanHangSQLTest extends HoTroSQLServer {

    @Test
    void kiemKeTuChoiSoSoSachCu() {
        tinhHuong(
                () -> {
                    int ton =
                            ((Number)
                                            layGiaTriDon(
                                                    "SELECT so_luong_ton FROM lo_hang WHERE"
                                                            + " ma_lo=?",
                                                    lo1))
                                    .intValue();
                    KiemKeService.DongKiemKe dong =
                            new KiemKeService.DongKiemKe(
                                    lo1, sp, "Hàng thử", "", "Lô thử", null, ton, ton, "");
                    capNhat("UPDATE lo_hang SET so_luong_ton=so_luong_ton+1 WHERE ma_lo=?", lo1);
                    assertThatThrownBy(
                                    () ->
                                            new KiemKeService()
                                                    .lapBienBanKiemKe("Đếm thử", List.of(dong)))
                            .isInstanceOf(IllegalStateException.class)
                            .hasMessageContaining("đã thay đổi");
                });
    }

    @Test
    void thanhToanSanPhamPhanBoHaiLo() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(5));
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo1))
                            .isZero();
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo2))
                            .isEqualTo(5);
                    assertThat(
                                    laySo(
                                            "SELECT SUM(a.so_luong) FROM phan_bo_lo_hoa_don a JOIN"
                                                + " chi_tiet_hoa_don c ON c.ma_hoa_don=a.ma_hoa_don"
                                                + " AND c.ma_hang_muc=a.ma_hang_muc WHERE"
                                                + " c.ma_hoa_don=?",
                                            hd))
                            .isEqualTo(5);
                });
    }

    @Test
    void huyHoaDonHoanDungTungLo() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(5));
                    banHang.huyHoaDon(hd);
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo1))
                            .isEqualTo(2);
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo2))
                            .isEqualTo(8);
                });
    }

    @Test
    void thuLapKhongTruTonLanHai() {
        tinhHuong(
                () -> {
                    GioHang g = gio(5);
                    String hd = thu(g);
                    assertThat(thu(g)).isEqualTo(hd);
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo2))
                            .isEqualTo(5);
                });
    }

    @Test
    void thieuTonRollbackHoaDonVaVoucher() {
        tinhHuong(
                () -> {
                    GioHang g = gio(11);
                    assertThat(g.apDungVoucher(vc)).isNull();
                    assertThatThrownBy(() -> thu(g)).isInstanceOf(IllegalStateException.class);
                    assertThat(
                                    laySo(
                                            "SELECT COUNT(*) FROM hoa_don WHERE idempotency_key=?",
                                            g.getKhoaThanhToan()))
                            .isZero();
                    assertThat(laySo("SELECT da_dung FROM voucher WHERE ma_voucher=?", vc))
                            .isZero();
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo1))
                            .isEqualTo(2);
                });
    }

    @Test
    void giaThayDoiChanThanhToan() {
        tinhHuong(
                () -> {
                    GioHang g = gio(1);
                    capNhat("UPDATE san_pham SET gia_ban=130000 WHERE ma_san_pham=?", sp);
                    assertThatThrownBy(() -> thu(g))
                            .isInstanceOf(IllegalArgumentException.class)
                            .hasMessageContaining("Giá");
                });
    }

    @Test
    void loHetHanKhongDuocBan() {
        tinhHuong(
                () -> {
                    capNhat(
                            "UPDATE lo_hang SET han_su_dung=DATEADD(day,-1,GETDATE()) WHERE"
                                    + " ma_lo=?",
                            lo1);
                    thu(gio(3));
                    assertThat(laySo("SELECT so_luong_ton FROM lo_hang WHERE ma_lo=?", lo1))
                            .isEqualTo(2);
                });
    }

    @Test
    void doiHangDocDungSoLuongTungLo() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(5));
                    var lo = new PhieuDoiTraDAOImpl().laySoLuongLoConDuocDoi(hd, sp);
                    assertThat(lo).extracting(v -> v.getSoLuongTon()).containsExactly(2, 3);
                });
    }

    @Test
    void huyChanDongLichSuChuaDoiChieu() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(5));
                    capNhat(
                            "DELETE a FROM phan_bo_lo_hoa_don a JOIN chi_tiet_hoa_don c ON"
                                + " c.ma_hoa_don=a.ma_hoa_don AND c.ma_hang_muc=a.ma_hang_muc WHERE"
                                + " c.ma_hoa_don=?",
                            hd);
                    assertThatThrownBy(() -> banHang.huyHoaDon(hd))
                            .hasMessageContaining("đối chiếu");
                    assertThatThrownBy(
                                    () -> new PhieuDoiTraDAOImpl().laySoLuongLoConDuocDoi(hd, sp))
                            .hasMessageContaining("đối chiếu");
                });
    }

    @Test
    void donTreoLuuBenGhiChuVaVoucher() {
        tinhHuong(
                () -> {
                    GioHang g = gio(2);
                    g.setGhiChu("Khách quay lại lúc 17 giờ");
                    assertThat(g.apDungVoucher(vc)).isNull();
                    String ma = banHang.treo(g);
                    GioHang moi = new GioHangService().tao();
                    new BanHangService().moLai(ma, moi);
                    assertThat(moi.getGhiChu()).isEqualTo(g.getGhiChu());
                    assertThat(moi.getMaVoucher()).isEqualTo(vc);
                    assertThat(moi.getCacDong()).hasSize(1);
                });
    }

    @Test
    void khongDocKhoKhiChiCoQuyenSpa() {
        tinhHuong(
                () -> {
                    datPhien(EnumSet.of(Quyen.QUAN_LY_SPA));
                    assertThatThrownBy(
                                    () ->
                                            new NghiepVuService()
                                                    .layCacDong(LoaiNghiepVu.PHIEU_NHAP_KHO))
                            .isInstanceOf(SecurityException.class);
                });
    }

    @Test
    void thanhToanKhongQuyenBiTuChoi() {
        tinhHuong(
                () -> {
                    GioHang g = gio(1);
                    datPhien(EnumSet.of(Quyen.BAN_HANG));
                    assertThatThrownBy(() -> thu(g)).isInstanceOf(SecurityException.class);
                });
    }

    @Test
    void khongThanhToanKhiDaDongCa() {
        tinhHuong(
                () -> {
                    GioHang g = gio(1);
                    capNhat(
                            "UPDATE phien_lam_viec SET trang_thai='DA_BAN_GIAO' WHERE"
                                    + " ma_nhan_vien=?",
                            nv);
                    assertThatThrownBy(() -> thu(g))
                            .isInstanceOf(IllegalArgumentException.class)
                            .hasMessageContaining("mở ca");
                });
    }
}
