package com.petstation.gui.spa;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dto.MucLuaChon;
import com.petstation.gui.chung.thanhphan.BieuMauTruong;
import com.petstation.model.khachhang.ThuCung;
import com.petstation.model.spa.GoiDichVuSpa;
import com.petstation.model.spa.LichHen;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

class LapPhieuSpaPanelTest extends HoTroGiaoDienTest {

    @Test
    void lapPhieuSpaLocVaChonThuCungKhiNhanLichHen() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    try {
                        Method laDangHoatDong =
                                LapPhieuSpaPanel.class.getDeclaredMethod(
                                        "laDangHoatDong", Object.class);
                        laDangHoatDong.setAccessible(true);
                        assertThat((boolean) laDangHoatDong.invoke(null, "Đang hoạt động"))
                                .isTrue();
                        assertThat((boolean) laDangHoatDong.invoke(null, "Hoạt động")).isTrue();
                        assertThat((boolean) laDangHoatDong.invoke(null, "HOAT_DONG")).isTrue();
                        assertThat((boolean) laDangHoatDong.invoke(null, "Ngừng hoạt động"))
                                .isFalse();

                        LapPhieuSpaPanel panel = new LapPhieuSpaPanel(s -> {}, () -> {}, () -> {});
                        Object[] khach = new Object[] {"KH000001", "Nguyễn Văn A", "0901234567"};
                        List<Object[]> dsThu = new ArrayList<>();
                        Object[] thuActive = new Object[14];
                        thuActive[0] = "TC000001";
                        thuActive[1] = "Milo";
                        thuActive[8] = "KH000001 - Nguyễn Văn A";
                        thuActive[13] = "Đang hoạt động";
                        Object[] thuInactive = new Object[14];
                        thuInactive[0] = "TC000002";
                        thuInactive[1] = "Bean";
                        thuInactive[8] = "KH000001 - Nguyễn Văn A";
                        thuInactive[13] = "Ngừng hoạt động";
                        Object[] thuKhac = new Object[14];
                        thuKhac[0] = "TC000003";
                        thuKhac[1] = "Kiki";
                        thuKhac[8] = "KH000002 - Trần B";
                        thuKhac[13] = "Đang hoạt động";
                        dsThu.add(thuActive);
                        dsThu.add(thuInactive);
                        dsThu.add(thuKhac);

                        LichHen lh = new LichHen();
                        lh.setMaLichHen("LH0001");
                        ThuCung tc = new ThuCung();
                        tc.setMaThuCung("TC000001");
                        tc.setTen("Milo");
                        GoiDichVuSpa dv = new GoiDichVuSpa();
                        dv.setMaGoi("DV01");
                        dv.setTenGoi("Tắm cơ bản");
                        lh.setThuCung(tc);
                        lh.setDichVu(dv);

                        Method apDung =
                                LapPhieuSpaPanel.class.getDeclaredMethod(
                                        "apDungNhanLichHen", Object[].class);
                        apDung.setAccessible(true);
                        apDung.invoke(
                                panel,
                                (Object)
                                        new Object[] {
                                            "LH0001",
                                            lh,
                                            khach,
                                            dsThu,
                                            List.of(new MucLuaChon("DV01", "Tắm cơ bản"))
                                        });

                        Field fCboThu = LapPhieuSpaPanel.class.getDeclaredField("cboThuCung");
                        fCboThu.setAccessible(true);
                        JComboBox<?> cboThu = (JComboBox<?>) fCboThu.get(panel);
                        assertThat(cboThu.getItemCount()).isEqualTo(1);
                        BieuMauTruong.LuaChon daChon =
                                (BieuMauTruong.LuaChon) cboThu.getSelectedItem();
                        assertThat(daChon).isNotNull();
                        assertThat(daChon.giaTri()).isEqualTo("TC000001");
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    @Test
    void lapPhieuSpaVanNhapDuocCanNangKhiCuaSoHep() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    try {
                        LapPhieuSpaPanel panel = new LapPhieuSpaPanel(s -> {}, () -> {}, () -> {});
                        Field field = LapPhieuSpaPanel.class.getDeclaredField("oCanNang");
                        field.setAccessible(true);
                        JTextField canNang = (JTextField) field.get(panel);
                        for (int width : new int[] {1146, 900}) {
                            for (int i = 0; i < 3; i++) veLenAnh(panel, width, 700);
                            assertThat(canNang.getWidth()).isGreaterThanOrEqualTo(100);
                            assertThat(canNang.getHeight()).isGreaterThanOrEqualTo(24);
                            luuAnhNeuCauHinh(
                                    veLenAnh(panel, width, 700), "spa_lap_phieu_" + width + ".png");
                        }
                    } catch (ReflectiveOperationException e) {
                        throw new RuntimeException(e);
                    }
                });
    }
}
