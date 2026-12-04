package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dao.thongke.impl.ThongKeDAOImpl;
import com.petstation.dto.GioHang;
import com.petstation.service.banhang.GioHangService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class BaoCaoSQLTest extends HoTroSQLServer {

    @Test
    void baoCaoVoucherGhiRoTongGiamHoaDonCoKhuyenMai() {
        tinhHuong(
                () -> {
                    capNhat(
                            "INSERT"
                                + " chuong_trinh_khuyen_mai(ma_chuong_trinh,ten,loai_giam,gia_tri,bat_dau,ket_thuc,nguon,trang_thai,don_toi_thieu)"
                                + " VALUES(?,N'Ưu đãi"
                                + " thử','SO_TIEN',20000,DATEADD(day,-1,GETDATE()),DATEADD(day,1,GETDATE()),'PRODUCT','HOAT_DONG',0)",
                            "KM" + nv);
                    GioHang g = gio(2);
                    assertThat(g.apDungVoucher(vc)).isNull();
                    String hd = thu(g);
                    long giam = laySo("SELECT giam_gia FROM hoa_don WHERE ma_hoa_don=?", hd);
                    assertThat(giam).isGreaterThan(10000);
                    var dong =
                            new ThongKeDAOImpl()
                                            .laySuDungVoucher(
                                                    LocalDate.now(), LocalDate.now().plusDays(1))
                                            .stream()
                                            .filter(r -> vc.equals(r.thanhHang()[0]))
                                            .findFirst()
                                            .orElseThrow();
                    assertThat(((Number) dong.thanhHang()[3]).longValue()).isEqualTo(giam);
                });
    }

    @Test
    void baoCaoTopMuoiTheoTienThucThuVoiMuoiMotSanPham() {
        tinhHuong(
                () -> {
                    Map<String, Long> doanhThu = new HashMap<>();
                    for (int i = 0; i < 11; i++) {
                        String ma = sp + i;
                        String lo = "L" + ma;
                        long gia = i == 10 ? 5000000 : i == 0 ? 110000 : 100000L * (i + 1);
                        int sl = i == 0 ? 5 : 1;
                        capNhat(
                                "INSERT"
                                    + " san_pham(ma_san_pham,ten,nhom_hang,don_vi_tinh,gia_ban,gia_nhap_gan_nhat)"
                                    + " VALUES(?,?,N'Phụ kiện',N'Cái',?,10000)",
                                ma,
                                "Xếp hạng " + i,
                                gia);
                        capNhat(
                                "INSERT"
                                    + " lo_hang(ma_lo,ma_san_pham,so_lo,ngay_nhap,han_su_dung,so_luong_nhap,so_luong_ton)"
                                    + " VALUES(?,?,?,GETDATE(),DATEADD(day,60,GETDATE()),10,10)",
                                lo,
                                ma,
                                lo);
                        GioHang g = new GioHangService().tao();
                        g.setCacDong(List.of(new GioHang.DongHang(ma, "Xếp hạng " + i, gia, sl)));
                        String hd = thu(g);
                        doanhThu.put(
                                ma, laySo("SELECT tong_tien FROM hoa_don WHERE ma_hoa_don=?", hd));
                    }
                    var ketQua =
                            new ThongKeDAOImpl()
                                    .laySanPhamBanChay(
                                            LocalDate.now(), LocalDate.now().plusDays(1), nv);
                    var mongDoi =
                            doanhThu.entrySet().stream()
                                    .sorted(Entry.<String, Long>comparingByValue().reversed())
                                    .limit(10)
                                    .map(Entry::getKey)
                                    .toList();
                    assertThat(ketQua).hasSize(10);
                    assertThat(ketQua)
                            .extracting(r -> r.thanhHang()[0])
                            .containsExactlyElementsOf(mongDoi);
                    assertThat(ketQua.get(0).getSoBanSauTra()).isEqualTo(1);
                    assertThat(ketQua.stream().mapToDouble(r -> r.getDoanhThu()).sum())
                            .isEqualTo(mongDoi.stream().mapToLong(doanhThu::get).sum());
                });
    }

    @Test
    void baoCaoDungGiaVonDaChotVaKhongDoanGiaVonLichSu() {
        tinhHuong(
                () -> {
                    String hd = thu(gio(5));
                    capNhat("UPDATE san_pham SET gia_nhap_gan_nhat=90000 WHERE ma_san_pham=?", sp);
                    var dao = new ThongKeDAOImpl();
                    LocalDate homNay = LocalDate.now();
                    var baoCao = dao.layDoanhThuHoanTat(homNay, homNay.plusDays(1), nv);
                    assertThat(baoCao).hasSize(1);
                    double doanhThuThuan = ((Number) baoCao.get(0).thanhHang()[5]).doubleValue();
                    assertThat(baoCao.get(0).thanhHang()[6]).isEqualTo(doanhThuThuan - 250000.0);
                    capNhat(
                            "DELETE a FROM phan_bo_lo_hoa_don a JOIN chi_tiet_hoa_don c ON"
                                + " c.ma_hoa_don=a.ma_hoa_don AND c.ma_hang_muc=a.ma_hang_muc WHERE"
                                + " c.ma_hoa_don=?",
                            hd);
                    assertThat(
                                    dao.layDoanhThuHoanTat(homNay, homNay.plusDays(1), nv)
                                            .get(0)
                                            .thanhHang()[6])
                            .isNull();
                });
    }
}
