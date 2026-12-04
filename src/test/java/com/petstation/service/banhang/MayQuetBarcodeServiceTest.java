package com.petstation.service.banhang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.service.hethong.PhienDangNhapService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;

class MayQuetBarcodeServiceTest {
    private final HttpClient khachHttp = HttpClient.newHttpClient();
    private final PhienDangNhap chuSoHuu = taoPhien("NV01", Set.of(Quyen.BAN_HANG));
    private final AtomicReference<PhienDangNhap> phienHienTai = new AtomicReference<>(chuSoHuu);
    private MayQuetBarcodeService mayQuet;
    private final AtomicInteger soMa = new AtomicInteger();
    private final Consumer<String> boNhan = ma -> soMa.incrementAndGet();

    @AfterEach
    void donDep() throws Exception {
        if (mayQuet != null) mayQuet.close();
        SwingUtilities.invokeAndWait(() -> {});
    }

    @Test
    void giuMaKhiRoiPosVaQuayLaiNhieuHoaDon() throws Exception {
        taoMayQuet();
        String ma = mayQuet.layMaGhepNoi();
        SwingUtilities.invokeAndWait(() -> mayQuet.kichHoat(boNhan, () -> true, () -> "HD01"));
        assertThat(goi("POST", ma).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> mayQuet.tamNgung(boNhan));
        assertThat(goi("POST", ma).statusCode()).isEqualTo(409);
        SwingUtilities.invokeAndWait(() -> mayQuet.kichHoat(boNhan, () -> true, () -> "HD02"));
        assertThat(mayQuet.layMaGhepNoi()).isEqualTo(ma);
        assertThat(goi("POST", ma).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isEqualTo(2);
    }

    @Test
    void maDangChoKhongDuocThemSangGioHangMoi() throws Exception {
        taoMayQuet();
        AtomicReference<String> khoaGio = new AtomicReference<>("HD01");
        AtomicBoolean daDatChuyenGio = new AtomicBoolean();
        Supplier<String> layKhoa =
                () -> {
                    String khoa = khoaGio.get();
                    if (daDatChuyenGio.compareAndSet(false, true)) {
                        SwingUtilities.invokeLater(() -> khoaGio.set("HD02"));
                    }
                    return khoa;
                };
        SwingUtilities.invokeAndWait(() -> mayQuet.kichHoat(boNhan, () -> true, layKhoa));
        assertThat(goi("POST", mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isZero();
        assertThat(goi("POST", mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isEqualTo(1);
    }

    @Test
    void roiVaMoLaiPosHuyMaCuDaChoNgayCaKhiGioChuaDoi() throws Exception {
        taoMayQuet();
        AtomicBoolean daDatChuyen = new AtomicBoolean();
        Supplier<String> layKhoa =
                () -> {
                    if (daDatChuyen.compareAndSet(false, true))
                        SwingUtilities.invokeLater(
                                () -> {
                                    mayQuet.tamNgung(boNhan);
                                    mayQuet.kichHoat(boNhan, () -> true, () -> "HD01");
                                });
                    return "HD01";
                };
        SwingUtilities.invokeAndWait(() -> mayQuet.kichHoat(boNhan, () -> true, layKhoa));
        assertThat(goi("POST", mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isZero();
    }

    @Test
    void doiPhienHoacThuHoiQuyenChanCaApiVaThaoTacService() throws Exception {
        taoMayQuet();
        SwingUtilities.invokeAndWait(() -> mayQuet.kichHoat(boNhan, () -> true, () -> "HD01"));
        chuSoHuu.setCacQuyen(Set.of());
        assertThat(goi("POST", mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(403);
        assertThatThrownBy(() -> mayQuet.doiMaGhepNoi()).isInstanceOf(SecurityException.class);
        chuSoHuu.setCacQuyen(Set.of(Quyen.BAN_HANG));
        phienHienTai.set(taoPhien("NV02", Set.of(Quyen.BAN_HANG)));
        assertThat(goi("POST", mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(401);
        assertThatThrownBy(() -> mayQuet.kichHoat(boNhan, () -> true, () -> "HD02"))
                .isInstanceOf(SecurityException.class);
        assertThat(soMa.get()).isZero();
    }

    @Test
    void tuChoiKhoiTaoNeuKhongCoQuyenBanHang() {
        PhienDangNhap khongQuyen = taoPhien("NV03", Set.of());
        assertThatThrownBy(() -> new MayQuetBarcodeService(khongQuyen, () -> khongQuyen, 0))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void phienQuanLyDongKetNoiKhiDangXuatVaKhongDongNhamMayQuetNhanVienMoi() throws Exception {
        PhienDangNhapService quanLyPhien = new PhienDangNhapService();
        try {
            quanLyPhien.datPhienDangNhap(chuSoHuu);
            MayQuetBarcodeService cu = quanLyPhien.layMayQuetBarcode();
            String maCu = cu.layMaGhepNoi();
            quanLyPhien.datPhienDangNhap(chuSoHuu);
            assertThat(quanLyPhien.layMayQuetBarcode()).isSameAs(cu);
            quanLyPhien.datPhienDangNhap(null);
            assertThatThrownBy(() -> quanLyPhien.layMayQuetBarcode())
                    .isInstanceOf(IllegalStateException.class);
            PhienDangNhap moi = taoPhien("NV02", Set.of(Quyen.BAN_HANG));
            quanLyPhien.datPhienDangNhap(moi);
            mayQuet = quanLyPhien.layMayQuetBarcode();
            assertThat(mayQuet.layMaGhepNoi()).isNotEqualTo(maCu);
            SwingUtilities.invokeAndWait(() -> mayQuet.kichHoat(boNhan, () -> true, () -> "HD02"));
            assertThat(goi("GET", maCu).statusCode()).isEqualTo(401);
            quanLyPhien.dongMayQuetBarcode(chuSoHuu);
            assertThat(goi("GET", mayQuet.layMaGhepNoi()).statusCode()).isEqualTo(200);
        } finally {
            quanLyPhien.datPhienDangNhap(null);
        }
    }

    private void taoMayQuet() throws Exception {
        mayQuet = new MayQuetBarcodeService(chuSoHuu, phienHienTai::get, 0);
    }

    private HttpResponse<String> goi(String cach, String ma) throws Exception {
        String path = "GET".equals(cach) ? "/health" : "/api/scan";
        HttpRequest request =
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + mayQuet.layCong() + path))
                        .timeout(Duration.ofSeconds(6))
                        .header("X-PetStation-Token", ma)
                        .method(
                                cach,
                                HttpRequest.BodyPublishers.ofString(
                                        "POST".equals(cach) ? "2000000000015" : ""))
                        .build();
        return khachHttp.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static PhienDangNhap taoPhien(String maNv, Set<Quyen> quyen) {
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap(maNv);
        tk.setVaiTro(VaiTro.NHAN_VIEN_BAN_HANG);
        NhanVien nv = new NhanVien();
        nv.setMaNhanVien(maNv);
        return new PhienDangNhap(tk, nv, quyen);
    }
}
