package com.petstation.model.chung;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.model.banhang.ChiTietHoaDon;
import com.petstation.model.banhang.HoaDon;
import com.petstation.model.kho.SanPham;
import com.petstation.model.luutru.HopDongLuuTru;
import com.petstation.model.spa.GoiDichVuSpa;
import com.petstation.model.spa.PhieuTiepNhanSpa;

import org.junit.jupiter.api.Test;

class KhoaChiTietHoaDonTest {
    @Test
    void dongSpaKhacGoiKhongBiCoiLaTrung() {
        ChiTietHoaDon a = spa("HD01", "SPA01");
        ChiTietHoaDon b = spa("HD01", "SPA02");
        assertThat(a).isNotEqualTo(b);
        assertThat(a).isEqualTo(spa("HD01", "SPA01"));
        assertThat(a.hashCode()).isEqualTo(spa("HD01", "SPA01").hashCode());
        assertThat(a).isNotEqualTo(spa("HD02", "SPA01"));
    }

    @Test
    void khoaMuonTuSanPhamVaDichVuHotel() {
        ChiTietHoaDon sanPham = new ChiTietHoaDon();
        sanPham.setHoaDon(new HoaDon("HD01"));
        SanPham sp = new SanPham();
        sp.setMaSanPham("SP01");
        sanPham.setSanPham(sp);
        assertThat(sanPham.getMaHangMuc()).isEqualTo("SP01");
        ChiTietHoaDon hotel = new ChiTietHoaDon();
        hotel.setHoaDon(new HoaDon("HD01"));
        hotel.setHopDongLuuTru(new HopDongLuuTru());
        assertThat(hotel.getMaHangMuc()).isEqualTo("HOTEL-ROOM");
        assertThat(hotel).isNotEqualTo(sanPham);
    }

    @Test
    void doiTuongChuaCoKhoaKhongTrungNhau() {
        ChiTietHoaDon a = new ChiTietHoaDon();
        assertThat(a).isEqualTo(a).isNotEqualTo(new ChiTietHoaDon());
        a.setHoaDon(new HoaDon("HD01"));
        ChiTietHoaDon b = new ChiTietHoaDon();
        b.setHoaDon(new HoaDon("HD01"));
        assertThat(a).isNotEqualTo(b);
    }

    private static ChiTietHoaDon spa(String hoaDon, String goi) {
        ChiTietHoaDon ct = new ChiTietHoaDon();
        ct.setHoaDon(new HoaDon(hoaDon));
        GoiDichVuSpa dichVu = new GoiDichVuSpa();
        dichVu.setMaGoi(goi);
        PhieuTiepNhanSpa phieu = new PhieuTiepNhanSpa();
        phieu.setGoiDichVu(dichVu);
        ct.setPhieuSpa(phieu);
        return ct;
    }
}
