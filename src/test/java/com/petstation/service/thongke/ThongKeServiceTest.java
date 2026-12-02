package com.petstation.service.thongke;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dao.hethong.CaiDatDAO;
import com.petstation.dao.hethong.NhatKyHeThongDAO;
import com.petstation.dao.thongke.ThongKeDAO;
import com.petstation.dto.ChiTietBaoCao;
import com.petstation.dto.ChiTietBaoCao.DoanhThuTheoNgay;
import com.petstation.dto.KhoangNgay;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.service.hethong.CaiDatService;
import com.petstation.service.hethong.NhatKyHeThongService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.support.HoTroDaoTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class ThongKeServiceTest extends HoTroDaoTest {

    @Test
    void thongKeVaChiTietThongKeDungDaoInjectedVaPhanQuyen() {
        PhienDangNhapService phienService = new PhienDangNhapService();
        ChiTietBaoCao baoCaoMau = new ChiTietBaoCao(new String[] {"Mã"}, List.of(), 0);
        AtomicReference<String> nhanVienDaTruyen = new AtomicReference<>("__UNSET__");

        ThongKeDAO thongKeDAO =
                giaLap(
                        ThongKeDAO.class,
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "layDoanhThuTheoNgay" -> {
                                        nhanVienDaTruyen.set((String) args[2]);
                                        yield List.of(
                                                new DoanhThuTheoNgay(LocalDate.now(), 250_000));
                                    }
                                    case "layChiTiet" -> {
                                        nhanVienDaTruyen.set((String) args[3]);
                                        yield baoCaoMau;
                                    }
                                    default -> List.of();
                                });

        NhatKyHeThongService nhatKyService =
                new NhatKyHeThongService(trong(NhatKyHeThongDAO.class), phienService);
        CaiDatService caiDatService =
                new CaiDatService(trong(CaiDatDAO.class), nhatKyService, phienService);

        ThongKeService thongKeService = new ThongKeService(thongKeDAO, caiDatService, phienService);
        ChiTietThongKeService chiTietService = new ChiTietThongKeService(thongKeDAO, phienService);

        phienService.datPhienDangNhap(
                taoPhien(VaiTro.NHAN_VIEN_BAN_HANG, EnumSet.of(Quyen.XEM_BAO_CAO_CA)));

        KhoangNgay ky = KhoangNgay.ganDay(7);
        assertThat(thongKeService.layDoanhThuTheoNgay(ky)).hasSize(1);
        assertThat(nhanVienDaTruyen.get()).isEqualTo("NV0001");

        assertThatThrownBy(() -> chiTietService.lay("Công nợ nhà cung cấp", "Hiện tại", ky))
                .isInstanceOf(SecurityException.class);

        phienService.datPhienDangNhap(
                taoPhien(VaiTro.QUAN_LY_CUA_HANG, EnumSet.allOf(Quyen.class)));
        assertThat(chiTietService.lay("Công nợ nhà cung cấp", "Hiện tại", ky)).isSameAs(baoCaoMau);
        assertThat(nhanVienDaTruyen.get()).isNull();
    }
}
