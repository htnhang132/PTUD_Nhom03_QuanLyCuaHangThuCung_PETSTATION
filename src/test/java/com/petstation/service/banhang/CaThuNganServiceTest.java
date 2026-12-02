package com.petstation.service.banhang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petstation.dao.banhang.PhienLamViecDAO;
import com.petstation.model.banhang.PhienLamViec;
import com.petstation.model.chung.PhuongThuc;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

class CaThuNganServiceTest extends HoTroPhienTest {

    @Test
    void caThuNganServiceTinhTienMatDuKienVaNguoiNhan() {
        PhienLamViec phien = new PhienLamViec();
        phien.setMaPhien("MPI0001");
        phien.setTenCa("Ca sáng");
        phien.setMoLuc(LocalDateTime.of(2026, 11, 13, 8, 0));
        phien.setTienDauCa(1_000_000L);

        NhanVien nv = new NhanVien();
        nv.setMaNhanVien("NV0002");
        nv.setHoTen("Nguyễn Văn B");

        PhienLamViecDAO fakeDao = mock(PhienLamViecDAO.class);
        when(fakeDao.timHienTai(anyString())).thenReturn(Optional.of(phien));
        when(fakeDao.layNguoiNhan(anyString())).thenReturn(List.of(nv));
        when(fakeDao.demBanHang("MPI0001", PhuongThuc.TIEN_MAT)).thenReturn(500_000L);
        when(fakeDao.demBanHang("MPI0001", PhuongThuc.CHUYEN_KHOAN)).thenReturn(200_000L);
        when(fakeDao.layCocHotel("MPI0001", "TIEN_MAT")).thenReturn(300_000L);
        when(fakeDao.layTongCocDaNhan("MPI0001")).thenReturn(300_000L);
        when(fakeDao.demSoLuongHoaDon("MPI0001")).thenReturn(4L);
        when(fakeDao.demDuKienTienMat("MPI0001")).thenReturn(100_000L);

        CaThuNganService service = new CaThuNganService(fakeDao);
        assertThat(service.kiemTraMo()).isTrue();
        assertThat(service.layTenCa()).isEqualTo("Ca sáng");
        assertThat(service.layTienMatDuKien()).isEqualTo(1_700_000L);
        assertThat(service.layNguoiNhan()).hasSize(1);
        assertThat(service.layNguoiNhan().get(0).maNhanVien()).isEqualTo("NV0002");
    }
}
