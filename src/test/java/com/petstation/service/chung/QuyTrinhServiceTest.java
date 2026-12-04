package com.petstation.service.chung;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dao.banhang.HoaDonDAO;
import com.petstation.dao.banhang.PhieuDoiTraDAO;
import com.petstation.dao.chung.DanhMucDAO;
import com.petstation.dao.chung.QuyTrinhDAO;
import com.petstation.dao.hethong.NhatKyHeThongDAO;
import com.petstation.dao.khachhang.TichDiemDAO;
import com.petstation.dto.GioHang;
import com.petstation.dto.HotelDTO;
import com.petstation.dto.SpaDTO;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.khachhang.KhachHang;
import com.petstation.model.khachhang.ThuCung;
import com.petstation.model.luutru.HopDongLuuTru;
import com.petstation.model.luutru.PhongHotel;
import com.petstation.service.banhang.BanHangService;
import com.petstation.service.banhang.GioHangService;
import com.petstation.service.hethong.NhatKyHeThongService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.service.khachhang.TichDiemService;
import com.petstation.support.HoTroDaoTest;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

class QuyTrinhServiceTest extends HoTroDaoTest {

    @Test
    void quyTrinhServiceDungDaoCoKieuVaKiemTraBuocHopLe() {
        PhienDangNhapService phienService = new PhienDangNhapService();
        phienService.datPhienDangNhap(
                taoPhien(VaiTro.QUAN_LY_CUA_HANG, EnumSet.allOf(Quyen.class)));

        PhongHotel phong101 = new PhongHotel("P101", null, List.of(), "VIP", 200_000L, 1, "DANG_O");
        HopDongLuuTru hd99 = new HopDongLuuTru();
        hd99.setMaHopDong("HD99");
        HopDongLuuTru hd1 = new HopDongLuuTru();
        hd1.setMaHopDong("HD1");
        ThuCung thuMilo = new ThuCung();
        thuMilo.setTen("Milo");
        KhachHang khLan = new KhachHang();
        khLan.setHoTen("Lan");

        QuyTrinhDAO quyTrinhDAO =
                giaLap(
                        QuyTrinhDAO.class,
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "laySpa" ->
                                            Optional.of(
                                                    new SpaDTO.ThongTinBuocSpa(
                                                            "CHO_THUC_HIEN", false));
                                    case "layPhong" ->
                                            List.of(
                                                    new HotelDTO.TomTatPhong(
                                                            "P101", phong101, hd99, 1));
                                    case "layPhongChiTiet" -> List.of(phong101);
                                    case "layLichPhong" ->
                                            List.of(
                                                    new HotelDTO.ChiTietLichPhong(
                                                            phong101,
                                                            new HotelDTO.LichPhong(
                                                                    hd1,
                                                                    thuMilo,
                                                                    khLan,
                                                                    LocalDateTime.now()
                                                                            .minusHours(2),
                                                                    LocalDateTime.now()
                                                                            .plusDays(1)),
                                                            "DANG_O"));
                                    default -> List.of();
                                });

        BanHangService banHangService =
                new BanHangService(trong(HoaDonDAO.class), trong(PhieuDoiTraDAO.class));
        QuyTrinhService quyTrinhService =
                new QuyTrinhService(quyTrinhDAO, banHangService, phienService);

        DanhMucService danhMucService =
                new DanhMucService(
                        trong(DanhMucDAO.class),
                        phienService,
                        new NhatKyHeThongService(trong(NhatKyHeThongDAO.class), phienService));
        GioHang gio =
                new GioHangService(
                                banHangService,
                                new TichDiemService(
                                        trong(TichDiemDAO.class),
                                        new NhatKyHeThongService(
                                                trong(NhatKyHeThongDAO.class), phienService),
                                        phienService),
                                danhMucService,
                                phienService)
                        .tao();
        gio.getQuyTrinh().chonSpa("SPA0010");

        assertThatThrownBy(
                        () ->
                                quyTrinhService.chuyenBuoc(
                                        "CHON_GOI_SPA", "CAP_NHAT_TIEN_DO_SPA", gio))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("thêm dịch vụ");

        List<PhongHotel> dsPhong = quyTrinhService.layPhongHotel();
        assertThat(dsPhong).hasSize(1);
        assertThat(dsPhong.get(0).getDangO()).isNotNull();
        assertThat(dsPhong.get(0).getDangO().getHopDong().getMaHopDong()).isEqualTo("HD1");
    }
}
