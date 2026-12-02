package com.petstation.service.hethong;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petstation.dao.hethong.NhatKyHeThongDAO;
import com.petstation.dao.hethong.TaiKhoanDAO;
import com.petstation.dao.nhansu.NhanVienDAO;
import com.petstation.database.KetNoiGiaLap;
import com.petstation.database.QuanLyGiaoDich;
import com.petstation.model.chung.TrangThaiTaiKhoan;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.support.HoTroPhienTest;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;

class XacThucServiceTest extends HoTroPhienTest {

    @Test
    void xacThucServiceTraThongDiepDongNhatKhiSaiTaiKhoanHoacMatKhau() throws Exception {
        String bamMatKhauDung = BCrypt.hashpw("MatKhauDung@1", BCrypt.gensalt(4));
        TaiKhoan tkHopLe = new TaiKhoan("thungan1");
        tkHopLe.setMaBamMatKhau(bamMatKhauDung);
        tkHopLe.setVaiTro(VaiTro.NHAN_VIEN_BAN_HANG);
        tkHopLe.setTrangThai(TrangThaiTaiKhoan.HOAT_DONG);
        NhanVien nv = new NhanVien();
        nv.setMaNhanVien("NV0002");
        nv.setDangLamViec(true);
        tkHopLe.setNhanVien(nv);

        TaiKhoanDAO fakeTaiKhoanDao = mock(TaiKhoanDAO.class);
        when(fakeTaiKhoanDao.timTheoTenDangNhap(any(), eq("thungan1")))
                .thenReturn(Optional.of(tkHopLe));
        NhanVienDAO fakeNhanVienDao = mock(NhanVienDAO.class);
        when(fakeNhanVienDao.timTheoId(any(), anyString())).thenReturn(Optional.of(nv));
        when(fakeNhanVienDao.timTheoMa(any(), anyString())).thenReturn(Optional.of(nv));
        NhatKyHeThongDAO fakeNhatKyDao = mock(NhatKyHeThongDAO.class);
        XacThucService xacThucService =
                new XacThucService(
                        QuanLyGiaoDich.macDinh(), fakeTaiKhoanDao, fakeNhanVienDao, fakeNhatKyDao);

        try (AutoCloseable ignored = KetNoiGiaLap.chayTrongKetNoiGia()) {
            assertThatThrownBy(
                            () -> xacThucService.dangNhap("khong_ton_tai", "bat_ky".toCharArray()))
                    .isInstanceOf(SecurityException.class)
                    .hasMessage("Tên đăng nhập hoặc mật khẩu không đúng.");

            assertThatThrownBy(() -> xacThucService.dangNhap("thungan1", "Sai@123".toCharArray()))
                    .isInstanceOf(SecurityException.class)
                    .hasMessage("Tên đăng nhập hoặc mật khẩu không đúng.");
        }
    }
}
