package com.petstation.gui.chung;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import javax.swing.SwingUtilities;

class NutDieuHuongTest extends HoTroGiaoDienTest {

    @Test
    void nutMuiTenVeIconVaChuyenTrangThaiSachSe() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    NutDinhDang btn = new NutDinhDang("Thao tác khác ▾", NutDinhDang.KieuNut.PHU);
                    assertThat(btn.getText()).isEqualTo("Thao tác khác");
                    assertThat(btn.getIcon()).isNotNull();
                    BufferedImage anh = veLenAnh(btn, 140, 34);
                    assertThat(anh.getRGB(70, 17)).isNotEqualTo(0);

                    btn.setText("Thu gọn ▴");
                    assertThat(btn.getText()).isEqualTo("Thu gọn");
                    assertThat(btn.getIcon()).isNotNull();
                });
    }
}
