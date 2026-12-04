package com.petstation.integration;

import static com.petstation.database.ThaoTacSQL.capNhat;
import static com.petstation.database.ThaoTacSQL.laySo;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dao.banhang.impl.HoaDonDAOImpl;
import com.petstation.dao.banhang.impl.PhieuDoiTraDAOImpl;
import com.petstation.service.banhang.DoiTraService;
import com.petstation.service.hethong.CaiDatService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "PETSTATION_SQL_TESTS", matches = "true")
class TichDiemSQLTest extends HoTroSQLServer {

    @Test
    void thanhToanDungTyLeCaiDatMoiVaGiuDiemHoaDonCu() {
        try {
            tinhHuong(
                    () -> {
                        capNhat(
                                "UPDATE cai_dat SET gia_tri='25000' WHERE"
                                        + " ma_cai_dat='SO_TIEN_MOI_DIEM_TICH'");
                        CaiDatService.macDinh().xoaBoDem();
                        assertThat(DoiTraService.tinhDiemChenhLech(120000)).isEqualTo(4);
                        String hd = thu(gio(1));
                        long tong = laySo("SELECT tong_tien FROM hoa_don WHERE ma_hoa_don=?", hd);
                        long diemCu = tong / 25000;
                        assertThat(laySo("SELECT diem_cong FROM hoa_don WHERE ma_hoa_don=?", hd))
                                .isEqualTo(diemCu);
                        capNhat(
                                "UPDATE cai_dat SET gia_tri='10000' WHERE"
                                        + " ma_cai_dat='SO_TIEN_MOI_DIEM_TICH'");
                        CaiDatService.macDinh().xoaBoDem();
                        var daLuu = new HoaDonDAOImpl().layThongTinIn(hd).orElseThrow();
                        assertThat(daLuu.tinhDiemCong(10000)).isEqualTo((int) diemCu);
                        assertThat(daLuu.getDiemCongSnapshot()).isEqualTo((int) diemCu);
                        kiemTraDiemHoaDonDaLuu(hd, (int) diemCu);
                        capNhat("UPDATE hoa_don SET diem_cong=0 WHERE ma_hoa_don=?", hd);
                        kiemTraDiemHoaDonDaLuu(hd, 0);
                        String hdMoi = thu(gio(1));
                        assertThat(laySo("SELECT diem_cong FROM hoa_don WHERE ma_hoa_don=?", hdMoi))
                                .isEqualTo(
                                        laySo(
                                                        "SELECT tong_tien FROM hoa_don WHERE"
                                                                + " ma_hoa_don=?",
                                                        hdMoi)
                                                / 10000);
                    });
        } finally {
            CaiDatService.macDinh().xoaBoDem();
        }
    }

    private void kiemTraDiemHoaDonDaLuu(String maHoaDon, int diemDaLuu) {
        var hoaDonDAO = new HoaDonDAOImpl();
        var doiTraDAO = new PhieuDoiTraDAOImpl();
        assertThat(hoaDonDAO.timBienLai(maHoaDon).orElseThrow().tinhDiemCong(10000))
                .isEqualTo(diemDaLuu);
        assertThat(hoaDonDAO.layThongTinIn(maHoaDon).orElseThrow().tinhDiemCong(10000))
                .isEqualTo(diemDaLuu);
        assertThat(doiTraDAO.timHoaDon(maHoaDon))
                .singleElement()
                .satisfies(hd -> assertThat(hd.tinhDiemCong(10000)).isEqualTo(diemDaLuu));
        assertThat(doiTraDAO.timHoaDonGanDay(3))
                .filteredOn(hd -> maHoaDon.equals(hd.getMaHoaDon()))
                .singleElement()
                .satisfies(hd -> assertThat(hd.tinhDiemCong(10000)).isEqualTo(diemDaLuu));
        assertThat(doiTraDAO.timDongGoc(maHoaDon, sp).orElseThrow().getHoaDon().tinhDiemCong(10000))
                .isEqualTo(diemDaLuu);
    }
}
