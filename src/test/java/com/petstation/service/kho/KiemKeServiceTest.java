package com.petstation.service.kho;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petstation.dao.kho.KiemKeDAO;
import com.petstation.model.kho.ChiTietKiemKe;
import com.petstation.model.kho.LoHang;
import com.petstation.model.kho.SanPham;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

class KiemKeServiceTest extends HoTroPhienTest {

    @Test
    void kiemKeServiceApDungKiemKeVaBaoLoiKhiTonThayDoi() {
        SanPham sp = new SanPham();
        sp.setMaSanPham("SP0002");
        sp.setTenSanPham("Hạt cho chó");
        LoHang lo = new LoHang();
        lo.setMaLo("LO0002");
        lo.setSoLo("SL02");
        lo.setSanPham(sp);
        lo.setHanSuDung(LocalDate.of(2027, 1, 1));
        ChiTietKiemKe ct = new ChiTietKiemKe(null, lo, 10, 8, "Hư hỏng");

        KiemKeDAO fakeDao = mock(KiemKeDAO.class);
        when(fakeDao.layChiTietKiemKe("KK0007")).thenReturn(List.of(ct));
        when(fakeDao.demApDungKiemKe("KK0007")).thenReturn(1L);
        when(fakeDao.timApDungKiemKe("KK0007")).thenReturn(List.of(ct));
        when(fakeDao.capNhatApDungKiemKe(8, "LO0002", 10)).thenReturn(1, 0);
        when(fakeDao.danhDauKiemKeDaDuyet("KK0007")).thenReturn(1);

        KiemKeService service = new KiemKeService(fakeDao);
        List<Object[]> chiTiet = service.layChiTietKiemKe("KK0007");
        assertThat(chiTiet).hasSize(1);
        assertThat(chiTiet.get(0)[2]).isEqualTo("Hạt cho chó");
        assertThat(chiTiet.get(0)[7]).isEqualTo(-2);

        service.apDungKiemKe("KK0007");
        verify(fakeDao).danhDauKiemKeDaDuyet("KK0007");

        assertThatThrownBy(() -> service.apDungKiemKe("KK0007"))
                .isInstanceOf(IllegalStateException.class);
    }
}
