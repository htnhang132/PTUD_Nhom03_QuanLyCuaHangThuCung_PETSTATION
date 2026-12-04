package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.layGiaTriDon;
import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dto.GioHang;
import com.petstation.service.banhang.GioHangService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class SpaSQLTest extends HoTroSQLServer {

    @Test
    void themLaiGoiSpaTangSoLuongVaGiuGiaCu() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    capNhat(
                            "UPDATE goi_dich_vu_spa SET bang_gia='DOG:0-100:900000' WHERE ma_goi=?",
                            goi1);
                    spa.themDichVuSpa(ma, goi1);
                    assertThat(spa.layPhieuSpaChiTiet(ma)).hasSize(2);
                    var dong =
                            spa.layPhieuSpaChiTiet(ma).stream()
                                    .filter(d -> goi1.equals(d.getMaGoi()))
                                    .findFirst()
                                    .orElseThrow();
                    assertThat(dong.getSoLuong()).isEqualTo(2);
                    assertThat(dong.getDonGia()).isEqualTo(150000);
                    assertThat(
                                    laySo(
                                            "SELECT tong_tien FROM phieu_tiep_nhan_spa WHERE"
                                                    + " ma_phieu=?",
                                            ma))
                            .isEqualTo(500000);
                });
    }

    @Test
    void xoaGoiSpaTheoKhoaDuDanhSachDaThemDongPhiaTruoc() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    String goiMoi = "A" + nv;
                    capNhat(
                            "INSERT goi_dich_vu_spa(ma_goi,ten_goi,thoi_gian_du_kien,bang_gia)"
                                    + " VALUES(?,?,30,'DOG:0-100:50000')",
                            goiMoi,
                            "Extra " + nv);
                    spa.themDichVuSpa(ma, goiMoi);
                    spa.xoaDichVuSpa(ma, goi1);
                    assertThat(spa.layPhieuSpaChiTiet(ma))
                            .extracting(d -> d.getMaGoi())
                            .containsExactly(goiMoi, goi2);
                });
    }

    @Test
    void spaLuuTungDichVuVaGiaSnapshot() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    capNhat(
                            "UPDATE goi_dich_vu_spa SET ten_goi=?,bang_gia='DOG:0-100:900000' WHERE"
                                    + " ma_goi=?",
                            "Changed " + ma,
                            goi1);
                    var rows = spa.layPhieuSpaChiTiet(ma);
                    assertThat(rows).hasSize(2);
                    assertThat(rows)
                            .extracting(v -> v.getDonGia())
                            .containsExactly(150000L, 200000L);
                    assertThat(rows.get(0).getTenDichVu()).startsWith("Bath ");
                });
    }

    @Test
    void xoaDichVuKhongDinhGiaLaiDichVuCon() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    capNhat(
                            "UPDATE goi_dich_vu_spa SET bang_gia='DOG:0-100:900000' WHERE ma_goi=?",
                            goi2);
                    spa.xoaDichVuSpa(ma, goi1);
                    assertThat(spa.layPhieuSpaChiTiet(ma))
                            .singleElement()
                            .satisfies(v -> assertThat(v.getDonGia()).isEqualTo(200000));
                    assertThat(
                                    laySo(
                                            "SELECT tong_tien FROM phieu_tiep_nhan_spa WHERE"
                                                    + " ma_phieu=?",
                                            ma))
                            .isEqualTo(200000);
                });
    }

    @Test
    void khongXoaDichVuCuoiCung() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    spa.xoaDichVuSpa(ma, goi1);
                    assertThatThrownBy(() -> spa.xoaDichVuSpa(ma, goi1))
                            .hasMessageContaining("ít nhất");
                });
    }

    @Test
    void thanhToanSpaNhieuDongKhongCanSanPhamGia() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    spa.layTrangThaiSpa(ma, "DANG_THUC_HIEN");
                    spa.layTrangThaiSpa(ma, "HOAN_TAT");
                    GioHang g = new GioHangService().tao();
                    banHang.quyetToan("SPA", ma, g);
                    String hd = thu(g);
                    assertThat(
                                    laySo(
                                            "SELECT COUNT(*) FROM chi_tiet_hoa_don WHERE"
                                                    + " ma_hoa_don=? AND ma_san_pham IS NULL",
                                            hd))
                            .isEqualTo(2);
                    assertThat(
                                    layGiaTriDon(
                                            "SELECT trang_thai FROM phieu_tiep_nhan_spa WHERE"
                                                    + " ma_phieu=?",
                                            ma))
                            .isEqualTo("DA_THANH_TOAN");
                });
    }

    @Test
    void khongSuaDichVuSauThanhToan() {
        tinhHuong(
                () -> {
                    String ma = phieuSpa();
                    spa.layTrangThaiSpa(ma, "DANG_THUC_HIEN");
                    spa.layTrangThaiSpa(ma, "HOAN_TAT");
                    assertThatThrownBy(() -> spa.themDichVuSpa(ma, goi1))
                            .isInstanceOf(IllegalArgumentException.class);
                });
    }
}
