package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.layGiaTriDon;
import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dao.chung.impl.QuyTrinhDAOImpl;
import com.petstation.dto.GioHang;
import com.petstation.model.chung.PhuongThuc;
import com.petstation.service.banhang.GioHangService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.LocalDateTime;
import java.util.List;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class LuuTruSQLTest extends HoTroSQLServer {

    @Test
    void hotelChanHoSoKhongDatVaGiuNguyenPhongHopDongCoc() {
        for (String truongHop :
                List.of(
                        "THIEU_NGAY_SINH",
                        "CHUA_DU_TUOI",
                        "THIEU_MUI",
                        "MUI_MOI",
                        "CHUA_XAC_NHAN")) {
            tinhHuong(
                    () -> {
                        LocalDateTime batDau = LocalDateTime.now().minusMinutes(1);
                        String ma = hotel.giuPhong(thu, phong, batDau, batDau.plusDays(2), "");
                        hotel.thuCoc(ma, PhuongThuc.TIEN_MAT, 200000, 200000, "COC-HOSO");
                        switch (truongHop) {
                            case "THIEU_NGAY_SINH" ->
                                    capNhat(
                                            "UPDATE thu_cung SET ngay_sinh=NULL WHERE"
                                                    + " ma_thu_cung=?",
                                            thu);
                            case "CHUA_DU_TUOI" ->
                                    capNhat(
                                            "UPDATE thu_cung SET"
                                                    + " ngay_sinh=DATEADD(day,-20,GETDATE()) WHERE"
                                                    + " ma_thu_cung=?",
                                            thu);
                            case "THIEU_MUI" ->
                                    capNhat(
                                            "DELETE FROM lich_su_tiem_phong WHERE ma_thu_cung=?",
                                            thu);
                            case "MUI_MOI" ->
                                    capNhat(
                                            "UPDATE lich_su_tiem_phong SET"
                                                    + " ngay_tiem=DATEADD(day,-13,GETDATE()) WHERE"
                                                    + " ma_thu_cung=?",
                                            thu);
                            default -> {}
                        }
                        assertThatThrownBy(
                                        () ->
                                                hotel.kiemTraVao(
                                                        ma, !"CHUA_XAC_NHAN".equals(truongHop)))
                                .isInstanceOf(IllegalArgumentException.class);
                        assertThat(
                                        layGiaTriDon(
                                                "SELECT trang_thai FROM hop_dong_luu_tru WHERE"
                                                        + " ma_hop_dong=?",
                                                ma))
                                .isEqualTo("DA_DAT");
                        assertThat(
                                        layGiaTriDon(
                                                "SELECT trang_thai FROM phong_hotel WHERE"
                                                        + " ma_phong=?",
                                                phong))
                                .isEqualTo("TRONG");
                        assertThat(
                                        laySo(
                                                "SELECT tien_coc FROM hop_dong_luu_tru WHERE"
                                                        + " ma_hop_dong=?",
                                                ma))
                                .isEqualTo(200000);
                        assertThat(
                                        laySo(
                                                "SELECT COUNT(*) FROM nhat_ky_he_thong WHERE"
                                                    + " hanh_dong=N'Nhận phòng' AND ghi_chu LIKE ?",
                                                "%" + ma + "%"))
                                .isZero();
                    });
        }
    }

    @Test
    void hotelThuCocHaiLanVaKhongThuTrung() {
        tinhHuong(
                () -> {
                    LocalDateTime batDau = LocalDateTime.now().plusMinutes(1);
                    String ma = hotel.giuPhong(thu, phong, batDau, batDau.plusDays(2), "");
                    assertThat(new QuyTrinhDAOImpl().layLichPhong())
                            .anySatisfy(
                                    lich -> {
                                        assertThat(lich.getLichPhong().getHopDong().getMaHopDong())
                                                .isEqualTo(ma);
                                        assertThat(lich.getLichPhong().getHopDong().getGiaDem())
                                                .isEqualTo(200000L);
                                    });
                    hotel.thuCoc(ma, PhuongThuc.TIEN_MAT, 100000, 100000, "COC-1");
                    hotel.thuCoc(ma, PhuongThuc.TIEN_MAT, 100000, 100000, "COC-1");
                    hotel.thuCoc(ma, PhuongThuc.CHUYEN_KHOAN, 100000, 100000, "COC-2");
                    assertThat(
                                    laySo(
                                            "SELECT SUM(so_tien) FROM lich_su_thu_coc_hotel WHERE"
                                                    + " ma_hop_dong=?",
                                            ma))
                            .isEqualTo(200000);
                    assertThat(hotel.layMucCoc(ma)).containsExactly(200000, 200000);
                });
    }

    @Test
    void hotelChanThuQuaCoc() {
        tinhHuong(
                () -> {
                    LocalDateTime batDau = LocalDateTime.now().plusMinutes(1);
                    String ma = hotel.giuPhong(thu, phong, batDau, batDau.plusDays(2), "");
                    assertThatThrownBy(
                                    () ->
                                            hotel.thuCoc(
                                                    ma,
                                                    PhuongThuc.TIEN_MAT,
                                                    200001,
                                                    200001,
                                                    "COC-X"))
                            .isInstanceOf(IllegalArgumentException.class);
                });
    }

    @Test
    void hotelQuyetToanTruCocDungMotLan() {
        tinhHuong(
                () -> {
                    LocalDateTime batDau = LocalDateTime.now().minusMinutes(1);
                    String ma = hotel.giuPhong(thu, phong, batDau, batDau.plusDays(2), "");
                    hotel.thuCoc(ma, PhuongThuc.TIEN_MAT, 200000, 200000, "COC-QT");
                    hotel.kiemTraVao(ma, true);
                    GioHang g = new GioHangService().tao();
                    banHang.quyetToan("HOTEL", ma, g);
                    String hd = thu(g);
                    assertThat(
                                    laySo(
                                            "SELECT COUNT(*) FROM chi_tiet_hoa_don WHERE"
                                                    + " ma_hoa_don=? AND ma_san_pham IS NULL",
                                            hd))
                            .isEqualTo(1);
                    assertThat(
                                    layGiaTriDon(
                                            "SELECT trang_thai FROM hop_dong_luu_tru WHERE"
                                                    + " ma_hop_dong=?",
                                            ma))
                            .isEqualTo("DA_TRA_PHONG");
                    assertThatThrownBy(
                                    () ->
                                            banHang.quyetToan(
                                                    "HOTEL", ma, new GioHangService().tao()))
                            .isInstanceOf(RuntimeException.class);
                });
    }
}
