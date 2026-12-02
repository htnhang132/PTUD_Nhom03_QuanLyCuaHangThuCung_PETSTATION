package com.petstation.service.chung;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dao.banhang.HoaDonDAO;
import com.petstation.dao.banhang.PhieuDoiTraDAO;
import com.petstation.dao.chung.DanhMucDAO;
import com.petstation.dao.hethong.NhatKyHeThongDAO;
import com.petstation.dao.khachhang.ThuCungDAO;
import com.petstation.dao.khachhang.TichDiemDAO;
import com.petstation.dto.DongNghiepVu;
import com.petstation.dto.GioHang;
import com.petstation.model.chung.LoaiDanhMuc;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.khachhang.KhachHang;
import com.petstation.model.khachhang.ThuCung;
import com.petstation.service.banhang.BanHangService;
import com.petstation.service.banhang.GioHangService;
import com.petstation.service.hethong.NhatKyHeThongService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.service.khachhang.ThuCungService;
import com.petstation.service.khachhang.TichDiemService;
import com.petstation.support.HoTroDaoTest;
import com.petstation.util.DinhDang;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;

class DanhMucVaGioHangServiceTest extends HoTroDaoTest {

    @Test
    void danhMucVaGioHangServiceDungDaoInjectedVaMucKhuyenMaiCoKieu() {
        PhienDangNhapService phienService = new PhienDangNhapService();
        phienService.datPhienDangNhap(
                taoPhien(VaiTro.QUAN_LY_CUA_HANG, EnumSet.allOf(Quyen.class)));

        DateTimeFormatter dinhDang = DinhDang.NGAY_U;
        String tu = LocalDate.now().minusDays(1).format(dinhDang);
        String den = LocalDate.now().plusDays(1).format(dinhDang);

        DanhMucDAO danhMucDAO =
                giaLap(
                        DanhMucDAO.class,
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "nap" -> {
                                        LoaiDanhMuc loai = (LoaiDanhMuc) args[0];
                                        if (loai == LoaiDanhMuc.KHACH_HANG) {
                                            yield List.of(
                                                    new DongNghiepVu(
                                                            new Object[] {
                                                                "KH01",
                                                                "Nguyễn An",
                                                                "0901234567",
                                                                "",
                                                                "",
                                                                "",
                                                                "Vàng",
                                                                "10",
                                                                "Đang hoạt động"
                                                            }));
                                        }
                                        if (loai == LoaiDanhMuc.KHUYEN_MAI) {
                                            yield List.of(
                                                    new DongNghiepVu(
                                                            new Object[] {
                                                                "KM01",
                                                                "Giảm 10%",
                                                                "Giảm %",
                                                                "Cả đơn",
                                                                "10",
                                                                "100000",
                                                                tu,
                                                                den,
                                                                "Đang áp dụng"
                                                            }));
                                        }
                                        yield List.of();
                                    }
                                    default -> null;
                                });

        ThuCungDAO thuCungDAO =
                giaLap(
                        ThuCungDAO.class,
                        (proxy, method, args) -> {
                            if ("timThuCungHoatDong".equals(method.getName())
                                    && "TC01".equals(args[0])) {
                                ThuCung tc = new ThuCung("TC01");
                                tc.setKhachHang(new KhachHang("KH02"));
                                tc.setLoai("Chó");
                                tc.setCanNang(5.0);
                                return tc;
                            }
                            return null;
                        });

        NhatKyHeThongService nhatKyService =
                new NhatKyHeThongService(trong(NhatKyHeThongDAO.class), phienService);

        DanhMucService danhMucService = new DanhMucService(danhMucDAO, phienService, nhatKyService);
        ThuCungService thuCungService =
                new ThuCungService(thuCungDAO, danhMucService, phienService);

        assertThat(danhMucService.layLuaChonKhachHang()).containsExactly("KH01 - Nguyễn An");
        assertThat(thuCungService.layThuCungHoatDong("TC01").getLoai()).isEqualTo("Chó");
        assertThatThrownBy(() -> thuCungService.layThuCungHoatDong("TC404"))
                .isInstanceOf(IllegalStateException.class);

        BanHangService banHangService =
                new BanHangService(trong(HoaDonDAO.class), trong(PhieuDoiTraDAO.class));
        TichDiemService tichDiemService =
                new TichDiemService(trong(TichDiemDAO.class), nhatKyService, phienService);
        GioHang gio =
                new GioHangService(banHangService, tichDiemService, danhMucService, phienService)
                        .tao();
        gio.setCacDong(List.of(new GioHang.DongHang("SP01", "Hạt khô", 200_000L, 1)));

        GioHang.KhuyenMai kmTotNhat = gio.getKhuyenMaiTotNhat();
        assertThat(kmTotNhat).isNotNull();
        assertThat(kmTotNhat.getMa()).isEqualTo("KM01");
        assertThat(kmTotNhat.getSoTien()).isEqualTo(20_000L);
    }
}
