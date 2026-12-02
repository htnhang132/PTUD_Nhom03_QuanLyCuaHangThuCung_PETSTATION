package com.petstation.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.model.chung.PhuongThuc;
import com.petstation.model.khachhang.KhachHang;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;

class GioHangTinhTienTest {

    @Test
    void thueVatBaoGomLamTronBigDecimalChinhXac() {
        assertThat(GioHang.tinhThueBaoGom(108_000L, 8)).isEqualTo(8_000L);
        assertThat(GioHang.tinhThueBaoGom(10_000L, 8)).isEqualTo(741L);
        assertThat(GioHang.tinhThueBaoGom(0L, 8)).isZero();
        assertThat(GioHang.tinhThueBaoGom(100_000L, 0)).isZero();

        GioHang.ChinhSach chinhSachTrong =
                (GioHang.ChinhSach)
                        Proxy.newProxyInstance(
                                GioHang.ChinhSach.class.getClassLoader(),
                                new Class<?>[] {GioHang.ChinhSach.class},
                                (proxy, method, args) ->
                                        method.getReturnType() == long.class ? 0L : List.of());
        GioHang gio = new GioHang(chinhSachTrong);
        gio.setCacDong(List.of(new GioHang.DongHang("SP0001", "Pate", 54_000L, 2)));
        assertThat(gio.tinhTong()).isEqualTo(108_000L);
        assertThat(gio.tinhTienThueGtgtBaoGom(8)).isEqualTo(8_000L);

        GioHang.BienLai bienLai =
                new GioHang.BienLai(
                        "HD0001",
                        LocalDateTime.now(),
                        gio.getCacDong(),
                        108_000L,
                        0L,
                        108_000L,
                        PhuongThuc.TIEN_MAT,
                        108_000L,
                        0L,
                        "Khách lẻ",
                        "",
                        "NV0001",
                        8);
        assertThat(bienLai.tinhTienThueGtgt()).isEqualTo(8_000L);
    }

    @Test
    void chanDiemTichLuyAmVaDoiDiemTrucTiepTrenGioHang() {
        KhachHang kh = new KhachHang();
        assertThatThrownBy(() -> kh.setDiemTichLuy(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không được âm");

        GioHang.ChinhSach chinhSachTrong =
                (GioHang.ChinhSach)
                        Proxy.newProxyInstance(
                                GioHang.ChinhSach.class.getClassLoader(),
                                new Class<?>[] {GioHang.ChinhSach.class},
                                (proxy, method, args) ->
                                        method.getReturnType() == long.class ? 0L : List.of());
        GioHang gio = new GioHang(chinhSachTrong);
        assertThatThrownBy(() -> gio.setDiemDaDung(10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> gio.setDiemDaDung(-5))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
