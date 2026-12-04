package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class DuLieuMauSQLTest extends HoTroSQLServer {

    @Test
    void duLieuMauTonKhopChungTu() {
        assertThat(
                        laySo(
                                "SELECT COUNT(*) FROM lo_hang l WHERE l.so_luong_ton<>"
                                    + " COALESCE((SELECT SUM(c.so_luong) FROM chi_tiet_phieu_nhap c"
                                    + " JOIN phieu_nhap_kho p ON p.ma_phieu_nhap=c.ma_phieu_nhap"
                                    + " WHERE c.ma_lo=l.ma_lo AND"
                                    + " p.trang_thai='DA_NHAP'),0)-COALESCE((SELECT SUM(a.so_luong)"
                                    + " FROM phan_bo_lo_hoa_don a JOIN chi_tiet_hoa_don c ON"
                                    + " c.ma_hoa_don=a.ma_hoa_don AND c.ma_hang_muc=a.ma_hang_muc"
                                    + " JOIN hoa_don h ON h.ma_hoa_don=c.ma_hoa_don WHERE"
                                    + " a.ma_lo=l.ma_lo AND"
                                    + " h.trang_thai='DA_THANH_TOAN'),0)-COALESCE((SELECT"
                                    + " SUM(c.so_luong) FROM chi_tiet_phieu_xuat c JOIN"
                                    + " phieu_xuat_kho p ON p.ma_phieu_xuat=c.ma_phieu_xuat WHERE"
                                    + " c.ma_lo=l.ma_lo AND"
                                    + " p.trang_thai='DA_XUAT'),0)+COALESCE((SELECT SUM(c.so_luong)"
                                    + " FROM chi_tiet_doi_tra c JOIN phieu_doi_tra p ON"
                                    + " p.ma_phieu=c.ma_phieu WHERE c.ma_lo=l.ma_lo AND"
                                    + " p.trang_thai='HOAN_TAT'),0)+COALESCE((SELECT"
                                    + " SUM(c.chenh_lech) FROM chi_tiet_kiem_ke c JOIN"
                                    + " bien_ban_kiem_ke p ON p.ma_bien_ban=c.ma_bien_ban WHERE"
                                    + " c.ma_lo=l.ma_lo AND p.trang_thai='DA_DUYET'),0)"))
                .isZero();
    }

    @Test
    void duLieuMauTienCocKhopLichSu() {
        assertThat(
                        laySo(
                                "SELECT COUNT(*) FROM hop_dong_luu_tru h WHERE"
                                        + " h.tien_coc<>COALESCE((SELECT SUM(c.so_tien) FROM"
                                        + " lich_su_thu_coc_hotel c WHERE"
                                        + " c.ma_hop_dong=h.ma_hop_dong),0)"))
                .isZero();
    }
}
