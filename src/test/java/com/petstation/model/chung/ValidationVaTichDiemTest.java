package com.petstation.model.chung;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dto.DongHoaDonDoiTra;
import com.petstation.dto.GioHang;
import com.petstation.model.banhang.ChiTietDoiTra;
import com.petstation.model.banhang.ChiTietHoaDon;
import com.petstation.model.banhang.HoaDon;
import com.petstation.model.khachhang.KhachHang;
import com.petstation.model.khachhang.ThuCung;
import com.petstation.model.kho.ChiTietPhieuNhap;
import com.petstation.model.kho.ChiTietPhieuXuat;
import com.petstation.model.spa.PhieuTiepNhanSpa;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.IntConsumer;

class ValidationVaTichDiemTest {
    @Test
    void soLuongChungTuPhaiDuongNhungThongKeDaDoiDuocBangKhong() {
        List<IntConsumer> setters =
                List.of(
                        new ChiTietHoaDon()::setSoLuong,
                        new ChiTietDoiTra()::setSoLuong,
                        new ChiTietPhieuNhap()::setSoLuong,
                        new ChiTietPhieuXuat()::setSoLuong,
                        new PhieuTiepNhanSpa()::setSoLuong);
        for (IntConsumer setter : setters) {
            assertThatThrownBy(() -> setter.accept(0)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> setter.accept(-1))
                    .isInstanceOf(IllegalArgumentException.class);
            setter.accept(1);
        }
        assertThat(new DongHoaDonDoiTra(new ChiTietHoaDon(), 0).getSoLuongDaDoi()).isZero();
        assertThatThrownBy(() -> new DongHoaDonDoiTra(new ChiTietHoaDon(), 2))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void giamGiaKhongVuotGiaTriDongVaKhongAnLoiTranSo() {
        ChiTietHoaDon ct = new ChiTietHoaDon();
        ct.setSoLuong(2);
        ct.setDonGia(100);
        ct.setGiamGia(150);
        assertThat(ct.tinhThanhTien()).isEqualTo(50);
        assertThatThrownBy(() -> ct.setGiamGia(201)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ct.setSoLuong(1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ct.setDonGia(50)).isInstanceOf(IllegalArgumentException.class);
        assertThat(ct.getSoLuong()).isEqualTo(2);
        ct.setGiamGia(200);
        assertThat(ct.tinhThanhTien()).isZero();
        assertThatThrownBy(() -> ct.setDonGia(Long.MAX_VALUE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ChiTietPhieuNhap().setGiaNhap(0))
                .isInstanceOf(IllegalArgumentException.class);
        HoaDon hd = new HoaDon();
        hd.getDanhSachChiTiet().add(dong(100));
        hd.setGiamGia(101);
        assertThatThrownBy(hd::tinhTongTien).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void thueVaCanNangKhongNhanNaNVoCucHayVuotMienGiaTri() {
        ChiTietHoaDon ct = new ChiTietHoaDon();
        for (double sai :
                new double[] {
                    Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1, 101
                })
            assertThatThrownBy(() -> ct.setThueGtgt(sai))
                    .isInstanceOf(IllegalArgumentException.class);
        ct.setThueGtgt(0);
        ct.setThueGtgt(100);
        ct.setThueGtgt(8);
        for (double sai :
                new double[] {
                    Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1, 0
                })
            assertThatThrownBy(() -> new PhieuTiepNhanSpa().setCanNangThucTe(sai))
                    .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ThuCung().setCanNang(Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GioHang.tinhThueBaoGom(100, 101))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GioHang.tinhThueBaoGom(100, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(GioHang.tinhThueBaoGom(108000, 8)).isEqualTo(8000);
    }

    @Test
    void hoaDonMoiTinhTheoTyLeTruyenVao() {
        HoaDon hd = new HoaDon();
        hd.setKhachHang(new KhachHang("KH01"));
        hd.getDanhSachChiTiet().add(dong(100000));
        assertThat(hd.tinhDiemCong(10000)).isEqualTo(10);
        assertThat(hd.tinhDiemCong(25000)).isEqualTo(4);
        assertThatThrownBy(() -> hd.tinhDiemCong(0)).isInstanceOf(IllegalArgumentException.class);
        hd.setKhachHang(null);
        assertThat(hd.tinhDiemCong(25000)).isZero();
    }

    @Test
    void hoaDonCuGiuDiemDaLuuKeCaKhongDiemVaKhongKhachHang() {
        HoaDon hd = new HoaDon();
        hd.setKhachHang(new KhachHang("KH01"));
        hd.getDanhSachChiTiet().add(dong(100000));
        hd.napSnapshot(100000, 100000, 0, 24);
        assertThat(hd.tinhDiemCong(25000)).isEqualTo(24);
        hd.setKhachHang(null);
        assertThat(hd.tinhDiemCong(10000)).isEqualTo(24);
        hd.napSnapshot(100000, 100000, 0, 0);
        hd.setKhachHang(new KhachHang("KH01"));
        assertThat(hd.tinhDiemCong(10000)).isZero();
        assertThat(hd.getDiemCongSnapshot()).isZero();
    }

    private ChiTietHoaDon dong(long gia) {
        ChiTietHoaDon ct = new ChiTietHoaDon();
        ct.setDonGia(gia);
        return ct;
    }
}
