package com.petstation.util;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;

public final class BarcodeUsbServer implements AutoCloseable {
    public enum TrangThaiNhanMa {
        SAN_SANG(200, "READY", "PetStation is ready"),
        TAM_DUNG(409, "SCANNER_PAUSED", "Open the POS screen before scanning"),
        HET_PHIEN(401, "SESSION_ENDED", "Employee session has changed"),
        KHONG_CO_QUYEN(403, "FORBIDDEN", "Employee cannot scan products");

        private final int maHttp;
        private final String ma;
        private final String thongBao;

        TrangThaiNhanMa(int maHttp, String ma, String thongBao) {
            this.maHttp = maHttp;
            this.ma = ma;
            this.thongBao = thongBao;
        }
    }

    private static final Logger LOG = LoggerFactory.getLogger(BarcodeUsbServer.class);
    public static final int DEFAULT_PORT = 8765;
    private static final int MAX_BODY_BYTES = 64;
    private static final String TOKEN_HEADER = "X-PetStation-Token";

    private final HttpServer server;
    private final ExecutorService executor;
    private final Supplier<TrangThaiNhanMa> layTrangThai;
    private final Function<String, Runnable> chuanBiNhanMa;
    private volatile String pairingCode;
    private volatile boolean daKhoiDong;
    private boolean daDong;

    public BarcodeUsbServer(Consumer<String> onBarcode) throws IOException {
        this(onBarcode, DEFAULT_PORT);
    }

    public BarcodeUsbServer(Consumer<String> onBarcode, int port) throws IOException {
        this(() -> TrangThaiNhanMa.SAN_SANG, taoBoNhan(onBarcode), port);
    }

    private static Function<String, Runnable> taoBoNhan(Consumer<String> onBarcode) {
        Objects.requireNonNull(onBarcode, "onBarcode");
        return barcode -> () -> onBarcode.accept(barcode);
    }

    public BarcodeUsbServer(
            Supplier<TrangThaiNhanMa> layTrangThai,
            Function<String, Runnable> chuanBiNhanMa,
            int port)
            throws IOException {
        this.layTrangThai = Objects.requireNonNull(layTrangThai, "layTrangThai");
        this.chuanBiNhanMa = Objects.requireNonNull(chuanBiNhanMa, "chuanBiNhanMa");
        this.pairingCode = taoMaGhepNoi();
        this.server =
                HttpServer.create(
                        new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        this.executor =
                Executors.newFixedThreadPool(
                        2,
                        task -> {
                            Thread thread = new Thread(task, "petstation-usb-scanner");
                            thread.setDaemon(true);
                            return thread;
                        });
        server.setExecutor(executor);
        server.createContext("/health", this::xuLyKiemTraKetNoi);
        server.createContext("/api/scan", this::xuLyQuetMa);
    }

    public synchronized void start() {
        if (daDong) throw new IllegalStateException("Máy quét đã đóng.");
        if (daKhoiDong) return;
        server.start();
        daKhoiDong = true;
    }

    public String getPairingCode() {
        return pairingCode;
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    public synchronized String doiMaGhepNoi() {
        if (daDong) throw new IllegalStateException("Máy quét đã đóng.");
        pairingCode = taoMaGhepNoi();
        return pairingCode;
    }

    private void xuLyKiemTraKetNoi(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                send(exchange, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
                return;
            }
            if (!daXacThuc(exchange)) {
                send(exchange, 401, "{\"ok\":false,\"message\":\"Invalid pairing code\"}");
                return;
            }
            kiemTraVaNhanMa(exchange, null);
        }
    }

    private void xuLyQuetMa(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"/api/scan".equals(exchange.getRequestURI().getPath())) {
                send(exchange, 404, "{\"ok\":false,\"message\":\"Not found\"}");
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                send(exchange, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
                return;
            }
            if (!daXacThuc(exchange)) {
                send(exchange, 401, "{\"ok\":false,\"message\":\"Invalid pairing code\"}");
                return;
            }
            byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length == 0 || body.length > MAX_BODY_BYTES) {
                send(exchange, 400, "{\"ok\":false,\"message\":\"Invalid request body\"}");
                return;
            }
            String barcode = new String(body, StandardCharsets.UTF_8).trim();
            if (!hopLeEan13(barcode)) {
                send(
                        exchange,
                        400,
                        "{\"ok\":false,\"message\":\"Barcode must be a valid EAN-13\"}");
                return;
            }
            kiemTraVaNhanMa(exchange, barcode);
        } catch (RuntimeException exception) {
            LOG.warn("Lỗi xử lý mã vạch từ máy quét USB.", exception);
            try {
                send(exchange, 500, "{\"ok\":false,\"message\":\"Desktop handler error\"}");
            } catch (IOException ex) {
                LOG.debug("Không gửi được phản hồi lỗi 500 tới máy quét USB.", ex);
            }
        }
    }

    private boolean daXacThuc(HttpExchange exchange) {
        return daXacThuc(exchange.getRequestHeaders().getFirst(TOKEN_HEADER));
    }

    private boolean daXacThuc(String supplied) {
        if (supplied == null) return false;
        return MessageDigest.isEqual(
                pairingCode.getBytes(StandardCharsets.UTF_8),
                supplied.trim().getBytes(StandardCharsets.UTF_8));
    }

    private void kiemTraVaNhanMa(HttpExchange exchange, String barcode) throws IOException {
        String maYeuCau = exchange.getRequestHeaders().getFirst(TOKEN_HEADER);
        AtomicBoolean conHieuLuc = new AtomicBoolean(true);
        FutureTask<TrangThaiNhanMa> tacVu =
                new FutureTask<>(() -> chuanBiTrenEdt(maYeuCau, barcode, conHieuLuc));
        SwingUtilities.invokeLater(tacVu);
        try {
            TrangThaiNhanMa trangThai = tacVu.get(2, TimeUnit.SECONDS);
            if (trangThai == TrangThaiNhanMa.SAN_SANG && barcode != null) {
                send(exchange, 202, "{\"ok\":true,\"barcode\":\"" + barcode + "\"}");
            } else {
                guiTrangThai(exchange, trangThai);
            }
        } catch (TimeoutException loi) {
            conHieuLuc.set(false);
            tacVu.cancel(false);
            send(
                    exchange,
                    503,
                    "{\"ok\":false,\"message\":\"Desktop is busy; check the cart before"
                            + " retrying\"}");
        } catch (InterruptedException loi) {
            conHieuLuc.set(false);
            tacVu.cancel(false);
            Thread.currentThread().interrupt();
            send(exchange, 503, "{\"ok\":false,\"message\":\"Desktop request interrupted\"}");
        } catch (ExecutionException loi) {
            conHieuLuc.set(false);
            LOG.warn("Không kiểm tra được trạng thái máy quét.", loi.getCause());
            send(exchange, 500, "{\"ok\":false,\"message\":\"Desktop handler error\"}");
        }
    }

    private TrangThaiNhanMa chuanBiTrenEdt(
            String maYeuCau, String barcode, AtomicBoolean conHieuLuc) {
        if (!daKhoiDong || !conHieuLuc.get() || !daXacThuc(maYeuCau)) {
            return TrangThaiNhanMa.HET_PHIEN;
        }
        TrangThaiNhanMa trangThai = Objects.requireNonNull(layTrangThai.get());
        if (trangThai == TrangThaiNhanMa.SAN_SANG && barcode != null) {
            Runnable xuLy = Objects.requireNonNull(chuanBiNhanMa.apply(barcode));
            // Xếp xử lý riêng để hộp thoại tìm hàng không giữ kết nối HTTP đang chờ.
            SwingUtilities.invokeLater(
                    () -> {
                        if (!daKhoiDong || !conHieuLuc.get() || !daXacThuc(maYeuCau)) return;
                        try {
                            xuLy.run();
                        } catch (RuntimeException loi) {
                            LOG.warn("Không xử lý được mã vạch đã nhận.", loi);
                        }
                    });
        }
        return trangThai;
    }

    private static void guiTrangThai(HttpExchange exchange, TrangThaiNhanMa trangThai)
            throws IOException {
        boolean sanSang = trangThai == TrangThaiNhanMa.SAN_SANG;
        send(
                exchange,
                trangThai.maHttp,
                "{\"ok\":"
                        + sanSang
                        + ",\"ready\":"
                        + sanSang
                        + ",\"code\":\""
                        + trangThai.ma
                        + "\",\"message\":\""
                        + trangThai.thongBao
                        + "\"}");
    }

    private static boolean hopLeEan13(String value) {
        if (value == null || !value.matches("\\d{13}")) return false;
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = value.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int checkDigit = (10 - sum % 10) % 10;
        return checkDigit == value.charAt(12) - '0';
    }

    private static String taoMaGhepNoi() {
        byte[] bytes = new byte[8];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes).toUpperCase();
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Connection", "close");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    @Override
    public synchronized void close() {
        if (daDong) return;
        daDong = true;
        daKhoiDong = false;
        server.stop(0);
        executor.shutdownNow();
    }
}
