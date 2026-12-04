package com.petstation.service.hethong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.petstation.dao.hethong.CaiDatDAO;
import com.petstation.dao.hethong.NhatKyHeThongDAO;
import com.petstation.database.KetNoiGiaLap;
import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.CaiDat;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

class CaiDatServiceTest {

    private final Map<String, String> khoCaiDat = new HashMap<>();

    @BeforeEach
    void thietLapPhien() {
        TaiKhoan tk = new TaiKhoan("admin_test");
        tk.setVaiTro(VaiTro.QUAN_LY_CUA_HANG);
        NhanVien nv = new NhanVien();
        nv.setMaNhanVien("NV0001");
        nv.setHoTen("Cửa hàng trưởng");
        nv.setDangLamViec(true);
        PhienDangNhapService.macDinh()
                .datPhienDangNhap(new PhienDangNhap(tk, nv, EnumSet.allOf(Quyen.class)));
    }

    @AfterEach
    void donDep() {
        PhienDangNhapService.macDinh().datPhienDangNhap(null);
        khoCaiDat.clear();
    }

    private CaiDatService taoCaiDatService() {
        CaiDatDAO fakeDao =
                new CaiDatDAO() {
                    @Override
                    public String timGiaTri(String maCaiDat) {
                        return khoCaiDat.get(maCaiDat);
                    }

                    @Override
                    public Optional<CaiDat> timCaiDat(String maCaiDat) {
                        return Optional.empty();
                    }

                    @Override
                    public int themGiaTri(String maCaiDat, String giaTri, String tenDangNhap) {
                        khoCaiDat.put(maCaiDat, giaTri);
                        return 1;
                    }

                    @Override
                    public int capNhatGiaTri(String giaTri, String tenDangNhap, String maCaiDat) {
                        if (!khoCaiDat.containsKey(maCaiDat)) return 0;
                        khoCaiDat.put(maCaiDat, giaTri);
                        return 1;
                    }
                };
        NhatKyHeThongDAO fakeNhatKyDao = mock(NhatKyHeThongDAO.class);
        return new CaiDatService(
                fakeDao,
                new NhatKyHeThongService(fakeNhatKyDao, PhienDangNhapService.macDinh()),
                PhienDangNhapService.macDinh());
    }

    @Test
    void caiDatSoTienMoiDiemTichLuyDocVaCapNhatDong() throws Exception {
        CaiDatService service = taoCaiDatService();
        assertThat(service.laySoTienChoMoiDiemTichLuy()).isEqualTo(10_000L);

        try (AutoCloseable ignored = KetNoiGiaLap.chayTrongKetNoiGia()) {
            service.capNhatTichLuy(
                    25_000L, 1_000L, new long[] {0L, 2_000_000L, 5_000_000L, 10_000_000L});
        }

        assertThat(khoCaiDat.get("SO_TIEN_MOI_DIEM_TICH")).isEqualTo("25000");
        assertThat(service.laySoTienChoMoiDiemTichLuy()).isEqualTo(25_000L);
        assertThat(service.laySoTienChoMoiDiemTichLuy()).isNotEqualTo(10_000L);

        khoCaiDat.put("SO_TIEN_MOI_DIEM_TICH", "0");
        assertThatThrownBy(service::laySoTienChoMoiDiemTichLuy)
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                service.capNhatTichLuy(
                                        0L,
                                        0L,
                                        new long[] {0L, 1_000_000L, 2_000_000L, 3_000_000L}))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
