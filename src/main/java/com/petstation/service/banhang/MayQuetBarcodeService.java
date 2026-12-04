package com.petstation.service.banhang;

import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.Quyen;
import com.petstation.util.BarcodeUsbServer;
import com.petstation.util.BarcodeUsbServer.TrangThaiNhanMa;

import java.io.IOException;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Giữ một kết nối máy quét cho phiên; callback giao diện được transport đưa về EDT. */
public final class MayQuetBarcodeService implements AutoCloseable {
    private final PhienDangNhap chuSoHuu;
    private final Supplier<PhienDangNhap> layPhien;
    private final BarcodeUsbServer server;
    private volatile BoNhanMa boNhan;
    private volatile boolean daDong;

    private static final class BoNhanMa {
        private final Consumer<String> xuLy;
        private final BooleanSupplier sanSang;
        private final Supplier<String> layKhoaGio;

        private BoNhanMa(
                Consumer<String> xuLy, BooleanSupplier sanSang, Supplier<String> layKhoaGio) {
            this.xuLy = Objects.requireNonNull(xuLy);
            this.sanSang = Objects.requireNonNull(sanSang);
            this.layKhoaGio = Objects.requireNonNull(layKhoaGio);
        }
    }

    public MayQuetBarcodeService(PhienDangNhap chuSoHuu, Supplier<PhienDangNhap> layPhien, int cong)
            throws IOException {
        this.chuSoHuu = Objects.requireNonNull(chuSoHuu);
        this.layPhien = Objects.requireNonNull(layPhien);
        kiemTraPhienVaQuyen();
        server = new BarcodeUsbServer(this::layTrangThaiNhanMa, this::chuanBiNhan, cong);
        server.start();
    }

    public boolean thuocPhien(PhienDangNhap phien) {
        return chuSoHuu == phien;
    }

    public String layMaGhepNoi() {
        return server.getPairingCode();
    }

    public int layCong() {
        return server.getPort();
    }

    public void kichHoat(
            Consumer<String> xuLy, BooleanSupplier sanSang, Supplier<String> layKhoaGio) {
        kiemTraPhienVaQuyen();
        boNhan = new BoNhanMa(xuLy, sanSang, layKhoaGio);
    }

    public void tamNgung(Consumer<String> xuLy) {
        BoNhanMa hienTai = boNhan;
        if (hienTai != null && hienTai.xuLy == xuLy) boNhan = null;
    }

    public String doiMaGhepNoi() {
        kiemTraPhienVaQuyen();
        return server.doiMaGhepNoi();
    }

    public TrangThaiNhanMa layTrangThaiNhanMa() {
        if (daDong || layPhien.get() != chuSoHuu) return TrangThaiNhanMa.HET_PHIEN;
        if (!chuSoHuu.kiemTraCo(Quyen.BAN_HANG)) return TrangThaiNhanMa.KHONG_CO_QUYEN;
        BoNhanMa hienTai = boNhan;
        return hienTai != null && hienTai.sanSang.getAsBoolean()
                ? TrangThaiNhanMa.SAN_SANG
                : TrangThaiNhanMa.TAM_DUNG;
    }

    private Runnable chuanBiNhan(String barcode) {
        BoNhanMa lucNhan = boNhan;
        String khoaGio = lucNhan.layKhoaGio.get();
        String maGhepNoi = layMaGhepNoi();
        return () -> {
            // Mã đang chờ không được chuyển sang màn hình, hóa đơn hoặc nhân viên mới.
            if (boNhan != lucNhan
                    || layTrangThaiNhanMa() != TrangThaiNhanMa.SAN_SANG
                    || !Objects.equals(khoaGio, lucNhan.layKhoaGio.get())
                    || !Objects.equals(maGhepNoi, layMaGhepNoi())) return;
            lucNhan.xuLy.accept(barcode);
        };
    }

    private void kiemTraPhienVaQuyen() {
        if (daDong || layPhien.get() != chuSoHuu) {
            throw new SecurityException("Phiên kết nối máy quét đã kết thúc.");
        }
        if (!chuSoHuu.kiemTraCo(Quyen.BAN_HANG)) {
            throw new SecurityException("Bạn không có quyền quét mã bán hàng.");
        }
    }

    @Override
    public void close() {
        daDong = true;
        boNhan = null;
        server.close();
    }
}
