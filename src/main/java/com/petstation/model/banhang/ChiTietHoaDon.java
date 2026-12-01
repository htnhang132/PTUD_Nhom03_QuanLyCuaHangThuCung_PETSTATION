package com.petstation.model.banhang;

import com.petstation.model.kho.LoHang;
import com.petstation.model.kho.SanPham;
import com.petstation.model.luutru.HopDongLuuTru;
import com.petstation.model.spa.PhieuTiepNhanSpa;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class ChiTietHoaDon implements Serializable {

    private static final long serialVersionUID = 1L;
    private HoaDon hoaDon;
    private SanPham sanPham;
    private LoHang loHang;
    private PhieuTiepNhanSpa phieuSpa;
    private HopDongLuuTru hopDongLuuTru;
    private String tenHang;
    private int soLuong;
    private long donGia;
    private long giamGia;
    private double thueGtgt;

    public ChiTietHoaDon() {
        this.soLuong = 1;
    }

    public ChiTietHoaDon(
            HoaDon hoaDon,
            SanPham sanPham,
            LoHang loHang,
            PhieuTiepNhanSpa phieuSpa,
            HopDongLuuTru hopDongLuuTru,
            String tenHang,
            int soLuong,
            long donGia,
            long giamGia,
            double thueGtgt) {
        this();
        setHoaDon(hoaDon);
        setSanPham(sanPham);
        setLoHang(loHang);
        setPhieuSpa(phieuSpa);
        setHopDongLuuTru(hopDongLuuTru);
        setTenHang(tenHang);
        setSoLuong(soLuong);
        setDonGia(donGia);
        setGiamGia(giamGia);
        setThueGtgt(thueGtgt);
    }

    public HoaDon getHoaDon() {
        return this.hoaDon;
    }

    /** Phần khóa mượn từ danh mục hạng mục, không sinh mã riêng cho dòng hóa đơn. */
    public String getMaHangMuc() {
        if (sanPham != null) return sanPham.getMaSanPham();
        if (phieuSpa != null && phieuSpa.getGoiDichVu() != null)
            return phieuSpa.getGoiDichVu().getMaGoi();
        if (hopDongLuuTru != null) return "HOTEL-ROOM";
        return null;
    }

    public void setHoaDon(HoaDon hoaDon) {
        this.hoaDon = hoaDon;
    }

    public SanPham getSanPham() {
        return this.sanPham;
    }

    public void setSanPham(SanPham sanPham) {
        this.sanPham = sanPham;
    }

    public LoHang getLoHang() {
        return this.loHang;
    }

    public void setLoHang(LoHang loHang) {
        this.loHang = loHang;
    }

    public PhieuTiepNhanSpa getPhieuSpa() {
        return this.phieuSpa;
    }

    public void setPhieuSpa(PhieuTiepNhanSpa phieuSpa) {
        this.phieuSpa = phieuSpa;
    }

    public HopDongLuuTru getHopDongLuuTru() {
        return this.hopDongLuuTru;
    }

    public void setHopDongLuuTru(HopDongLuuTru hopDongLuuTru) {
        this.hopDongLuuTru = hopDongLuuTru;
    }

    public String getTenHang() {
        return this.tenHang;
    }

    public void setTenHang(String tenHang) {
        this.tenHang = tenHang;
    }

    public int getSoLuong() {
        return this.soLuong;
    }

    public void setSoLuong(int soLuong) {
        kiemTraTienDong(soLuong, donGia, giamGia);
        this.soLuong = soLuong;
    }

    public long getDonGia() {
        return this.donGia;
    }

    public void setDonGia(long donGia) {
        if (donGia < 0) throw new IllegalArgumentException("Đơn giá không được âm.");
        kiemTraTienDong(soLuong, donGia, giamGia);
        this.donGia = donGia;
    }

    public long getGiamGia() {
        return this.giamGia;
    }

    public void setGiamGia(long giamGia) {
        if (giamGia < 0) throw new IllegalArgumentException("Giảm giá dòng hàng không được âm.");
        kiemTraTienDong(soLuong, donGia, giamGia);
        this.giamGia = giamGia;
    }

    public double getThueGtgt() {
        return this.thueGtgt;
    }

    public void setThueGtgt(double thueGtgt) {
        if (!Double.isFinite(thueGtgt) || thueGtgt < 0 || thueGtgt > 100)
            throw new IllegalArgumentException("Thuế GTGT phải là số hữu hạn từ 0 đến 100%.");
        this.thueGtgt = thueGtgt;
    }

    public long tinhThanhTienTruocGiam() {
        return Math.multiplyExact((long) soLuong, donGia);
    }

    public long tinhTienThueGtgt() {
        long sauGiam = tinhThanhTien();
        if (sauGiam <= 0 || thueGtgt <= 0) {
            return 0L;
        }
        BigDecimal vat = BigDecimal.valueOf(thueGtgt);
        return BigDecimal.valueOf(sauGiam)
                .multiply(vat)
                .divide(BigDecimal.valueOf(100).add(vat), 0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    public long tinhThanhTien() {
        return tinhThanhTienTruocGiam() - giamGia;
    }

    private static void kiemTraTienDong(int soLuong, long donGia, long giamGia) {
        if (soLuong <= 0)
            throw new IllegalArgumentException("Số lượng chi tiết hóa đơn phải lớn hơn 0.");
        try {
            if (giamGia > Math.multiplyExact((long) soLuong, donGia))
                throw new IllegalArgumentException("Giảm giá không được vượt giá trị dòng hàng.");
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Giá trị dòng hàng vượt giới hạn số tiền.", e);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ChiTietHoaDon that = (ChiTietHoaDon) o;
        return hoaDon != null
                && hoaDon.getMaHoaDon() != null
                && getMaHangMuc() != null
                && that.hoaDon != null
                && Objects.equals(hoaDon.getMaHoaDon(), that.hoaDon.getMaHoaDon())
                && Objects.equals(getMaHangMuc(), that.getMaHangMuc());
    }

    @Override
    public int hashCode() {
        if (hoaDon == null || hoaDon.getMaHoaDon() == null || getMaHangMuc() == null)
            return System.identityHashCode(this);
        return Objects.hash(hoaDon.getMaHoaDon(), getMaHangMuc());
    }

    @Override
    public String toString() {
        return "ChiTietHoaDon{"
                + "hoaDon="
                + (hoaDon != null ? hoaDon.getMaHoaDon() : null)
                + ", sanPham="
                + (sanPham != null ? sanPham.getMaSanPham() : null)
                + ", loHang="
                + (loHang != null ? loHang.getMaLo() : null)
                + ", soLuong="
                + soLuong
                + ", donGia="
                + donGia
                + ", thanhTien="
                + tinhThanhTien()
                + '}';
    }
}
