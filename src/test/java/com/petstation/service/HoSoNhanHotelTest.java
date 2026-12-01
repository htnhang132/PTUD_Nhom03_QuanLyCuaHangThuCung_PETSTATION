package com.petstation.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.petstation.dao.banhang.HoaDonDAO;
import com.petstation.dao.khachhang.TiemPhongDAO;
import com.petstation.dao.luutru.HopDongLuuTruDAO;
import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.service.hethong.NhatKyHeThongService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.service.khachhang.TiemPhongService;
import com.petstation.service.luutru.LuuTruService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

class HoSoNhanHotelTest {
    private final TiemPhongDAO dao = mock(TiemPhongDAO.class);
    private final TiemPhongService service =
            new TiemPhongService(
                    dao, mock(NhatKyHeThongService.class), PhienDangNhapService.macDinh());

    @BeforeEach
    void thietLap() {
        TaiKhoan tk = new TaiKhoan("hotel");
        tk.setVaiTro(VaiTro.NHAN_VIEN_SPA_HOTEL);
        PhienDangNhapService.macDinh()
                .datPhienDangNhap(
                        new PhienDangNhap(
                                tk, new NhanVien("NV01"), EnumSet.of(Quyen.QUAN_LY_LUU_TRU)));
        when(dao.layThuCung("TC01"))
                .thenReturn(
                        new TiemPhongDAO.ThongTinThuCung("TC01", LocalDate.now().minusYears(1)));
        when(dao.layLichSu("TC01")).thenReturn(List.of(mui(40), mui(14)));
    }

    @AfterEach
    void donDep() {
        PhienDangNhapService.macDinh().datPhienDangNhap(null);
    }

    @Test
    void nhanVienHotelKhongCanQuyenSpaDeKiemTraHoSo() {
        assertThatCode(() -> service.kiemTraNhanHotel("TC01")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.kiemTraNhanSpa("TC01"))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void chanHoSoKhongTonTaiThieuNgaySinhVaChuaDuTuoi() {
        assertThatThrownBy(() -> service.kiemTraNhanHotel("MISSING"))
                .isInstanceOf(IllegalArgumentException.class);
        when(dao.layThuCung("TC01")).thenReturn(new TiemPhongDAO.ThongTinThuCung("TC01", null));
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01"))
                .hasMessageContaining("ngày sinh")
                .hasMessageContaining("Hotel");
        when(dao.layThuCung("TC01"))
                .thenReturn(
                        new TiemPhongDAO.ThongTinThuCung(
                                "TC01", LocalDate.now().minusMonths(2).plusDays(1)));
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01"))
                .hasMessageContaining("Chưa đủ tuổi");
        when(dao.layThuCung("TC01"))
                .thenReturn(
                        new TiemPhongDAO.ThongTinThuCung("TC01", LocalDate.now().minusMonths(2)));
        assertThatCode(() -> service.kiemTraNhanHotel("TC01")).doesNotThrowAnyException();
    }

    @Test
    void chanThieuMuiTiemVaMuiGanNhatChuaDuMuoiBonNgay() {
        when(dao.layLichSu("TC01")).thenReturn(List.of());
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01")).hasMessageContaining("2 mũi");
        when(dao.layLichSu("TC01")).thenReturn(List.of(mui(40)));
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01")).hasMessageContaining("1 mũi");
        when(dao.layLichSu("TC01")).thenReturn(List.of(mui(40), mui(13)));
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01")).hasMessageContaining("14 ngày");
    }

    @Test
    void chanNgayTiemKhongHopLe() {
        when(dao.layLichSu("TC01")).thenReturn(List.of(mui(40), mui(-1)));
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01"))
                .hasMessageContaining("tương lai");
        when(dao.layLichSu("TC01"))
                .thenReturn(
                        List.of(
                                mui(40),
                                new TiemPhongDAO.MucTiemPhong(2, "Vaccine", null, null, "")));
        assertThatThrownBy(() -> service.kiemTraNhanHotel("TC01"))
                .hasMessageContaining("ngày tiêm");
    }

    @Test
    void thieuXacNhanSucKhoeBiChanTruocKhiDocVaGhiHopDong() {
        HopDongLuuTruDAO hotel = mock(HopDongLuuTruDAO.class);
        LuuTruService luuTru = new LuuTruService(mock(HoaDonDAO.class), hotel, service);
        assertThatThrownBy(() -> luuTru.kiemTraVao("HD01", false)).hasMessageContaining("sức khỏe");
        verifyNoInteractions(hotel);
    }

    private TiemPhongDAO.MucTiemPhong mui(int cachNgay) {
        return new TiemPhongDAO.MucTiemPhong(
                cachNgay, "Vaccine", LocalDate.now().minusDays(cachNgay), null, "");
    }
}
