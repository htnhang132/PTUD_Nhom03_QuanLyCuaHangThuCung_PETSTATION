package com.petstation.gui.banhang;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dto.GioHang;
import com.petstation.service.banhang.MayQuetBarcodeService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

class MayQuetBarcodePanelTest extends HoTroGiaoDienTest {
    private final HttpClient khachHttp = HttpClient.newHttpClient();
    private final CardLayout boCuc = new CardLayout();
    private JPanel goc;
    private LapHoaDonPanel pos;
    private GioHang gio;
    private MayQuetBarcodeService mayQuet;

    @BeforeEach
    void taoPos() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    GioHang.ChinhSach chinhSach =
                            (GioHang.ChinhSach)
                                    Proxy.newProxyInstance(
                                            GioHang.ChinhSach.class.getClassLoader(),
                                            new Class<?>[] {GioHang.ChinhSach.class},
                                            (p, m, a) ->
                                                    m.getReturnType() == List.class
                                                            ? List.of()
                                                            : m.getReturnType() == long.class
                                                                    ? 0L
                                                                    : null);
                    gio = new GioHang(chinhSach);
                    pos = new LapHoaDonPanel(gio, id -> {});
                    try {
                        napSanPhamMau();
                    } catch (Exception loi) {
                        throw new IllegalStateException(loi);
                    }
                    goc = new JPanel(boCuc);
                    goc.add(pos, "POS");
                    goc.add(new JPanel(), "THANH_TOAN");
                    goc.setSize(1100, 680);
                    goc.addNotify();
                    boTri(goc);
                });
        mayQuet = PhienDangNhapService.macDinh().layMayQuetBarcode();
    }

    @AfterEach
    void dongPos() throws Exception {
        if (goc != null) SwingUtilities.invokeAndWait(goc::removeNotify);
    }

    @Test
    void chuyenThanhToanVaMoHoaDonMoiVanQuetDuocBangMaCu() throws Exception {
        String ma = mayQuet.layMaGhepNoi();
        assertThat(quet(ma).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(
                () -> {
                    assertThat(gio.getCacDong()).hasSize(1);
                    boCuc.show(goc, "THANH_TOAN");
                });
        assertThat(quet(ma).statusCode()).isEqualTo(409);
        SwingUtilities.invokeAndWait(
                () -> {
                    gio.xoa();
                    boCuc.show(goc, "POS");
                });
        assertThat(mayQuet.layMaGhepNoi()).isEqualTo(ma);
        assertThat(quet(ma).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(
                () -> {
                    assertThat(gio.getCacDong()).hasSize(1);
                    assertThat(gio.getCacDong().get(0).getSoLuong()).isEqualTo(1);
                });
    }

    @Test
    void tuChoiQuetKhiDangGhiTienDangChoSanPhamHoacGiuDonDichVu() throws Exception {
        String ma = mayQuet.layMaGhepNoi();
        SwingUtilities.invokeAndWait(() -> datCo("dangTaiSanPham", true));
        assertThat(quet(ma).statusCode()).isEqualTo(409);
        SwingUtilities.invokeAndWait(
                () -> {
                    datCo("dangTaiSanPham", false);
                    gio.setNguon("HOTEL", "HDHT01");
                });
        assertThat(quet(ma).statusCode()).isEqualTo(409);
        SwingUtilities.invokeAndWait(
                () -> {
                    gio.xoa();
                    try {
                        Field f = GioHang.class.getDeclaredField("dangGhiThanhToan");
                        f.setAccessible(true);
                        f.setBoolean(gio, true);
                    } catch (Exception loi) {
                        throw new IllegalStateException(loi);
                    }
                });
        assertThat(quet(ma).statusCode()).isEqualTo(409);
        SwingUtilities.invokeAndWait(() -> assertThat(gio.getCacDong()).isEmpty());
    }

    @Test
    void nutDoiMaThuHoiMaCuVaNamGonTrongBoCucHep() throws Exception {
        String maCu = mayQuet.layMaGhepNoi();
        SwingUtilities.invokeAndWait(
                () -> {
                    JButton doiMa = timNutTheoTen(pos, "Đổi mã");
                    assertThat(doiMa).isNotNull();
                    doiMa.doClick();
                    JLabel nhan = (JLabel) layTruong("nhanKetNoiUsb");
                    boTri(goc);
                    assertThat(doiMa.getX()).isGreaterThanOrEqualTo(nhan.getX() + nhan.getWidth());
                    assertThat(doiMa.getX() + doiMa.getWidth())
                            .isLessThanOrEqualTo(doiMa.getParent().getWidth());
                    luuAnh();
                });
        assertThat(mayQuet.layMaGhepNoi()).isNotEqualTo(maCu);
        assertThat(quet(maCu).statusCode()).isEqualTo(401);
        assertThat(quet(mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(202);
    }

    private void napSanPhamMau() throws Exception {
        Class<?> kieu = Class.forName("com.petstation.gui.banhang.LapHoaDonPanel$SanPham");
        Constructor<?> ctor =
                kieu.getDeclaredConstructor(
                        String.class, String.class, long.class, int.class, String.class);
        ctor.setAccessible(true);
        Field cache = LapHoaDonPanel.class.getDeclaredField("danhSachSanPhamCache");
        cache.setAccessible(true);
        cache.set(
                pos,
                List.of(
                        ctor.newInstance(
                                "SPDEMO", "Hạt dinh dưỡng demo", 100000L, 50, "2000000000015")));
        datCo("dangTaiSanPham", false);
    }

    private Object layTruong(String ten) {
        try {
            Field f = LapHoaDonPanel.class.getDeclaredField(ten);
            f.setAccessible(true);
            return f.get(pos);
        } catch (Exception loi) {
            throw new IllegalStateException(loi);
        }
    }

    private void datCo(String ten, boolean giaTri) {
        try {
            Field f = LapHoaDonPanel.class.getDeclaredField(ten);
            f.setAccessible(true);
            f.setBoolean(pos, giaTri);
        } catch (Exception loi) {
            throw new IllegalStateException(loi);
        }
    }

    private HttpResponse<String> quet(String ma) throws Exception {
        HttpRequest request =
                HttpRequest.newBuilder(
                                URI.create("http://127.0.0.1:" + mayQuet.layCong() + "/api/scan"))
                        .timeout(Duration.ofSeconds(6))
                        .header("X-PetStation-Token", ma)
                        .POST(HttpRequest.BodyPublishers.ofString("2000000000015"))
                        .build();
        return khachHttp.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void boTri(Component c) {
        if (c instanceof Container container) {
            container.doLayout();
            for (Component con : container.getComponents()) boTri(con);
        }
    }

    private void luuAnh() {
        try {
            File thuMuc = new File("target/test-evidence");
            assertThat(thuMuc.isDirectory() || thuMuc.mkdirs()).isTrue();
            BufferedImage anh = new BufferedImage(1100, 680, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = anh.createGraphics();
            goc.printAll(g);
            g.dispose();
            ImageIO.write(anh, "png", new File(thuMuc, "usb-pos-1100.png"));
        } catch (Exception loi) {
            throw new IllegalStateException(loi);
        }
    }
}
