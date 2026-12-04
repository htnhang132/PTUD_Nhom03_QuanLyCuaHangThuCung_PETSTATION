package com.petstation.dao.thongke.impl;

import static com.petstation.dao.thongke.impl.ThongKeDAOImpl.docSoNgayTonDong;
import static com.petstation.database.ThaoTacSQL.truyVan;

import com.petstation.dto.ChiTietBaoCao;
import com.petstation.dto.KhoangNgay;

import java.util.ArrayList;
import java.util.List;

/** Truy vấn các dòng chứng từ khi mở chi tiết từ báo cáo thống kê. */
final class ChiTietThongKeSQL {

    ChiTietBaoCao layChiTiet(String baoCao, String goc, KhoangNgay ky, String maNhanVien) {
        Object tu = ky.getTuNgay(), den = ky.getCanTren();
        if (baoCao.contains("doanh thu")) {
            return layChiTietDoanhThu(goc, tu, den, maNhanVien);
        }
        if (baoCao.contains("hàng hóa")) {
            return layChiTietHangHoa(goc, tu, den, maNhanVien);
        }
        if (baoCao.contains("Spa")) {
            return layChiTietSpa(goc, tu, den, maNhanVien);
        }
        if (baoCao.contains("lưu trú")) {
            return layChiTietLuuTru(goc, tu, den, maNhanVien);
        }
        if (baoCao.contains("khách hàng")) {
            return layChiTietKhachHang(goc, tu, den);
        }
        if (baoCao.contains("Công nợ")) {
            return layChiTietCongNo(goc, tu, den);
        }
        if (baoCao.contains("nhân viên")) {
            return layChiTietNhanVien(goc, tu, den);
        }
        throw new IllegalArgumentException("Báo cáo chưa được đăng ký chi tiết: " + baoCao);
    }

    private ChiTietBaoCao layChiTietDoanhThu(String goc, Object tu, Object den, String maNhanVien) {
        if (goc.equals("Theo khung giờ") || goc.equals("Theo thứ trong tuần")) {
            return layChiTietDoanhThuKhungGioHoacThu(
                    goc.equals("Theo khung giờ"), tu, den, maNhanVien);
        }
        String nguon =
                "CASE WHEN EXISTS(SELECT 1 FROM phieu_tiep_nhan_spa t WHERE"
                        + " t.ma_hoa_don=h.ma_hoa_don) THEN 'Spa' WHEN EXISTS(SELECT 1 FROM"
                        + " hop_dong_luu_tru t WHERE t.ma_hoa_don=h.ma_hoa_don) THEN 'Hotel' ELSE"
                        + " N'Hàng hóa' END";
        String noiNhanVienCa =
                " JOIN phien_lam_viec s ON s.ma_phien=h.ma_phien JOIN nhan_vien n ON"
                        + " n.ma_nhan_vien=s.ma_nhan_vien";
        List<Object[]> cacDong =
                goc.equals("Doanh thu hoàn tất")
                        ? truyVan(
                                "SELECT h.ma_hoa_don,h.thanh_toan_luc,"
                                        + nguon
                                        + ",COALESCE(h.hinh_thuc_thanh_toan, N'Chưa rõ'),"
                                        + "COALESCE(n.ho_ten, N'Chưa rõ'),"
                                        + "COALESCE(s.ten_ca, N'Ngoài ca'),"
                                        + "h.tong_tien+COALESCE((SELECT SUM(tien_coc) FROM"
                                        + " hop_dong_luu_tru t WHERE t.ma_hoa_don=h.ma_hoa_don AND"
                                        + " t.da_nhan_coc=1),0)-COALESCE((SELECT SUM(CASE WHEN"
                                        + " p.chenh_lech < 0 THEN -p.chenh_lech ELSE 0 END) FROM"
                                        + " phieu_doi_tra p WHERE p.ma_hoa_don=h.ma_hoa_don AND"
                                        + " p.trang_thai='HOAN_TAT'),0) FROM hoa_don h"
                                        + noiNhanVienCa
                                        + " WHERE h.trang_thai='DA_THANH_TOAN' AND"
                                        + " h.thanh_toan_luc>=? AND h.thanh_toan_luc<? AND (? IS"
                                        + " NULL OR s.ma_nhan_vien = ?)",
                                tu,
                                den,
                                maNhanVien,
                                maNhanVien)
                        : truyVanChiTietDoanhThuChiaTach(nguon, noiNhanVienCa, maNhanVien, tu, den);
        int nhom =
                switch (goc) {
                    case "Theo thanh toán" -> 3;
                    case "Theo thu ngân" -> 4;
                    case "Theo ca" -> 5;
                    case "Theo nguồn" -> 2;
                    default -> 1;
                };
        return new ChiTietBaoCao(
                new String[] {
                    "Chứng từ", "Thời gian", "Nguồn", "Phương thức", "Thu ngân", "Ca", "Số tiền"
                },
                cacDong,
                nhom);
    }

    private ChiTietBaoCao layChiTietDoanhThuKhungGioHoacThu(
            boolean theoGio, Object tu, Object den, String maNhanVien) {
        String nhanNhom =
                theoGio
                        ? "RIGHT('0' + CAST(DATEPART(hour, h.thanh_toan_luc) AS varchar(2)), 2)"
                                + " + ':00 - ' + RIGHT('0' + CAST(DATEPART(hour,"
                                + " h.thanh_toan_luc) + 1 AS varchar(2)), 2) + ':00'"
                        : "CASE ((DATEPART(weekday, h.thanh_toan_luc) + @@DATEFIRST - 1) % 7)"
                                + " WHEN 0 THEN N'Chủ nhật' WHEN 1 THEN N'Thứ 2' WHEN 2 THEN"
                                + " N'Thứ 3' WHEN 3 THEN N'Thứ 4' WHEN 4 THEN N'Thứ 5' WHEN 5"
                                + " THEN N'Thứ 6' ELSE N'Thứ 7' END";
        return new ChiTietBaoCao(
                new String[] {
                    "Hóa đơn",
                    "Thời gian",
                    theoGio ? "Khung giờ" : "Thứ",
                    "Thu ngân",
                    "Ca",
                    "Phương thức",
                    "Doanh thu"
                },
                truyVan(
                        "SELECT h.ma_hoa_don,h.thanh_toan_luc,"
                                + nhanNhom
                                + ",COALESCE(n.ho_ten, N'Chưa rõ'),"
                                + "COALESCE(s.ten_ca, N'Ngoài ca'),"
                                + "COALESCE(h.hinh_thuc_thanh_toan, N'Chưa rõ'),h.tong_tien"
                                + " FROM hoa_don h JOIN phien_lam_viec s ON"
                                + " s.ma_phien=h.ma_phien JOIN nhan_vien n ON"
                                + " n.ma_nhan_vien=s.ma_nhan_vien WHERE"
                                + " h.trang_thai='DA_THANH_TOAN' AND h.thanh_toan_luc>=? AND"
                                + " h.thanh_toan_luc<? AND (? IS NULL OR s.ma_nhan_vien = ?)"
                                + " ORDER BY h.thanh_toan_luc DESC",
                        tu,
                        den,
                        maNhanVien,
                        maNhanVien),
                2);
    }

    private List<Object[]> truyVanChiTietDoanhThuChiaTach(
            String nguon, String noiNhanVienCa, String maNhanVien, Object tu, Object den) {
        List<Object[]> cacDong =
                new ArrayList<>(truyVanDoanhThuChiaTach(nguon, noiNhanVienCa, maNhanVien, tu, den));
        cacDong.addAll(
                truyVan(
                        "SELECT h.ma_hop_dong,l.tao_luc,'Hotel', COALESCE(l.phuong_thuc, N'Chưa"
                            + " rõ'), COALESCE(n.ho_ten, N'Chưa rõ'), COALESCE(s.ten_ca, N'Ngoài"
                            + " ca'),l.so_tien FROM lich_su_thu_coc_hotel l JOIN hop_dong_luu_tru h"
                            + " ON h.ma_hop_dong=l.ma_hop_dong LEFT JOIN phien_lam_viec s ON"
                            + " s.ma_phien=l.ma_phien LEFT JOIN nhan_vien n ON"
                            + " n.ma_nhan_vien=COALESCE(l.ma_nhan_vien_thu, s.ma_nhan_vien) WHERE"
                            + " l.tao_luc>=? AND l.tao_luc<? AND (? IS NULL OR"
                            + " COALESCE(l.ma_nhan_vien_thu, s.ma_nhan_vien) = ?)",
                        tu,
                        den,
                        maNhanVien,
                        maNhanVien));
        cacDong.addAll(
                truyVan(
                        "SELECT p.ma_phieu,p.tao_luc,"
                                + nguon
                                + ",COALESCE(h.hinh_thuc_thanh_toan, N'Chưa rõ'),"
                                + "COALESCE(n.ho_ten, N'Chưa rõ'),"
                                + "COALESCE(s.ten_ca, N'Ngoài ca'),p.chenh_lech"
                                + " FROM phieu_doi_tra p JOIN hoa_don h ON"
                                + " h.ma_hoa_don=p.ma_hoa_don"
                                + noiNhanVienCa
                                + " WHERE p.trang_thai='HOAN_TAT' AND p.chenh_lech < 0 AND"
                                + " p.tao_luc>=? AND p.tao_luc<?"
                                + " AND (? IS NULL OR s.ma_nhan_vien = ?)",
                        tu,
                        den,
                        maNhanVien,
                        maNhanVien));
        return cacDong;
    }

    private List<Object[]> truyVanDoanhThuChiaTach(
            String nguon, String noiNhanVienCa, String maNhanVien, Object tu, Object den) {
        return truyVan(
                "SELECT h.ma_hoa_don,h.thanh_toan_luc,"
                        + nguon
                        + ",COALESCE(h.hinh_thuc_thanh_toan, N'Chưa rõ'),"
                        + "COALESCE(n.ho_ten, N'Chưa rõ'),"
                        + "COALESCE(s.ten_ca, N'Ngoài ca'),h.tong_tien"
                        + " FROM hoa_don h"
                        + noiNhanVienCa
                        + " WHERE h.trang_thai='DA_THANH_TOAN' AND"
                        + " h.thanh_toan_luc>=? AND h.thanh_toan_luc<?"
                        + " AND (? IS NULL OR s.ma_nhan_vien = ?)",
                tu,
                den,
                maNhanVien,
                maNhanVien);
    }

    private ChiTietBaoCao layChiTietHangHoa(String goc, Object tu, Object den, String maNhanVien) {
        if (goc.equals("Sản phẩm bán chạy") || goc.equals("10 sản phẩm có doanh thu cao nhất")) {
            return layChiTietSanPhamBanChay(tu, den, maNhanVien);
        }
        if (goc.equals("Tồn kho hiện tại") || goc.equals("Sắp hết hạn")) {
            String sqlLo =
                    "SELECT l.so_lo,p.ma_san_pham,p.ten,l.han_su_dung,l.so_luong_ton,l.trang_thai"
                            + " FROM lo_hang l JOIN san_pham p ON p.ma_san_pham=l.ma_san_pham";
            return new ChiTietBaoCao(
                    new String[] {"Lô hàng", "Mã SP", "Sản phẩm", "Hạn dùng", "Tồn", "Trạng thái"},
                    goc.equals("Sắp hết hạn")
                            ? truyVan(
                                    sqlLo
                                            + " WHERE l.so_luong_ton>0 AND l.trang_thai='SAN_SANG'"
                                            + " AND l.han_su_dung>=CAST(GETDATE() AS date) AND"
                                            + " l.han_su_dung<=DATEADD(day,COALESCE((SELECT"
                                            + " TRY_CAST(gia_tri AS INT) FROM cai_dat WHERE"
                                            + " ma_cai_dat='SO_NGAY_CANH_BAO_HET_HAN'),30),CAST(GETDATE()"
                                            + " AS date)) ORDER BY l.han_su_dung")
                            : truyVan(
                                    sqlLo
                                            + " WHERE l.so_luong_ton>0 AND l.trang_thai='SAN_SANG'"
                                            + " ORDER BY p.ma_san_pham,l.han_su_dung"),
                    1);
        }
        if (goc.equals("Hàng tồn đọng / chôn vốn") || goc.equals("Hao hụt từ kiểm kê")) {
            return layChiTietTonDongVaHaoHut(goc, tu, den);
        }
        return layChiTietSoCaiKho(tu, den);
    }

    private ChiTietBaoCao layChiTietSanPhamBanChay(Object tu, Object den, String maNhanVien) {
        return new ChiTietBaoCao(
                new String[] {
                    "Hóa đơn",
                    "Mã SP",
                    "Sản phẩm",
                    "Ngày bán",
                    "Số bán sau đổi",
                    "Doanh thu sau đổi",
                    "Nhóm hàng"
                },
                truyVan(
                        "SELECT"
                            + " h.ma_hoa_don,p.ma_san_pham,p.ten,h.thanh_toan_luc,i.so_luong-COALESCE(r.qty,0),CASE"
                            + " WHEN h.tam_tinh>0 THEN"
                            + " i.so_luong*i.don_gia*(h.tong_tien+COALESCE(ex.credit,0))/h.tam_tinh"
                            + " ELSE 0 END-COALESCE(r.refund,0),p.nhom_hang FROM chi_tiet_hoa_don i"
                            + " JOIN san_pham p ON p.ma_san_pham=i.ma_san_pham JOIN hoa_don h ON"
                            + " h.ma_hoa_don=i.ma_hoa_don JOIN phien_lam_viec s ON"
                            + " s.ma_phien=h.ma_phien OUTER APPLY(SELECT SUM(c.so_luong)"
                            + " qty,SUM(c.tien_hoan) refund FROM chi_tiet_doi_tra c JOIN"
                            + " phieu_doi_tra x ON x.ma_phieu=c.ma_phieu WHERE"
                            + " c.ma_hoa_don=i.ma_hoa_don AND c.ma_san_pham=i.ma_san_pham AND"
                            + " x.trang_thai='HOAN_TAT')r OUTER APPLY(SELECT"
                            + " SUM(dx.gia_tri_duoc_doi) credit FROM phieu_doi_tra dx WHERE"
                            + " dx.ma_hoa_don_thay_the=h.ma_hoa_don AND dx.loai_phieu='DOI_HANG'"
                            + " AND dx.trang_thai='HOAN_TAT')ex WHERE h.trang_thai='DA_THANH_TOAN'"
                            + " AND h.thanh_toan_luc>=? AND h.thanh_toan_luc<? AND (? IS NULL OR"
                            + " s.ma_nhan_vien = ?)",
                        tu,
                        den,
                        maNhanVien,
                        maNhanVien),
                1);
    }

    private ChiTietBaoCao layChiTietTonDongVaHaoHut(String goc, Object tu, Object den) {
        if (goc.equals("Hàng tồn đọng / chôn vốn")) {
            int soNgay = docSoNgayTonDong();
            return new ChiTietBaoCao(
                    new String[] {
                        "Số lô",
                        "Mã SP",
                        "Sản phẩm",
                        "Ngày nhập",
                        "Hạn dùng",
                        "Tồn",
                        "Giá nhập gần nhất",
                        "Vốn chôn"
                    },
                    truyVan(
                            "SELECT l.so_lo,p.ma_san_pham,p.ten,l.ngay_nhap,l.han_su_dung,"
                                    + "l.so_luong_ton,COALESCE(p.gia_nhap_gan_nhat,0),"
                                    + "l.so_luong_ton*COALESCE(p.gia_nhap_gan_nhat,0) FROM lo_hang"
                                    + " l JOIN san_pham p ON p.ma_san_pham=l.ma_san_pham WHERE"
                                    + " l.so_luong_ton>0 AND NOT EXISTS (SELECT 1 FROM"
                                    + " chi_tiet_hoa_don ct JOIN hoa_don hd ON"
                                    + " hd.ma_hoa_don=ct.ma_hoa_don WHERE"
                                    + " ct.ma_san_pham=p.ma_san_pham AND"
                                    + " hd.trang_thai='DA_THANH_TOAN' AND hd.thanh_toan_luc>="
                                    + " DATEADD(day,-?,GETDATE())) ORDER BY l.ma_san_pham",
                            soNgay),
                    1);
        }
        return new ChiTietBaoCao(
                new String[] {
                    "Biên bản",
                    "Mã SP",
                    "Sản phẩm",
                    "Số lô",
                    "Tồn hệ thống",
                    "Tồn thực tế",
                    "Chênh lệch SL",
                    "Giá trị lệch",
                    "Lý do",
                    "Ngày tạo"
                },
                truyVan(
                        "SELECT bb.ma_bien_ban,p.ma_san_pham,p.ten,l.so_lo,ct.ton_he_thong,"
                                + "ct.ton_thuc_te,(ct.ton_thuc_te - ct.ton_he_thong),"
                                + "(ct.ton_thuc_te - ct.ton_he_thong) *"
                                + " COALESCE(p.gia_nhap_gan_nhat,0),COALESCE(ct.nguyen_nhan,"
                                + " N'Chưa rõ'),bb.tao_luc FROM chi_tiet_kiem_ke ct JOIN"
                                + " bien_ban_kiem_ke bb ON bb.ma_bien_ban=ct.ma_bien_ban JOIN"
                                + " lo_hang l ON l.ma_lo=ct.ma_lo JOIN san_pham p ON"
                                + " p.ma_san_pham=l.ma_san_pham WHERE"
                                + " bb.trang_thai='DA_DUYET' AND ct.ton_thuc_te <>"
                                + " ct.ton_he_thong AND bb.tao_luc>=? AND bb.tao_luc<? ORDER"
                                + " BY bb.tao_luc DESC",
                        tu,
                        den),
                1);
    }

    private ChiTietBaoCao layChiTietSoCaiKho(Object tu, Object den) {
        String soCaiKho =
                "SELECT n.ma_phieu_nhap chung_tu,p.ma_san_pham,p.ten,N'Nhập kho'"
                        + " loai,n.ngay_nhap ngay,c.so_luong FROM chi_tiet_phieu_nhap c JOIN"
                        + " phieu_nhap_kho n ON n.ma_phieu_nhap=c.ma_phieu_nhap JOIN san_pham p ON"
                        + " p.ma_san_pham=c.ma_san_pham WHERE n.trang_thai='DA_NHAP' UNION ALL"
                        + " SELECT h.ma_hoa_don,p.ma_san_pham,p.ten,N'Bán hàng',"
                        + "h.thanh_toan_luc,-c.so_luong FROM chi_tiet_hoa_don c JOIN san_pham p ON"
                        + " p.ma_san_pham=c.ma_san_pham JOIN hoa_don h ON h.ma_hoa_don=c.ma_hoa_don"
                        + " WHERE h.trang_thai='DA_THANH_TOAN' UNION ALL SELECT"
                        + " n.ma_phieu_xuat,p.ma_san_pham,p.ten,N'Xuất hủy',n.tao_luc,-c.so_luong"
                        + " FROM chi_tiet_phieu_xuat c JOIN phieu_xuat_kho n ON"
                        + " n.ma_phieu_xuat=c.ma_phieu_xuat JOIN lo_hang l ON l.ma_lo=c.ma_lo JOIN"
                        + " san_pham p ON p.ma_san_pham=l.ma_san_pham WHERE"
                        + " n.trang_thai='DA_XUAT' UNION ALL SELECT n.ma_phieu,p.ma_san_pham,"
                        + "p.ten,N'Nhận hàng đổi',n.tao_luc,c.so_luong FROM chi_tiet_doi_tra c JOIN"
                        + " phieu_doi_tra n ON n.ma_phieu=c.ma_phieu JOIN san_pham p ON"
                        + " p.ma_san_pham=c.ma_san_pham WHERE n.trang_thai='HOAN_TAT'";
        return new ChiTietBaoCao(
                new String[] {
                    "Chứng từ", "Mã SP", "Sản phẩm", "Loại giao dịch", "Ngày", "Số lượng"
                },
                truyVan(
                        "WITH dong AS("
                                + soCaiKho
                                + ") SELECT * FROM dong WHERE ngay>=? AND ngay<?",
                        tu,
                        den),
                1);
    }

    private ChiTietBaoCao layChiTietSpa(String goc, Object tu, Object den, String maNhanVien) {
        if (goc.equals("Dịch vụ đã thanh toán")) {
            return new ChiTietBaoCao(
                    new String[] {
                        "Phiếu Spa", "Hóa đơn", "Mã dịch vụ", "Dịch vụ", "Lượt", "Giá trị dịch vụ"
                    },
                    truyVan(
                            "SELECT t.ma_phieu,h.ma_hoa_don,COALESCE(g.ma_goi,t.ma_phieu),"
                                    + "COALESCE(NULLIF(t.mo_ta_dich_vu,N''),g.ten_goi,"
                                    + "N'Dịch vụ lẻ'),t.so_luong,CASE WHEN h.tam_tinh>0 THEN"
                                    + " t.tong_tien*h.tong_tien/h.tam_tinh ELSE t.tong_tien END"
                                    + " FROM phieu_tiep_nhan_spa t LEFT JOIN goi_dich_vu_spa g ON"
                                    + " g.ma_goi=t.ma_goi JOIN hoa_don h ON"
                                    + " h.ma_hoa_don=t.ma_hoa_don JOIN phien_lam_viec s ON"
                                    + " s.ma_phien=h.ma_phien WHERE t.trang_thai='DA_THANH_TOAN'"
                                    + " AND h.trang_thai='DA_THANH_TOAN' AND h.thanh_toan_luc>=?"
                                    + " AND h.thanh_toan_luc<? AND (? IS NULL OR"
                                    + " COALESCE(t.ma_nhan_vien,s.ma_nhan_vien) = ?)",
                            tu,
                            den,
                            maNhanVien,
                            maNhanVien),
                    2);
        }
        boolean lichHen = goc.equals("Trạng thái lịch hẹn");
        String cotThoiGian = lichHen ? "bat_dau" : "tao_luc";
        return new ChiTietBaoCao(
                new String[] {"Chứng từ", "Thú cưng", "Thời gian", "Trạng thái"},
                truyVan(
                        "SELECT t."
                                + (lichHen ? "ma_lich_hen" : "ma_phieu")
                                + ",p.ten,t."
                                + cotThoiGian
                                + ",t.trang_thai FROM "
                                + (lichHen ? "lich_hen" : "phieu_tiep_nhan_spa")
                                + " t JOIN thu_cung p ON p.ma_thu_cung=t.ma_thu_cung WHERE t."
                                + cotThoiGian
                                + ">=? AND t."
                                + cotThoiGian
                                + "<? AND (? IS NULL OR t.ma_nhan_vien = ?)",
                        tu,
                        den,
                        maNhanVien,
                        maNhanVien),
                3);
    }

    private ChiTietBaoCao layChiTietLuuTru(String goc, Object tu, Object den, String maNhanVien) {
        if (goc.equals("Trạng thái phòng hiện tại")) {
            return new ChiTietBaoCao(
                    new String[] {"Mã phòng", "Loại phòng", "Trạng thái"},
                    truyVan("SELECT ma_phong,loai_phong,trang_thai FROM phong_hotel"),
                    2);
        }
        if (goc.equals("Cọc nhận trong kỳ")) {
            return new ChiTietBaoCao(
                    new String[] {
                        "Hợp đồng", "Ngày nhận", "Phương thức", "Tiền cọc", "Người nhận", "Ca"
                    },
                    truyVan(
                            "SELECT"
                                + " h.ma_hop_dong,l.tao_luc,l.phuong_thuc,l.so_tien,n.ho_ten,s.ten_ca"
                                + " FROM lich_su_thu_coc_hotel l JOIN hop_dong_luu_tru h ON"
                                + " h.ma_hop_dong=l.ma_hop_dong LEFT JOIN phien_lam_viec s ON"
                                + " s.ma_phien=l.ma_phien LEFT JOIN nhan_vien n ON"
                                + " n.ma_nhan_vien=COALESCE(l.ma_nhan_vien_thu, s.ma_nhan_vien)"
                                + " WHERE l.tao_luc>=? AND l.tao_luc<? AND (? IS NULL OR"
                                + " COALESCE(l.ma_nhan_vien_thu, s.ma_nhan_vien) = ?)",
                            tu,
                            den,
                            maNhanVien,
                            maNhanVien),
                    1);
        }
        if (goc.equals("Lưu trú đã quyết toán")) {
            return new ChiTietBaoCao(
                    new String[] {
                        "Hợp đồng", "Loại phòng", "Hóa đơn", "Ngày quyết toán", "Doanh thu hoàn tất"
                    },
                    truyVan(
                            "SELECT t.ma_hop_dong,p.loai_phong,h.ma_hoa_don,h.thanh_toan_luc,"
                                    + "h.tong_tien+CASE WHEN t.da_nhan_coc=1 THEN t.tien_coc ELSE 0"
                                    + " END FROM hop_dong_luu_tru t JOIN phong_hotel p ON"
                                    + " p.ma_phong=t.ma_phong JOIN hoa_don h ON"
                                    + " h.ma_hoa_don=t.ma_hoa_don JOIN phien_lam_viec s ON"
                                    + " s.ma_phien=h.ma_phien WHERE t.trang_thai='DA_TRA_PHONG' AND"
                                    + " h.trang_thai='DA_THANH_TOAN' AND h.thanh_toan_luc>=? AND"
                                    + " h.thanh_toan_luc<? AND (? IS NULL OR s.ma_nhan_vien = ?)",
                            tu,
                            den,
                            maNhanVien,
                            maNhanVien),
                    1);
        }
        return new ChiTietBaoCao(
                new String[] {"Hợp đồng", "Phòng", "Ngày vào", "Trạng thái", "Cọc đã nhận"},
                truyVan(
                        "SELECT t.ma_hop_dong,p.ma_phong,t.ngay_vao,t.trang_thai,CASE WHEN"
                                + " t.da_nhan_coc=1 THEN t.tien_coc ELSE 0 END FROM"
                                + " hop_dong_luu_tru t JOIN phong_hotel p ON p.ma_phong=t.ma_phong"
                                + " WHERE t.ngay_vao>=? AND t.ngay_vao<? AND (? IS NULL OR"
                                + " t.nhan_coc_boi = ? OR t.ma_phien_nhan_coc IS NULL OR"
                                + " EXISTS(SELECT 1 FROM phien_lam_viec s WHERE"
                                + " s.ma_phien=t.ma_phien_nhan_coc AND s.ma_nhan_vien = ?))",
                        tu,
                        den,
                        maNhanVien,
                        maNhanVien,
                        maNhanVien),
                3);
    }

    private ChiTietBaoCao layChiTietKhachHang(String goc, Object tu, Object den) {
        if (goc.equals("Chi tiêu theo kỳ")) {
            return new ChiTietBaoCao(
                    new String[] {"Hóa đơn", "Mã KH", "Khách hàng", "Thanh toán lúc", "Chi tiêu"},
                    truyVan(
                            "SELECT h.ma_hoa_don,k.ma_khach_hang,k.ho_ten,h.thanh_toan_luc,"
                                    + "h.tong_tien FROM hoa_don h JOIN khach_hang k ON"
                                    + " k.ma_khach_hang=h.ma_khach_hang WHERE"
                                    + " h.trang_thai='DA_THANH_TOAN' AND h.thanh_toan_luc>=? AND"
                                    + " h.thanh_toan_luc<?",
                            tu,
                            den),
                    1);
        }
        if (goc.equals("Khách mới / quay lại")) {
            return new ChiTietBaoCao(
                    new String[] {
                        "Hóa đơn", "Nhóm khách", "Mã KH", "Khách hàng", "Ngày", "Tiền thanh toán"
                    },
                    truyVan(
                            "SELECT h.ma_hoa_don,CASE WHEN EXISTS(SELECT 1 FROM hoa_don cu"
                                    + " WHERE cu.ma_khach_hang=k.ma_khach_hang AND"
                                    + " cu.trang_thai='DA_THANH_TOAN' AND cu.thanh_toan_luc<?) THEN"
                                    + " N'Khách quay lại' ELSE N'Khách mua lần đầu' END,"
                                    + "k.ma_khach_hang,k.ho_ten,h.thanh_toan_luc,h.tong_tien FROM"
                                    + " khach_hang k JOIN hoa_don h ON"
                                    + " h.ma_khach_hang=k.ma_khach_hang WHERE"
                                    + " h.trang_thai='DA_THANH_TOAN' AND h.thanh_toan_luc>=? AND"
                                    + " h.thanh_toan_luc<?",
                            tu,
                            tu,
                            den),
                    1);
        }
        String sqlVoucher =
                "SELECT h.ma_hoa_don,v.ma_voucher,COALESCE(k.ho_ten,N'Khách lẻ'),"
                        + "h.thanh_toan_luc,h.giam_gia FROM voucher v JOIN hoa_don h ON"
                        + " h.ma_voucher=v.ma_voucher LEFT JOIN khach_hang k ON"
                        + " k.ma_khach_hang=v.ma_khach_hang WHERE h.trang_thai='DA_THANH_TOAN'";
        boolean trongKy = goc.equals("Lượt dùng voucher trong kỳ");
        return new ChiTietBaoCao(
                new String[] {"Hóa đơn", "Mã voucher", "Khách hàng", "Ngày", "Giảm giá"},
                trongKy
                        ? truyVan(
                                sqlVoucher + " AND h.thanh_toan_luc>=? AND h.thanh_toan_luc<?",
                                tu,
                                den)
                        : truyVan(sqlVoucher),
                1);
    }

    private ChiTietBaoCao layChiTietCongNo(String goc, Object tu, Object den) {
        boolean laDuNo = goc.equals("Dư nợ hiện tại");
        String sql =
                "SELECT p.ma_phieu_nhap,n.ma_nha_cung_cap,n.ten,p.ngay_nhap,p.tong_tien,"
                        + "p.da_tra,p.tong_tien-p.da_tra FROM phieu_nhap_kho p JOIN nha_cung_cap n"
                        + " ON n.ma_nha_cung_cap=p.ma_nha_cung_cap WHERE p.trang_thai='DA_NHAP'"
                        + (laDuNo ? "" : " AND p.ngay_nhap>=? AND p.ngay_nhap<?");
        Object[] thamSo = laDuNo ? new Object[0] : new Object[] {tu, den};
        return new ChiTietBaoCao(
                new String[] {
                    "Phiếu nhập",
                    "Mã NCC",
                    "Nhà cung cấp",
                    "Ngày nhập",
                    "Tổng nhập",
                    "Đã trả hiện tại",
                    "Dư nợ hiện tại"
                },
                truyVan(sql, thamSo),
                1);
    }

    private ChiTietBaoCao layChiTietNhanVien(String goc, Object tu, Object den) {
        if (goc.equals("Lịch làm việc")) {
            return new ChiTietBaoCao(
                    new String[] {
                        "Ngày làm", "Mã NV", "Nhân viên", "Ca", "Bắt đầu", "Kết thúc", "Trạng thái"
                    },
                    truyVan(
                            "SELECT l.ngay_lam,n.ma_nhan_vien,n.ho_ten,c.ten_ca,c.gio_bat_dau,"
                                    + "c.gio_ket_thuc,l.trang_thai FROM lich_lam_viec l JOIN"
                                    + " nhan_vien n ON n.ma_nhan_vien=l.ma_nhan_vien JOIN"
                                    + " ca_lam_viec c ON c.ma_ca=l.ma_ca WHERE"
                                    + " l.loai='DI_LAM' AND l.trang_thai<>'DA_HUY' AND"
                                    + " n.dang_lam_viec=1 AND l.ngay_lam>=? AND l.ngay_lam<?"
                                    + " ORDER BY l.ngay_lam DESC,n.ma_nhan_vien",
                            tu,
                            den),
                    1);
        }
        return new ChiTietBaoCao(
                new String[] {
                    "Chứng từ", "Loại thu", "Thời gian", "Ca", "Nhân viên", "Phương thức", "Số tiền"
                },
                truyVan(
                        "SELECT h.ma_hoa_don,N'Hóa đơn',h.thanh_toan_luc,s.ten_ca,n.ho_ten,"
                                + "COALESCE(h.hinh_thuc_thanh_toan,N'Chưa rõ'),h.tong_tien FROM"
                                + " phien_lam_viec s JOIN nhan_vien n ON"
                                + " n.ma_nhan_vien=s.ma_nhan_vien JOIN hoa_don h ON"
                                + " h.ma_phien=s.ma_phien WHERE h.trang_thai='DA_THANH_TOAN' AND"
                                + " s.mo_luc>=? AND s.mo_luc<? UNION ALL SELECT k.ma_hop_dong,"
                                + "N'Cọc lưu trú',k.tao_luc,s.ten_ca,n.ho_ten,"
                                + "COALESCE(k.phuong_thuc,N'Chưa rõ'),k.so_tien FROM"
                                + " phien_lam_viec s JOIN nhan_vien n ON"
                                + " n.ma_nhan_vien=s.ma_nhan_vien JOIN lich_su_thu_coc_hotel k ON"
                                + " k.ma_phien=s.ma_phien WHERE s.mo_luc>=? AND s.mo_luc<?"
                                + " ORDER BY 3 DESC",
                        tu,
                        den,
                        tu,
                        den),
                4);
    }
}
