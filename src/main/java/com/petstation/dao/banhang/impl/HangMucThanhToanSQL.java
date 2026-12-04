package com.petstation.dao.banhang.impl;

import com.petstation.database.ThaoTacSQL;

/** Danh mục chung để khóa dòng hóa đơn tham chiếu được sản phẩm, Spa hoặc Hotel. */
final class HangMucThanhToanSQL {
    private HangMucThanhToanSQL() {}

    static String dangKy(String maSanPham, String maDichVu) {
        boolean laSanPham = maSanPham != null && !maSanPham.isBlank();
        String ma = laSanPham ? maSanPham : maDichVu;
        if (ma == null || ma.isBlank())
            throw new IllegalArgumentException("Dòng hóa đơn thiếu mã hạng mục thanh toán.");
        if (laSanPham) {
            ThaoTacSQL.capNhat(
                    "INSERT hang_muc_thanh_toan(ma_hang_muc,ma_san_pham,ma_goi,loai)"
                            + " SELECT ma_san_pham,ma_san_pham,NULL,'SAN_PHAM' FROM san_pham p"
                            + " WHERE p.ma_san_pham=? AND NOT EXISTS(SELECT 1 FROM"
                            + " hang_muc_thanh_toan WITH(UPDLOCK,HOLDLOCK) WHERE ma_hang_muc=?)",
                    ma,
                    ma);
        } else if ("HOTEL-ROOM".equals(ma)) {
            ThaoTacSQL.capNhat(
                    "INSERT hang_muc_thanh_toan(ma_hang_muc,ma_san_pham,ma_goi,loai)"
                            + " SELECT ?,NULL,NULL,'HOTEL' WHERE NOT EXISTS(SELECT 1 FROM"
                            + " hang_muc_thanh_toan WITH(UPDLOCK,HOLDLOCK) WHERE ma_hang_muc=?)",
                    ma,
                    ma);
        } else {
            ThaoTacSQL.capNhat(
                    "INSERT hang_muc_thanh_toan(ma_hang_muc,ma_san_pham,ma_goi,loai)"
                            + " SELECT ma_goi,NULL,ma_goi,'SPA' FROM goi_dich_vu_spa g"
                            + " WHERE g.ma_goi=? AND NOT EXISTS(SELECT 1 FROM"
                            + " hang_muc_thanh_toan WITH(UPDLOCK,HOLDLOCK) WHERE ma_hang_muc=?)",
                    ma,
                    ma);
        }
        String loai = laSanPham ? "SAN_PHAM" : "HOTEL-ROOM".equals(ma) ? "HOTEL" : "SPA";
        if (ThaoTacSQL.laySo(
                        "SELECT COUNT(*) FROM hang_muc_thanh_toan WHERE ma_hang_muc=? AND loai=?",
                        ma,
                        loai)
                != 1)
            throw new IllegalArgumentException(
                    "Mã hạng mục không tồn tại hoặc trùng loại khác: " + ma);
        return ma;
    }
}
