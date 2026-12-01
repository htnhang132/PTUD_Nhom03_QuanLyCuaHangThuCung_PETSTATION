package com.petstation.gui.hethong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import com.petstation.gui.chung.HopThoai;
import com.petstation.gui.chung.TacVuNen;

import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

class CaiDatPanelTest {
    @Test
    void kiemTraDuLieuHopLeKhongTruyCapTabThuBa() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    try (var nen = mockStatic(TacVuNen.class);
                            var hop = mockStatic(HopThoai.class)) {
                        CaiDatPanel panel = taoPanel();
                        assertThat(tabs(panel).getTabCount()).isEqualTo(2);
                        assertThat(hopLe(panel)).isTrue();
                    }
                });
    }

    @Test
    void loiHienDungTabThucTeKeCaSauKhiDoiThuTuTab() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    try (var nen = mockStatic(TacVuNen.class);
                            var hop = mockStatic(HopThoai.class)) {
                        AtomicReference<String> thongBao = new AtomicReference<>();
                        hop.when(() -> HopThoai.hienThiCanhBao(any(Component.class), anyString()))
                                .thenAnswer(
                                        v -> {
                                            thongBao.set(v.getArgument(1));
                                            return null;
                                        });
                        CaiDatPanel panel = taoPanel();
                        inputs(panel).get("SO_GIO_TOI_DA_MOI_TUAN").setText("0");
                        assertThat(hopLe(panel)).isFalse();
                        assertThat(tabs(panel).getSelectedIndex()).isEqualTo(1);
                        assertThat(thongBao.get()).contains("Vận hành");
                        inputs(panel).get("SO_GIO_TOI_DA_MOI_TUAN").setText("40");
                        inputs(panel).get("PHI_TRA_PHONG_TRE").setText("-1");
                        assertThat(hopLe(panel)).isFalse();
                        assertThat(tabs(panel).getSelectedIndex()).isEqualTo(1);
                        inputs(panel).get("PHI_TRA_PHONG_TRE").setText("100000");
                        inputs(panel).get("THUE_VAT_PHAN_TRAM").setText("101");
                        assertThat(hopLe(panel)).isFalse();
                        assertThat(tabs(panel).getSelectedIndex()).isZero();
                        Component cuaHang = tabs(panel).getComponentAt(0);
                        tabs(panel).removeTabAt(0);
                        tabs(panel).addTab("Cửa hàng", cuaHang);
                        assertThat(hopLe(panel)).isFalse();
                        assertThat(tabs(panel).getSelectedIndex()).isEqualTo(1);
                    }
                });
    }

    private CaiDatPanel taoPanel() {
        CaiDatPanel panel = new CaiDatPanel(true);
        inputs(panel).values().forEach(t -> t.setText("0"));
        inputs(panel).get("TEN_CUA_HANG").setText("Pet Station Test");
        inputs(panel).get("SO_GIO_TOI_DA_MOI_TUAN").setText("40");
        return panel;
    }

    @SuppressWarnings("unchecked")
    private Map<String, JTextField> inputs(CaiDatPanel panel) {
        return field(panel, "cacDauVao", Map.class);
    }

    private JTabbedPane tabs(CaiDatPanel panel) {
        return field(panel, "tabCaiDat", JTabbedPane.class);
    }

    private <T> T field(CaiDatPanel panel, String ten, Class<T> kieu) {
        try {
            var f = CaiDatPanel.class.getDeclaredField(ten);
            f.setAccessible(true);
            return kieu.cast(f.get(panel));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private boolean hopLe(CaiDatPanel panel) {
        try {
            var m = CaiDatPanel.class.getDeclaredMethod("kiemTraHopLeTruocKhiLuu");
            m.setAccessible(true);
            return (Boolean) m.invoke(panel);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
