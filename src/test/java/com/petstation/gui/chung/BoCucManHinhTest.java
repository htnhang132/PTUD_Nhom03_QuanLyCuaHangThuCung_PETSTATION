package com.petstation.gui.chung;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.petstation.dao.banhang.PhienLamViecDAO;
import com.petstation.dto.GioHang;
import com.petstation.gui.banhang.CaThuNganPanel;
import com.petstation.gui.banhang.DoiTraPanel;
import com.petstation.gui.banhang.LapHoaDonPanel;
import com.petstation.gui.banhang.TimKiemHoaDonPanel;
import com.petstation.gui.hethong.DoiMatKhauPanel;
import com.petstation.gui.hethong.TongQuanPanel;
import com.petstation.gui.khachhang.QuyTacTichDiemPanel;
import com.petstation.gui.nhansu.LichTuanPanel;
import com.petstation.gui.pheduyet.TrungTamPheDuyetPanel;
import com.petstation.gui.thongke.BaoCaoPanel;
import com.petstation.model.chung.MaManHinh;
import com.petstation.service.banhang.CaThuNganService;
import com.petstation.support.HoTroGiaoDienTest;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

class BoCucManHinhTest extends HoTroGiaoDienTest {

    @Test
    void kiemTraDongNhatToanHeThongVaChupAnhManHinh() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    DangKyManHinh boDangKy = new DangKyManHinh(phien, id -> {});
                    GioHang gioAo = new GioHang(mock(GioHang.ChinhSach.class));
                    LapHoaDonPanel lapHoaDon = new LapHoaDonPanel(gioAo, id -> {});
                    assertThat(timNutTheoTen(lapHoaDon, "Lưu đơn nháp (Ctrl+S)")).isNotNull();
                    assertThat(timNutTheoTen(lapHoaDon, "Mở đơn nháp (F8)")).isNotNull();
                    luuAnhNeuCauHinh(veLenAnh(lapHoaDon, 1146, 720), "pos_lap_hoa_don.png");

                    PhienLamViecDAO daoGia =
                            (PhienLamViecDAO)
                                    Proxy.newProxyInstance(
                                            PhienLamViecDAO.class.getClassLoader(),
                                            new Class<?>[] {PhienLamViecDAO.class},
                                            (proxy, method, args) ->
                                                    method.getReturnType().equals(Optional.class)
                                                            ? Optional.empty()
                                                            : null);
                    CaThuNganPanel caThuNgan = new CaThuNganPanel(new CaThuNganService(daoGia));
                    luuAnhNeuCauHinh(veLenAnh(caThuNgan, 1146, 720), "pos_ca_thu_ngan.png");

                    TongQuanPanel tongQuan =
                            new TongQuanPanel(id -> {}, id -> true, new CaThuNganService(daoGia));
                    assertThat(demThanhPhanKieu(tongQuan, BoGocPanel.class))
                            .isGreaterThanOrEqualTo(2);
                    luuAnhNeuCauHinh(veLenAnh(tongQuan, 1146, 720), "hethong_tong_quan.png");

                    DoiMatKhauPanel doiMk = (DoiMatKhauPanel) boDangKy.tao(MaManHinh.DOI_MAT_KHAU);
                    assertThat(timNutTheoTen(doiMk, "Xóa nội dung đã nhập")).isNotNull();
                    assertThat(timNutTheoTen(doiMk, "Hủy")).isNull();
                    luuAnhNeuCauHinh(veLenAnh(doiMk, 1146, 700), "hethong_doi_mat_khau.png");

                    TrungTamPheDuyetPanel pheDuyet =
                            (TrungTamPheDuyetPanel) boDangKy.tao(MaManHinh.PHE_DUYET_YEU_CAU);
                    List<JTextField> oTim = timTatCaKieu(pheDuyet, JTextField.class);
                    assertThat(oTim)
                            .anySatisfy(
                                    f ->
                                            assertThat(
                                                            f.getClientProperty(
                                                                    "JTextField.showClearButton"))
                                                    .isEqualTo(Boolean.TRUE));
                    luuAnhNeuCauHinh(veLenAnh(pheDuyet, 1146, 700), "pheduyet_trung_tam.png");

                    QuyTacTichDiemPanel quyTac = new QuyTacTichDiemPanel();
                    luuAnhNeuCauHinh(veLenAnh(quyTac, 1146, 700), "khachhang_quy_tac_diem.png");

                    LichTuanPanel lichTuan =
                            (LichTuanPanel) boDangKy.tao(MaManHinh.PHAN_LICH_NHAN_VIEN);
                    assertThat(lichTuan).isInstanceOf(CoSoPanel.class);
                    luuAnhNeuCauHinh(veLenAnh(lichTuan, 1146, 720), "nhansu_lich_tuan.png");

                    BaoCaoPanel baoCao = (BaoCaoPanel) boDangKy.tao(MaManHinh.THONG_KE_DOANH_THU);
                    assertThat(baoCao.layKhaNangThanhCongCu().coTheIn()).isTrue();
                    luuAnhNeuCauHinh(veLenAnh(baoCao, 1146, 720), "thongke_bao_cao.png");

                    JPanel dmSanPham = boDangKy.tao(MaManHinh.DANH_MUC_SAN_PHAM);
                    assertThat(dmSanPham).isInstanceOf(QuanLyDanhMucPanel.class);

                    TimKiemHoaDonPanel timHd =
                            (TimKiemHoaDonPanel) boDangKy.tao(MaManHinh.TIM_KIEM_HOA_DON);
                    JButton btnDoiTuHd = timNutTheoTen(timHd, "Đổi phụ kiện");
                    assertThat(btnDoiTuHd).isNotNull();
                    assertThat(btnDoiTuHd.isVisible()).isFalse();
                    luuAnhNeuCauHinh(veLenAnh(timHd, 1146, 720), "banhang_tim_kiem.png");

                    DoiTraPanel doiTra = (DoiTraPanel) boDangKy.tao(MaManHinh.DOI_TRA_HANG_HOA);
                    assertThat(timNutTheoTen(doiTra, "+ Đổi phụ kiện (F2)")).isNotNull();
                    assertThat(timNutTheoTen(doiTra, "Xem hóa đơn thay thế")).isNotNull();
                    assertThat(timComboChuaMuc(doiTra, "Chờ xử lý đổi hàng")).isNotNull();
                    luuAnhNeuCauHinh(veLenAnh(doiTra, 1146, 720), "banhang_doi_tra.png");
                });
    }
}
