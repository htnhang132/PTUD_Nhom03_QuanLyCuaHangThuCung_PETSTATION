package com.petstation.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.util.BarcodeUsbServer.TrangThaiNhanMa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

class BarcodeUsbServerTest {
    private final HttpClient khachHttp = HttpClient.newHttpClient();
    private BarcodeUsbServer server;

    @AfterEach
    void dongServer() throws Exception {
        if (server != null) server.close();
        SwingUtilities.invokeAndWait(() -> {});
    }

    @Test
    void giuMaQuaNhieuYeuCauVaThuHoiMaCuKhiDoiMa() throws Exception {
        server = new BarcodeUsbServer(ma -> {}, 0);
        server.start();
        String maCu = server.getPairingCode();
        assertThat(goi("GET", "/health", maCu, "").statusCode()).isEqualTo(200);
        assertThat(goi("GET", "/health", maCu, "").statusCode()).isEqualTo(200);
        assertThat(server.getPairingCode()).isEqualTo(maCu);
        String maMoi = server.doiMaGhepNoi();
        assertThat(maMoi).matches("[A-F0-9]{16}").isNotEqualTo(maCu);
        assertThat(goi("GET", "/health", maCu, "").statusCode()).isEqualTo(401);
        assertThat(goi("GET", "/health", maMoi, "").statusCode()).isEqualTo(200);
    }

    @Test
    void kiemTraPhuongThucXacThucVaEan13TruocKhiNhan() throws Exception {
        CountDownLatch daNhan = new CountDownLatch(1);
        AtomicInteger soMa = new AtomicInteger();
        server =
                new BarcodeUsbServer(
                        ma -> {
                            soMa.incrementAndGet();
                            daNhan.countDown();
                        },
                        0);
        server.start();
        String ma = server.getPairingCode();
        assertThat(goi("GET", "/health", null, "").statusCode()).isEqualTo(401);
        assertThat(goi("GET", "/api/scan", ma, "").statusCode()).isEqualTo(405);
        assertThat(goi("POST", "/health", ma, "").statusCode()).isEqualTo(405);
        assertThat(goi("POST", "/api/scan/khac", ma, "2000000000015").statusCode()).isEqualTo(404);
        for (String sai : new String[] {"", "2000000000016", "1".repeat(65)}) {
            assertThat(goi("POST", "/api/scan", ma, sai).statusCode()).isEqualTo(400);
        }
        assertThat(goi("POST", "/api/scan", ma, "2000000000015").statusCode()).isEqualTo(202);
        assertThat(daNhan.await(3, TimeUnit.SECONDS)).isTrue();
        assertThat(soMa.get()).isEqualTo(1);
    }

    @Test
    void tamNgungTra409VaChiXuLyTrenEdtKhiSanSang() throws Exception {
        AtomicReference<TrangThaiNhanMa> trangThai =
                new AtomicReference<>(TrangThaiNhanMa.TAM_DUNG);
        AtomicInteger soMa = new AtomicInteger();
        server =
                new BarcodeUsbServer(
                        () -> {
                            assertThat(SwingUtilities.isEventDispatchThread()).isTrue();
                            return trangThai.get();
                        },
                        ma ->
                                () -> {
                                    assertThat(SwingUtilities.isEventDispatchThread()).isTrue();
                                    soMa.incrementAndGet();
                                },
                        0);
        server.start();
        String ma = server.getPairingCode();
        HttpResponse<String> health = goi("GET", "/health", ma, "");
        assertThat(health.statusCode()).isEqualTo(409);
        assertThat(health.body()).contains("SCANNER_PAUSED", "\"ready\":false");
        assertThat(goi("POST", "/api/scan", ma, "2000000000015").statusCode()).isEqualTo(409);
        assertThat(soMa.get()).isZero();
        trangThai.set(TrangThaiNhanMa.SAN_SANG);
        assertThat(goi("POST", "/api/scan", ma, "2000000000015").statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isEqualTo(1);
    }

    @Test
    void doiMaKhiYeuCauDangChoSeHuyMaDaXepHang() throws Exception {
        AtomicInteger soMa = new AtomicInteger();
        server =
                new BarcodeUsbServer(
                        () -> TrangThaiNhanMa.SAN_SANG,
                        ma -> {
                            SwingUtilities.invokeLater(() -> server.doiMaGhepNoi());
                            return soMa::incrementAndGet;
                        },
                        0);
        server.start();
        String maCu = server.getPairingCode();
        assertThat(goi("POST", "/api/scan", maCu, "2000000000015").statusCode()).isEqualTo(202);
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isZero();
        assertThat(goi("GET", "/health", maCu, "").statusCode()).isEqualTo(401);
    }

    @Test
    void hetThoiGianChoEdtKhongXuLyMaSauKhiGiaoDienRanh() throws Exception {
        AtomicInteger soMa = new AtomicInteger();
        server = new BarcodeUsbServer(ma -> soMa.incrementAndGet(), 0);
        server.start();
        CountDownLatch batDau = new CountDownLatch(1);
        CountDownLatch tiepTuc = new CountDownLatch(1);
        SwingUtilities.invokeLater(
                () -> {
                    batDau.countDown();
                    try {
                        tiepTuc.await();
                    } catch (InterruptedException loi) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(loi);
                    }
                });
        try {
            assertThat(batDau.await(3, TimeUnit.SECONDS)).isTrue();
            assertThat(
                            goi("POST", "/api/scan", server.getPairingCode(), "2000000000015")
                                    .statusCode())
                    .isEqualTo(503);
        } finally {
            tiepTuc.countDown();
        }
        SwingUtilities.invokeAndWait(() -> {});
        assertThat(soMa.get()).isZero();
    }

    @Test
    void dongServerGiaiPhongCongVaCoTheDongNhieuLan() throws Exception {
        server = new BarcodeUsbServer(ma -> {}, 0);
        server.start();
        int cong = server.getPort();
        server.close();
        server.close();
        server = new BarcodeUsbServer(ma -> {}, cong);
        server.start();
        assertThat(goi("GET", "/health", server.getPairingCode(), "").statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> goi(String cach, String duongDan, String ma, String noiDung)
            throws Exception {
        HttpRequest.Builder yeuCau =
                HttpRequest.newBuilder(
                                URI.create("http://127.0.0.1:" + server.getPort() + duongDan))
                        .timeout(Duration.ofSeconds(6));
        if (ma != null) yeuCau.header("X-PetStation-Token", ma);
        yeuCau.method(cach, HttpRequest.BodyPublishers.ofString(noiDung));
        return khachHttp.send(yeuCau.build(), HttpResponse.BodyHandlers.ofString());
    }
}
