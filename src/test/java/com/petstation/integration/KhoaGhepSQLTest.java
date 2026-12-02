package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.layGiaTriDon;
import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class KhoaGhepSQLTest extends HoTroSQLServer {

    @Test
    void khoaChiTietMuonTuBangChaKhongConIdentity() {
        assertThat(cacCotKhoa("chi_tiet_hoa_don")).isEqualTo("ma_hoa_don,ma_hang_muc");
        assertThat(cacCotKhoa("chi_tiet_phieu_spa")).isEqualTo("ma_phieu,ma_goi");
        assertThat(cacCotKhoa("phan_bo_lo_hoa_don")).isEqualTo("ma_hoa_don,ma_hang_muc,ma_lo");
        assertThat(
                        laySo(
                                "SELECT COUNT(*) FROM sys.columns WHERE object_id IN"
                                    + " (OBJECT_ID('chi_tiet_hoa_don'),OBJECT_ID('chi_tiet_phieu_spa'))"
                                    + " AND (is_identity=1 OR name IN ('ma_dong','ma_chi_tiet'))"))
                .isZero();
    }

    private String cacCotKhoa(String bang) {
        return String.valueOf(
                layGiaTriDon(
                        "SELECT STRING_AGG(c.name,',') WITHIN GROUP(ORDER BY i.key_ordinal) FROM"
                                + " sys.key_constraints k JOIN sys.index_columns i ON"
                                + " i.object_id=k.parent_object_id AND i.index_id=k.unique_index_id"
                                + " JOIN sys.columns c ON c.object_id=i.object_id AND"
                                + " c.column_id=i.column_id WHERE k.type='PK' AND"
                                + " k.parent_object_id=OBJECT_ID(?)",
                        bang));
    }

    @Test
    void cungHangMucTrenMotHoaDonBiKhoaGhepChan() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(1));
                    assertThatThrownBy(
                                    () ->
                                            capNhat(
                                                    "INSERT"
                                                        + " chi_tiet_hoa_don(ma_hoa_don,ma_hang_muc,ma_san_pham,so_luong,don_gia)"
                                                        + " VALUES(?,?,?,1,100000)",
                                                    hd,
                                                    sp,
                                                    sp))
                            .isInstanceOf(RuntimeException.class);
                });
    }

    @Test
    void hangMucKhongCoTrongDanhMucBiFkChan() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(1));
                    assertThatThrownBy(
                                    () ->
                                            capNhat(
                                                    "INSERT"
                                                        + " chi_tiet_hoa_don(ma_hoa_don,ma_hang_muc,ma_dich_vu,so_luong,don_gia)"
                                                        + " VALUES(?,'KHONG_CO','KHONG_CO',1,100000)",
                                                    hd))
                            .isInstanceOf(RuntimeException.class);
                });
    }

    @Test
    void phanBoLoKhacSanPhamBiFkChan() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(1));
                    String spKhac = "K" + sp;
                    String loKhac = "K" + lo1;
                    capNhat(
                            "INSERT san_pham(ma_san_pham,ten,nhom_hang,don_vi_tinh,gia_ban)"
                                    + " VALUES(?,?,N'Phụ kiện',N'Cái',100000)",
                            spKhac,
                            "Khác " + nv);
                    capNhat(
                            "INSERT lo_hang(ma_lo,ma_san_pham,so_lo,so_luong_ton) VALUES(?,?,?,1)",
                            loKhac,
                            spKhac,
                            loKhac);
                    assertThatThrownBy(
                                    () ->
                                            capNhat(
                                                    "INSERT"
                                                        + " phan_bo_lo_hoa_don(ma_hoa_don,ma_hang_muc,ma_lo,so_luong,gia_von)"
                                                        + " VALUES(?,?,?,1,1)",
                                                    hd,
                                                    sp,
                                                    loKhac))
                            .isInstanceOf(RuntimeException.class);
                });
    }

    @Test
    void maSanPhamKhongTonTaiBiFkChan() {
        tinhHuong(
                () -> {
                    assertThatThrownBy(
                                    () ->
                                            capNhat(
                                                    "INSERT"
                                                        + " chi_tiet_hoa_don(ma_hoa_don,ma_hang_muc,ma_san_pham,so_luong,don_gia)"
                                                        + " VALUES('MISSING','MISSING','MISSING',1,1)"))
                            .isInstanceOf(RuntimeException.class);
                });
    }
}
