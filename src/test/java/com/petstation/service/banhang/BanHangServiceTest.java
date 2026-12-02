package com.petstation.service.banhang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petstation.dao.banhang.HoaDonDAO;
import com.petstation.dao.banhang.PhieuDoiTraDAO;
import com.petstation.dto.DonDoiTreo;
import com.petstation.dto.DongHoaDonDoiTra;
import com.petstation.dto.GioHang;
import com.petstation.model.banhang.ChiTietHoaDon;
import com.petstation.model.banhang.HoaDon;
import com.petstation.model.banhang.PhieuDoiTra;
import com.petstation.model.chung.TrangThaiLoHang;
import com.petstation.model.khachhang.KhachHang;
import com.petstation.model.kho.LoHang;
import com.petstation.model.kho.SanPham;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

class BanHangServiceTest extends HoTroPhienTest {

    @Test
    void doiTraVaBanHangServiceSuDungDaoCoKieuVaBaoVeDonTreo() {
        SanPham pk = new SanPham();
        pk.setMaSanPham("SP0010");
        pk.setTenSanPham("Vòng cổ da");
        pk.setGiaBan(120_000L);
        pk.setNhomHang("Phụ kiện");
        LoHang loTon = new LoHang();
        loTon.setTrangThaiEnum(TrangThaiLoHang.SAN_SANG);
        loTon.setSoLuongTon(9);
        pk.setDanhSachLoHang(List.of(loTon));

        HoaDon hdTim = new HoaDon();
        hdTim.setMaHoaDon("HD0010");
        hdTim.napSnapshot(0L, 240_000L, 0L, 0);
        KhachHang kh = new KhachHang("KH0001");
        kh.setHoTen("Trần Thị C");
        hdTim.setKhachHang(kh);
        hdTim.setTaoLuc(LocalDateTime.of(2026, 11, 13, 9, 30));

        PhieuDoiTraDAO fakeDoiTraDao = mock(PhieuDoiTraDAO.class);
        ChiTietHoaDon ctHd = new ChiTietHoaDon();
        ctHd.setSanPham(pk);
        ctHd.setSoLuong(2);
        ctHd.setDonGia(120_000L);
        when(fakeDoiTraDao.timHoaDon("HD0010")).thenReturn(List.of(hdTim));
        when(fakeDoiTraDao.layDongHoaDon("HD0010"))
                .thenReturn(List.of(new DongHoaDonDoiTra(ctHd, 1)));
        when(fakeDoiTraDao.timPhuKien("Vòng")).thenReturn(List.of(pk));

        DoiTraService doiTraService = new DoiTraService(fakeDoiTraDao);
        assertThat(doiTraService.timHoaDon("HD0010")).hasSize(1);
        assertThat(doiTraService.layDongHoaDon("HD0010").get(0)[0]).isEqualTo("HD0010:SP0010");
        assertThat(doiTraService.timPhuKien("Vòng")).hasSize(1);
        assertThat(doiTraService.timPhuKien("Vòng").get(0)[3]).isEqualTo(9);

        PhieuDoiTra nguon = new PhieuDoiTra();
        nguon.setLoaiPhieu("SPA");
        nguon.setMaPhieu("SPA001");
        nguon.setGiaTriDuocDoi(0L);

        HoaDon hdBienLai = new HoaDon();
        hdBienLai.setMaHoaDon("HD0010");
        hdBienLai.setThanhToanLuc(LocalDateTime.of(2026, 11, 13, 9, 45));
        hdBienLai.napSnapshot(240_000L, 240_000L, 10_000L, 24);
        hdBienLai.setHinhThucThanhToan("TIEN_MAT");
        hdBienLai.setTienKhachDua(250_000L);
        hdBienLai.setKhachHang(kh);

        SanPham spBienLai = new SanPham();
        spBienLai.setMaSanPham("SP0010");
        ChiTietHoaDon dongBienLai = new ChiTietHoaDon();
        dongBienLai.setSanPham(spBienLai);
        dongBienLai.setTenHang("Vòng cổ da");
        dongBienLai.setDonGia(120_000L);
        dongBienLai.setSoLuong(2);

        HoaDonDAO fakeHoaDonDao = mock(HoaDonDAO.class);
        when(fakeHoaDonDao.layNguonBienLai("HD0010")).thenReturn(Optional.of(nguon));
        when(fakeHoaDonDao.timBienLai("HD0010")).thenReturn(Optional.of(hdBienLai));
        when(fakeHoaDonDao.layDongBienLai("HD0010")).thenReturn(List.of(dongBienLai));
        when(fakeHoaDonDao.layCoTheBanCacSanPham()).thenReturn(List.of(pk));
        when(fakeHoaDonDao.demQuyetToan("SPA0001")).thenReturn(1L);
        when(fakeHoaDonDao.layDichVuSpaQuyetToan("SPA0001")).thenReturn(List.of(dongBienLai));
        when(fakeHoaDonDao.layKhachCuaPhieuSpa("SPA0001")).thenReturn(Optional.of("KH0001"));
        when(fakeHoaDonDao.timQuyetToan("KH0001")).thenReturn(Optional.of(kh));
        when(fakeHoaDonDao.layDonDoiTreo("TREO001"))
                .thenReturn(
                        new DonDoiTreo(
                                "HD0010",
                                "HD0010:SP0010",
                                "SP0010",
                                "SP0010",
                                1,
                                "Đổi size",
                                true,
                                true));

        BanHangService banHangService = new BanHangService(fakeHoaDonDao, fakeDoiTraDao);
        assertThat(banHangService.layNguonBienLai("HD0010").ma()).isEqualTo("SPA001");
        assertThat(banHangService.layBienLai("HD0010").getThayDoi()).isEqualTo(10_000L);
        assertThat(banHangService.layCoTheBanCacSanPham()).hasSize(1);

        GioHang gio = new GioHang(mock(GioHang.ChinhSach.class));
        banHangService.quyetToan("SPA", "SPA0001", gio);
        assertThat(gio.getCacDong()).hasSize(1);
        assertThat(gio.getMaKhachHang()).isEqualTo("KH0001");

        DonDoiTreoService donDoiTreoService = new DonDoiTreoService(fakeHoaDonDao);
        assertThat(donDoiTreoService.lay("TREO001").timHoaDon()).isEqualTo("HD0010");
    }
}
