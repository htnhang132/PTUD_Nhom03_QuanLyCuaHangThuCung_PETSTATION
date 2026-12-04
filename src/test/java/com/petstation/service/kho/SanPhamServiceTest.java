package com.petstation.service.kho;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petstation.dao.kho.SanPhamDAO;
import com.petstation.model.kho.SanPham;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;

import java.util.List;

class SanPhamServiceTest extends HoTroPhienTest {

    @Test
    void sanPhamServiceDungDaoCoKieu() {
        SanPham sp = new SanPham();
        sp.setMaSanPham("SP0001");
        sp.setTenSanPham("Pate mèo");
        sp.setGiaBan(25_000L);

        SanPhamDAO fakeDao = mock(SanPhamDAO.class);
        when(fakeDao.layTatCa()).thenReturn(List.of(sp));
        when(fakeDao.layDanhSachSanPham()).thenReturn(List.of(sp));
        when(fakeDao.timTheoMa("SP0001")).thenReturn(sp);

        SanPhamService service = new SanPhamService(fakeDao);
        assertThat(service.layTatCa()).containsExactly(sp);
        assertThat(service.layDanhSachSanPham()).containsExactly(sp);
        assertThat(service.timTheoMa("SP0001")).isSameAs(sp);
        assertThatThrownBy(() -> service.capNhatBarcode("SP0001", "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sanPhamServiceTuChoiBarcodeTrungSanPhamKhac() {
        SanPham spKhac = new SanPham();
        spKhac.setMaSanPham("SP0099");

        SanPhamDAO fakeDao = mock(SanPhamDAO.class);
        when(fakeDao.timTheoMa("8930000000991")).thenReturn(spKhac);

        SanPhamService service = new SanPhamService(fakeDao);
        assertThatThrownBy(() -> service.capNhatBarcode("SP0001", "8930000000991"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SP0099");
        verify(fakeDao, never()).capNhatBarcode(anyString(), anyString());
    }
}
