package com.petstation.service.banhang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petstation.dao.banhang.PhieuDoiTraDAO;
import com.petstation.dto.ChiTietXemTruocPhieuDoi;
import com.petstation.dto.DieuKienDoiHoaDon;
import com.petstation.dto.DongHoaDonDoiTra;
import com.petstation.model.banhang.ChiTietDoiTra;
import com.petstation.model.banhang.ChiTietHoaDon;
import com.petstation.model.banhang.HoaDon;
import com.petstation.model.banhang.PhieuDoiTra;
import com.petstation.model.chung.TrangThaiHoaDon;
import com.petstation.model.kho.SanPham;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

class DoiTraServiceTest extends HoTroPhienTest {

    @Test
    void doiTraServiceKiemTraDieuKienDoiHoaDonVaXemTruocPhieu() {
        SanPham phuKien = new SanPham();
        phuKien.setMaSanPham("SP_PK");
        phuKien.setTenSanPham("Vòng cổ da");
        phuKien.setNhomHang("Phụ kiện");

        SanPham thucAn = new SanPham();
        thucAn.setMaSanPham("SP_TA");
        thucAn.setTenSanPham("Hạt chó");
        thucAn.setNhomHang("Thức ăn");

        HoaDon hdHopLe = new HoaDon("HD0101");
        hdHopLe.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN.maDB());
        hdHopLe.setThanhToanLuc(LocalDateTime.now().minusHours(6));

        HoaDon hdHetHan = new HoaDon("HD0102");
        hdHetHan.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN.maDB());
        hdHetHan.setThanhToanLuc(LocalDateTime.now().minusDays(10));

        HoaDon hdKhongPhuKien = new HoaDon("HD0103");
        hdKhongPhuKien.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN.maDB());
        hdKhongPhuKien.setThanhToanLuc(LocalDateTime.now().minusHours(2));

        HoaDon hdThayThe = new HoaDon("HD0104");
        hdThayThe.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN.maDB());
        hdThayThe.setThanhToanLuc(LocalDateTime.now().minusHours(2));

        PhieuDoiTra phieuDoi = new PhieuDoiTra("DT0009");
        phieuDoi.setHoaDonGoc(hdHopLe);
        phieuDoi.setHoaDonThayThe(hdThayThe);
        phieuDoi.setLyDo("Đổi size L");
        phieuDoi.setTrangThai("HOAN_TAT");

        PhieuDoiTraDAO fakeDao = mock(PhieuDoiTraDAO.class);
        when(fakeDao.timHoaDonGanDay(3)).thenReturn(List.of(hdHopLe));
        when(fakeDao.layThongTinHoaDonDoi("HD0101")).thenReturn(Optional.of(hdHopLe));
        when(fakeDao.layThongTinHoaDonDoi("HD0102")).thenReturn(Optional.of(hdHetHan));
        when(fakeDao.layThongTinHoaDonDoi("HD0103")).thenReturn(Optional.of(hdKhongPhuKien));
        when(fakeDao.layThongTinHoaDonDoi("HD0104")).thenReturn(Optional.of(hdThayThe));
        ChiTietHoaDon ctPhuKien = new ChiTietHoaDon();
        ctPhuKien.setSanPham(phuKien);
        ctPhuKien.setSoLuong(2);
        ChiTietHoaDon ctThucAn = new ChiTietHoaDon();
        ctThucAn.setSanPham(thucAn);
        ctThucAn.setSoLuong(2);
        when(fakeDao.layDongHoaDon("HD0101"))
                .thenReturn(List.of(new DongHoaDonDoiTra(ctPhuKien, 0)));
        when(fakeDao.layDongHoaDon("HD0103"))
                .thenReturn(List.of(new DongHoaDonDoiTra(ctThucAn, 0)));
        when(fakeDao.laHoaDonThayThe("HD0104")).thenReturn(true);
        when(fakeDao.layPhieuDoi("DT0009")).thenReturn(Optional.of(phieuDoi));
        when(fakeDao.layChiTietPhieuDoi("DT0009"))
                .thenReturn(List.of(new ChiTietDoiTra(null, ctPhuKien, null, 1, 120_000L)));
        ChiTietHoaDon moi = new ChiTietHoaDon();
        moi.setSanPham(phuKien);
        moi.setSoLuong(1);
        moi.setDonGia(150_000L);
        when(fakeDao.layHangThayTheCuaPhieu("HD0104")).thenReturn(List.of(moi));

        DoiTraService service = new DoiTraService(fakeDao);
        assertThat(service.timHoaDon("")).hasSize(1);

        DieuKienDoiHoaDon hopLe = service.kiemTraDieuKienDoiHoaDon("HD0101");
        assertThat(hopLe.isHopLe()).isTrue();
        assertThat(hopLe.getTongConDuocDoi()).isEqualTo(2L);

        assertThat(service.kiemTraDieuKienDoiHoaDon("HD0102").isHopLe()).isFalse();
        assertThat(service.kiemTraDieuKienDoiHoaDon("HD0103").isHopLe()).isFalse();
        assertThat(service.kiemTraDieuKienDoiHoaDon("HD0104").isHopLe()).isFalse();
        assertThat(service.kiemTraDieuKienDoiHoaDon("   ").isHopLe()).isFalse();

        ChiTietXemTruocPhieuDoi preview = service.layChiTietXemTruocPhieu("DT0009").orElseThrow();
        assertThat(preview.getPhieu().getMaPhieu()).isEqualTo("DT0009");
        assertThat(preview.getHangTra()).hasSize(1);
        assertThat(preview.getHangThayThe()).hasSize(1);
    }
}
