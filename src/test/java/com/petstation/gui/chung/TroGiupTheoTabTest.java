package com.petstation.gui.chung;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.gui.hethong.CaiDatPanel;
import com.petstation.gui.hethong.DoiMatKhauPanel;
import com.petstation.model.chung.MaManHinh;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

class TroGiupTheoTabTest extends HoTroGiaoDienTest {

    @Test
    void troGiupTheoDungTabDangChon() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    DangKyManHinh ds = new DangKyManHinh(phien, id -> {});
                    kiemTraTroGiupCacTab(
                            (CoSoPanel) ds.tao(MaManHinh.QUAN_LY_SPA),
                            "Điều phối phiếu Spa",
                            "Lập phiếu Spa",
                            "Lịch hẹn Spa");
                    kiemTraTroGiupCacTab(
                            (CoSoPanel) ds.tao(MaManHinh.QUAN_LY_LUU_TRU),
                            "Sơ đồ phòng lưu trú",
                            "Hợp đồng lưu trú");
                    kiemTraTroGiupCacTab(
                            new DanhMucNhieuTabPanel(
                                    new String[] {"Mật khẩu", "Cài đặt"},
                                    new JPanel[] {new DoiMatKhauPanel(), new CaiDatPanel(true)}),
                            "Đổi mật khẩu",
                            "Cài đặt hệ thống");
                });
    }

    private static void kiemTraTroGiupCacTab(CoSoPanel manHinh, String... tieuDe) {
        JTabbedPane tabs = timTatCaKieu(manHinh, JTabbedPane.class).get(0);
        assertThat(tabs.getTabCount()).isEqualTo(tieuDe.length);
        for (int i = 0; i < tieuDe.length; i++) {
            tabs.setSelectedIndex(i);
            assertThat(manHinh.layHuongDanTroGiup().tieuDe).isEqualTo(tieuDe[i]);
            assertThat(manHinh.layKhaNangThanhCongCu().coTheTroGiup()).isTrue();
        }
    }
}
