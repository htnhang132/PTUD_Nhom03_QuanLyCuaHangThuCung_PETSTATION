package com.petstation.dto;

import com.petstation.model.banhang.ChiTietHoaDon;

import java.util.Objects;

/** Dữ liệu tra cứu hạn mức đổi, không phải một dòng chứng từ đổi trả. */
public final class DongHoaDonDoiTra {
    private final ChiTietHoaDon chiTietHoaDon;
    private final int soLuongDaDoi;

    public DongHoaDonDoiTra(ChiTietHoaDon chiTietHoaDon, int soLuongDaDoi) {
        this.chiTietHoaDon = Objects.requireNonNull(chiTietHoaDon);
        if (soLuongDaDoi < 0 || soLuongDaDoi > chiTietHoaDon.getSoLuong())
            throw new IllegalArgumentException("Số lượng đã đổi không hợp lệ.");
        this.soLuongDaDoi = soLuongDaDoi;
    }

    public ChiTietHoaDon getChiTietHoaDon() {
        return chiTietHoaDon;
    }

    public int getSoLuongDaDoi() {
        return soLuongDaDoi;
    }
}
