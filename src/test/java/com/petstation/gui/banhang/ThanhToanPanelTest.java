package com.petstation.gui.banhang;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dao.banhang.PhienLamViecDAO;
import com.petstation.dto.GioHang;
import com.petstation.gui.chung.NutDinhDang;
import com.petstation.model.chung.LoaiPhieuDoiTra;
import com.petstation.model.chung.PhuongThuc;
import com.petstation.service.banhang.CaThuNganService;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.awt.GridLayout;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

class ThanhToanPanelTest extends HoTroGiaoDienTest {

    @Test
    void thanhToanPanelCoDanCotNutHuyTheoCheDoDoiHang() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    try {
                        GioHang gioAo =
                                new GioHang(
                                        new GioHang.ChinhSach() {
                                            @Override
                                            public List<GioHang.MucKhuyenMai> layKhuyenMai() {
                                                return List.of();
                                            }

                                            @Override
                                            public long kiemTraVoucher(
                                                    String ma,
                                                    String khachHang,
                                                    String nguon,
                                                    long tamTinh) {
                                                return 0;
                                            }

                                            @Override
                                            public GioHang.BienLai thanhToan(
                                                    GioHang gio,
                                                    PhuongThuc phuongThuc,
                                                    long daNhan,
                                                    String thuNgan) {
                                                return null;
                                            }
                                        });
                        PhienLamViecDAO daoGia =
                                (PhienLamViecDAO)
                                        Proxy.newProxyInstance(
                                                PhienLamViecDAO.class.getClassLoader(),
                                                new Class<?>[] {PhienLamViecDAO.class},
                                                (proxy, method, args) ->
                                                        method.getReturnType()
                                                                        .equals(Optional.class)
                                                                ? Optional.empty()
                                                                : null);
                        ThanhToanPanel panel =
                                new ThanhToanPanel(
                                        gioAo, new CaThuNganService(daoGia), "NV0001", id -> {});

                        Field fKhungPhu = ThanhToanPanel.class.getDeclaredField("khungThaoTacPhu");
                        fKhungPhu.setAccessible(true);
                        JPanel khungPhu = (JPanel) fKhungPhu.get(panel);
                        Field fTreoDoi = ThanhToanPanel.class.getDeclaredField("btnTreoDoi");
                        fTreoDoi.setAccessible(true);
                        NutDinhDang btnTreoDoi = (NutDinhDang) fTreoDoi.get(panel);

                        assertThat(btnTreoDoi.isVisible()).isFalse();
                        assertThat(((GridLayout) khungPhu.getLayout()).getColumns()).isEqualTo(1);

                        gioAo.setNguon(LoaiPhieuDoiTra.DOI_HANG.maDB(), "HD0001");
                        Method capNhat =
                                ThanhToanPanel.class.getDeclaredMethod("capNhatNhanNutQuayLai");
                        capNhat.setAccessible(true);
                        capNhat.invoke(panel);

                        assertThat(btnTreoDoi.isVisible()).isTrue();
                        assertThat(((GridLayout) khungPhu.getLayout()).getColumns()).isEqualTo(2);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }
}
