package com.petstation.gui.luutru;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dto.GioHang;
import com.petstation.gui.banhang.DoiPhuKienDialog;
import com.petstation.gui.chung.DangKyManHinh;
import com.petstation.gui.khachhang.BoChonKhachHang;
import com.petstation.gui.spa.LapPhieuSpaPanel;
import com.petstation.gui.spa.TiepNhanSpaPanel;
import com.petstation.model.chung.MaManHinh;
import com.petstation.service.banhang.GioHangService;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

class SpaVaHotelBoCucTest extends HoTroGiaoDienTest {

    @Test
    void khoiTaoVaChuyenTabQuanLySpaVaLuuTruKhongLoiTrenEdt() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    DangKyManHinh boDangKy = new DangKyManHinh(phien, id -> {});
                    JPanel spaPanel = boDangKy.tao(MaManHinh.QUAN_LY_SPA);
                    assertThat(spaPanel).isInstanceOf(TiepNhanSpaPanel.class);
                    TiepNhanSpaPanel spa = (TiepNhanSpaPanel) spaPanel;
                    spa.chonTab(0);
                    luuAnhNeuCauHinh(veLenAnh(spa, 1146, 700), "spa_dieu_phoi.png");
                    spa.chonTab(1);
                    luuAnhNeuCauHinh(veLenAnh(spa, 1146, 700), "spa_lap_phieu.png");
                    spa.chonTab(2);
                    spa.chonTab(0);

                    JPanel hotelPanel = boDangKy.tao(MaManHinh.QUAN_LY_LUU_TRU);
                    assertThat(hotelPanel).isInstanceOf(LuuTruHotelPanel.class);
                    LuuTruHotelPanel hotel = (LuuTruHotelPanel) hotelPanel;
                    napPhongMauChoSoDo(hotel);
                    luuAnhNeuCauHinh(veLenAnh(hotel, 1146, 760), "luutru_so_do.png");

                    JTabbedPane tabHotel = timTabWorkspace(hotel);
                    assertThat(tabHotel).isNotNull();
                    tabHotel.setSelectedIndex(1);
                    luuAnhNeuCauHinh(veLenAnh(hotel, 1146, 700), "luutru_hop_dong.png");

                    GioHang gio = new GioHangService().tao();
                    TiepNhanSpaPanel spaTrucTiep = new TiepNhanSpaPanel(gio, id -> {});
                    assertThat(spaTrucTiep.getComponentCount()).isPositive();
                });
    }

    @Test
    void kiemTraNutBoChonKhachHangVaCacHopThoaiKichThuocLon() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    GioHang gio = new GioHangService().tao();
                    gio.setKhachHang("KH000001", "Đặng Thu Thảo", 1780);
                    BoChonKhachHang boChon = new BoChonKhachHang(gio, () -> {});
                    luuAnhNeuCauHinh(veLenAnh(boChon, 640, 148), "bo_chon_khach.png");
                    JButton btnXoa = timNutTheoTen(boChon, "Bỏ chọn khách");
                    assertThat(btnXoa).isNotNull();
                    assertThat(btnXoa.getHeight()).isBetween(28, 38);

                    try {
                        Constructor<DatPhongHotelDialog> ctor =
                                DatPhongHotelDialog.class.getDeclaredConstructor(
                                        Component.class, String.class, String.class);
                        ctor.setAccessible(true);
                        DatPhongHotelDialog datPhong = ctor.newInstance(null, null, "P001");
                        Field fHopThoai = DatPhongHotelDialog.class.getDeclaredField("hopThoai");
                        fHopThoai.setAccessible(true);
                        JDialog hopThoai = (JDialog) fHopThoai.get(datPhong);
                        assertThat(hopThoai.getWidth()).isGreaterThanOrEqualTo(760);
                        assertThat(hopThoai.getHeight()).isGreaterThanOrEqualTo(640);
                        luuAnhNeuCauHinh(
                                veLenAnh(
                                        hopThoai.getContentPane(),
                                        hopThoai.getWidth(),
                                        hopThoai.getHeight()),
                                "gia_han_dialog.png");
                        hopThoai.dispose();
                    } catch (Exception ex) {
                        throw new AssertionError("Không khởi tạo được DatPhongHotelDialog", ex);
                    }

                    DoiPhuKienDialog doiPhuKien = new DoiPhuKienDialog(null, gio, id -> {});
                    assertThat(doiPhuKien.getWidth()).isGreaterThanOrEqualTo(1060);
                    assertThat(doiPhuKien.getHeight()).isGreaterThanOrEqualTo(680);
                    luuAnhNeuCauHinh(
                            veLenAnh(
                                    doiPhuKien.getContentPane(),
                                    doiPhuKien.getWidth(),
                                    doiPhuKien.getHeight()),
                            "doi_phu_kien_dialog.png");
                    doiPhuKien.dispose();
                });
    }

    @Test
    void kiemTraDongNhatNutVaPhimTatSpaVaLuuTru() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    DangKyManHinh boDangKy = new DangKyManHinh(phien, id -> {});
                    TiepNhanSpaPanel spa = (TiepNhanSpaPanel) boDangKy.tao(MaManHinh.QUAN_LY_SPA);
                    assertThat(spa.layKhaNangThanhCongCu().coTheTao()).isTrue();
                    assertThat(spa.layKhaNangThanhCongCu().coTheTim()).isTrue();
                    assertThat(spa.layKhaNangThanhCongCu().coTheIn()).isTrue();
                    assertThat(timNutTheoTen(spa, "+ Lập phiếu")).isNotNull();
                    assertThat(timNutTheoTen(spa, "+ Đặt lịch")).isNull();
                    JComboBox<?> cboSpa = timComboChuaMuc(spa, "Đang thực hiện");
                    assertThat(cboSpa).isNotNull();
                    assertThat(layCacMucCombo(cboSpa)).doesNotContain("Đang làm");

                    LapPhieuSpaPanel lapPhieu = new LapPhieuSpaPanel(ma -> {}, () -> {}, null);
                    assertThat(timNutTheoTen(lapPhieu, "Xóa nội dung đã nhập")).isNotNull();
                    assertThat(timNutTheoTen(lapPhieu, "Làm mới")).isNull();

                    LuuTruHotelPanel hotel =
                            (LuuTruHotelPanel) boDangKy.tao(MaManHinh.QUAN_LY_LUU_TRU);
                    assertThat(hotel.layKhaNangThanhCongCu().coTheTao()).isTrue();
                    assertThat(hotel.layKhaNangThanhCongCu().coTheIn()).isTrue();
                    assertThat(timNutTheoTen(hotel, "+ Đặt phòng")).isNotNull();
                    assertThat(timNutTheoTen(hotel, "+ Đặt phòng (F6)")).isNull();
                    assertThat(timNutTheoTen(hotel, "Làm mới")).isNull();

                    JTabbedPane tabHotel = timTabWorkspace(hotel);
                    tabHotel.setSelectedIndex(1);
                    assertThat(hotel.layKhaNangThanhCongCu().coTheTao()).isTrue();
                    assertThat(timNutTheoTen(hotel, "Dọn phòng xong")).isNull();
                    JButton btnThaoTacKhac = timNutTheoTen(hotel, "Thao tác khác");
                    assertThat(btnThaoTacKhac).isNotNull();
                    assertThat(btnThaoTacKhac.isEnabled()).isFalse();

                    DanhMucPhongHotelPanel dmPhong = new DanhMucPhongHotelPanel();
                    JComboBox<?> cboPhong = timComboChuaMuc(dmPhong, "Bảo trì");
                    assertThat(cboPhong).isNotNull();
                    assertThat(layCacMucCombo(cboPhong))
                            .contains("Tất cả", "Trống", "Có thú", "Đang dọn", "Bảo trì")
                            .doesNotContain("Đang khai thác", "Ngừng hoạt động");
                    assertThat(timNutTheoTen(dmPhong, "Xóa")).isNull();
                });
    }
}
