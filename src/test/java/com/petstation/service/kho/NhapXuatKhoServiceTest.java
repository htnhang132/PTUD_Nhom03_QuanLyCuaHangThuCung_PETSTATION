package com.petstation.service.kho;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petstation.dao.kho.NhapXuatKhoDAO;
import com.petstation.model.kho.ChiTietPhieuNhap;
import com.petstation.model.kho.LoHang;
import com.petstation.model.kho.SanPham;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

class NhapXuatKhoServiceTest extends HoTroPhienTest {

    @Test
    void nhapXuatKhoServiceDocChiTietVaKiemTraDauVao() {
        SanPham sp = new SanPham();
        sp.setTenSanPham("Cát vệ sinh");
        ChiTietPhieuNhap ctNhap = new ChiTietPhieuNhap();
        ctNhap.setSanPham(sp);
        LoHang loNhap = new LoHang();
        loNhap.setMaLo("LO0009");
        loNhap.setHanSuDung(LocalDate.of(2027, 5, 1));
        ctNhap.setLoHang(loNhap);
        ctNhap.setSoLuong(12);
        ctNhap.setGiaNhap(45_000L);

        NhapXuatKhoDAO fakeDao = mock(NhapXuatKhoDAO.class);
        when(fakeDao.layNhapKhoChiTiet("PNK0003")).thenReturn(List.of(ctNhap));
        when(fakeDao.layCongNoConLai("PNK0003")).thenReturn(200_000L);

        NhapXuatKhoService service = new NhapXuatKhoService(fakeDao);
        assertThat(service.layCongNoConLai("PNK0003")).isEqualTo(200_000L);
        List<Object[]> chiTiet = service.layNhapKhoChiTiet("PNK0003");
        assertThat(chiTiet).hasSize(1);
        assertThat(chiTiet.get(0)[0]).isEqualTo("Cát vệ sinh");
        assertThat(chiTiet.get(0)[3]).isEqualTo(12);
        assertThatThrownBy(() -> service.ghiHuy("LO0001", 1, " "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.apDungXuatHuy("PXK0005"))
                .isInstanceOf(IllegalStateException.class);
    }
}
