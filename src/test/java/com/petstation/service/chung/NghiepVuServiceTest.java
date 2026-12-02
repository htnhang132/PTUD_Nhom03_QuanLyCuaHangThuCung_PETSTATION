package com.petstation.service.chung;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dao.chung.LuaChonNghiepVuDAO;
import com.petstation.dao.chung.NghiepVuDAO;
import com.petstation.dao.chung.NghiepVuDAO.ThongTinBang;
import com.petstation.dto.DongNghiepVu;
import com.petstation.dto.MucLuaChon;
import com.petstation.model.chung.LoaiNghiepVu;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.support.HoTroDaoTest;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class NghiepVuServiceTest extends HoTroDaoTest {

    @Test
    void nghiepVuServiceDungDaoCoKieuVaLocGioTreoTheoTaiKhoan() {
        PhienDangNhapService phienService = new PhienDangNhapService();
        phienService.datPhienDangNhap(
                taoPhien(VaiTro.NHAN_VIEN_BAN_HANG, EnumSet.allOf(Quyen.class)));
        AtomicReference<String> taiKhoanTruyenVao = new AtomicReference<>("");

        NghiepVuDAO nghiepVuDAO =
                giaLap(
                        NghiepVuDAO.class,
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "layThongTin" ->
                                            new ThongTinBang("Lô hàng", new String[] {"Mã", "Tên"});
                                    case "layCacDong" -> {
                                        taiKhoanTruyenVao.set((String) args[1]);
                                        yield List.of(
                                                new DongNghiepVu("7", new Object[] {"TREO-1"}));
                                    }
                                    default -> null;
                                });
        LuaChonNghiepVuDAO luaChonDAO =
                giaLap(
                        LuaChonNghiepVuDAO.class,
                        (proxy, method, args) -> List.of(new MucLuaChon("TC01", "TC01 - Milo")));

        NghiepVuService service = new NghiepVuService(nghiepVuDAO, luaChonDAO, phienService);

        assertThat(service.layDinhNghia(LoaiNghiepVu.LO_HANG).tieuDe()).isEqualTo("Lô hàng");
        List<DongNghiepVu> dong = service.layCacDong(LoaiNghiepVu.GIO_HANG_TREO);
        assertThat(dong).hasSize(1);
        assertThat(dong.get(0).layMa()).isEqualTo("7");
        assertThat(taiKhoanTruyenVao.get()).isEqualTo("NV0001");
        assertThat(service.layLuaChonThuCung()).hasSize(1);
    }
}
