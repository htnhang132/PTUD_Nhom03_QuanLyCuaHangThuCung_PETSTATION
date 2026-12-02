package com.petstation.gui.chung;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

class DanhMucThuGonTest extends HoTroGiaoDienTest {

    @Test
    void quanLyDanhMucKhopTienToVaAnThaoTacPhuKhiThuGon() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    try {
                        var cauHinh =
                                QuanLyDanhMucPanel.CauHinh.tao("Thú cưng", "thú cưng")
                                        .datTruongDau(1)
                                        .themThaoTacBoSung("+ Thêm thú cưng", d -> null);
                        List<QuanLyDanhMucPanel.TruongDuLieu> truong =
                                List.of(
                                        QuanLyDanhMucPanel.TruongDuLieu.chuyenThanhChuoi("Mã")
                                                .batBuoc(),
                                        QuanLyDanhMucPanel.TruongDuLieu.tao(
                                                        "Khách hàng",
                                                        QuanLyDanhMucPanel.Kieu.HOP_CHON)
                                                .datLuaChon(
                                                        "KH000001 - Nguyễn Văn A",
                                                        "KH000002 - Trần B"));
                        List<Object[]> dong = new ArrayList<>();
                        dong.add(new Object[] {"TC0001", "KH000001"});

                        QuanLyDanhMucPanel panel = new QuanLyDanhMucPanel(cauHinh, truong, dong);
                        panel.moSuaTheoKhoa("TC0001");

                        Field fDauVao = QuanLyDanhMucPanel.class.getDeclaredField("cacDauVao");
                        fDauVao.setAccessible(true);
                        Object[] dauVao = (Object[]) fDauVao.get(panel);
                        JComboBox<?> cboKhach = (JComboBox<?>) dauVao[1];
                        assertThat(cboKhach.getSelectedItem()).isEqualTo("KH000001 - Nguyễn Văn A");

                        Field fPhu = QuanLyDanhMucPanel.class.getDeclaredField("khungThaoTacPhu");
                        fPhu.setAccessible(true);
                        JPanel khungPhu = (JPanel) fPhu.get(panel);
                        assertThat(khungPhu.isVisible()).isTrue();

                        panel.batCheDoThuGon(() -> {});
                        assertThat(khungPhu.isVisible()).isFalse();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }
}
