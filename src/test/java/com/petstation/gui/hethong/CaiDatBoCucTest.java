package com.petstation.gui.hethong;

import static org.assertj.core.api.Assertions.assertThat;

import com.formdev.flatlaf.FlatLightLaf;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

class CaiDatBoCucTest extends HoTroGiaoDienTest {

    @Test
    void caiDatGomHaiTabVaThaoTacCoDinhOCuoiTrang() throws Exception {
        LookAndFeel giaoDienCu = UIManager.getLookAndFeel();
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
            SwingUtilities.invokeAndWait(
                    () -> {
                        try {
                            CaiDatPanel panel = new CaiDatPanel(true);
                            JTabbedPane tabs = timTatCaKieu(panel, JTabbedPane.class).get(0);
                            assertThat(tabs.getTabCount()).isEqualTo(2);
                            assertThat(tabs.getTitleAt(0)).isEqualTo("Cửa hàng và thanh toán");
                            assertThat(tabs.getTitleAt(1)).isEqualTo("Vận hành");
                            JButton datLai = timNutTheoTen(panel, "Đặt lại cấu hình");
                            JButton luu = timNutTheoTen(panel, "Lưu cài đặt");
                            assertThat(datLai).isNotNull();
                            assertThat(luu).isNotNull();
                            assertThat(datLai.getParent()).isSameAs(luu.getParent());
                            assertThat(datLai.getParent().getComponents())
                                    .containsExactly(datLai, luu);
                            for (int width : new int[] {1665, 1100, 1366, 900}) {
                                for (int tab = 0; tab < tabs.getTabCount(); tab++) {
                                    tabs.setSelectedIndex(tab);
                                    BufferedImage anh = null;
                                    for (int i = 0; i < 4; i++) anh = veLenAnh(panel, width, 680);
                                    assertThat(datLai.getY()).isEqualTo(luu.getY());
                                    assertThat(datLai.getX() + datLai.getWidth())
                                            .isLessThan(luu.getX());
                                    assertThat(luu.getX() + luu.getWidth())
                                            .isLessThanOrEqualTo(luu.getParent().getWidth());
                                    JScrollPane cuon = (JScrollPane) tabs.getSelectedComponent();
                                    kiemTraNhanCaiDatKhongBiRutGon(cuon);
                                    assertThat(cuon.getViewport().getView().getWidth())
                                            .as("Nội dung tab nằm trong cửa sổ %d px", width)
                                            .isLessThanOrEqualTo(cuon.getViewport().getWidth());
                                    List<JPanel> cacCot =
                                            timTatCaKieu(cuon, JPanel.class).stream()
                                                    .filter(
                                                            p ->
                                                                    "cotNhomCaiDat"
                                                                            .equals(p.getName()))
                                                    .toList();
                                    assertThat(cacCot).hasSize(2);
                                    assertThat(cacCot.get(0).getHeight())
                                            .isEqualTo(cacCot.get(1).getHeight());
                                    for (JPanel cot : cacCot) {
                                        Component theCuoi =
                                                cot.getComponent(cot.getComponentCount() - 1);
                                        assertThat(theCuoi.getY() + theCuoi.getHeight())
                                                .as(
                                                        "Đáy thẻ khớp đáy cột ở tab %d, %d px",
                                                        tab, width)
                                                .isEqualTo(cot.getHeight());
                                    }
                                    luuAnhNeuCauHinh(
                                            anh, "cai-dat-tab-" + tab + "-" + width + ".png");
                                }
                            }
                            CaiDatPanel chiXem = new CaiDatPanel(false);
                            assertThat(timNutTheoTen(chiXem, "Đặt lại cấu hình").isEnabled())
                                    .isFalse();
                        } catch (Exception ex) {
                            throw new AssertionError(ex);
                        }
                    });
        } finally {
            UIManager.setLookAndFeel(giaoDienCu);
        }
    }

    private static void kiemTraNhanCaiDatKhongBiRutGon(Container tab) {
        for (JLabel nhan : timTatCaKieu(tab, JLabel.class)) {
            if (nhan.getText() == null || nhan.getText().startsWith("<html>")) continue;
            int rongChu = nhan.getFontMetrics(nhan.getFont()).stringWidth(nhan.getText());
            assertThat(nhan.getWidth() - nhan.getInsets().left - nhan.getInsets().right)
                    .as("Nhãn phải hiện đầy đủ: %s", nhan.getText())
                    .isGreaterThanOrEqualTo(rongChu + 2);
        }
    }
}
