package com.petstation.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.petstation.dto.HotelDTO;
import com.petstation.dto.PhienDangNhap;
import com.petstation.gui.luutru.LuuTruHotelPanel;
import com.petstation.gui.luutru.TraCuuPhongHotelPanel;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.TrangThaiPhongHotel;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.khachhang.KhachHang;
import com.petstation.model.khachhang.ThuCung;
import com.petstation.model.luutru.HopDongLuuTru;
import com.petstation.model.luutru.PhongHotel;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.service.hethong.PhienDangNhapService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTabbedPane;

/** Phiên, dữ liệu mẫu và thao tác cây Swing dùng chung cho kiểm thử giao diện. */
public abstract class HoTroGiaoDienTest {

    protected PhienDangNhap phien;

    protected DongThongBaoKiemThu thongBao;

    @BeforeEach
    protected void thietLapPhien() {
        thongBao = new DongThongBaoKiemThu();
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap("admin_test");
        tk.setVaiTro(VaiTro.QUAN_LY_CUA_HANG);
        NhanVien nv = new NhanVien();
        nv.setMaNhanVien("NV0001");
        nv.setHoTen("Kiểm thử viên");
        phien = new PhienDangNhap(tk, nv, EnumSet.allOf(Quyen.class));
        PhienDangNhapService.macDinh().datPhienDangNhap(phien);
    }

    @AfterEach
    protected void donDepPhien() {
        thongBao.close();
        PhienDangNhapService.macDinh().datPhienDangNhap(null);
    }

    protected static JComboBox<?> timComboChuaMuc(Container goc, String muc) {
        for (JComboBox<?> c : timTatCaKieu(goc, JComboBox.class)) {
            if (layCacMucCombo(c).contains(muc)) {
                return c;
            }
        }
        return null;
    }

    protected static List<String> layCacMucCombo(JComboBox<?> cbo) {
        List<String> kq = new ArrayList<>();
        for (int i = 0; i < cbo.getItemCount(); i++) {
            kq.add(String.valueOf(cbo.getItemAt(i)));
        }
        return kq;
    }

    protected static <T extends Component> List<T> timTatCaKieu(Container goc, Class<T> kieu) {
        List<T> ds = new ArrayList<>();
        for (Component c : goc.getComponents()) {
            if (kieu.isInstance(c)) {
                ds.add(kieu.cast(c));
            }
            if (c instanceof Container con) {
                ds.addAll(timTatCaKieu(con, kieu));
            }
        }
        return ds;
    }

    protected static int demThanhPhanKieu(Container goc, Class<?> kieu) {
        int dem = 0;
        for (Component c : goc.getComponents()) {
            if (kieu.isInstance(c)) {
                dem++;
            }
            if (c instanceof Container con) {
                dem += demThanhPhanKieu(con, kieu);
            }
        }
        return dem;
    }

    protected static JButton timNutTheoTen(Container goc, String ten) {
        for (Component c : goc.getComponents()) {
            if (c instanceof JButton b && ten.equals(b.getText())) {
                return b;
            }
            if (c instanceof Container con) {
                JButton kq = timNutTheoTen(con, ten);
                if (kq != null) {
                    return kq;
                }
            }
        }
        return null;
    }

    protected static JTabbedPane timTabWorkspace(Container goc) {
        for (Component c : goc.getComponents()) {
            if (c instanceof JTabbedPane t) {
                return t;
            }
            if (c instanceof Container con) {
                JTabbedPane kq = timTabWorkspace(con);
                if (kq != null) {
                    return kq;
                }
            }
        }
        return null;
    }

    protected static void napPhongMauChoSoDo(LuuTruHotelPanel hotel) {
        try {
            Field f = LuuTruHotelPanel.class.getDeclaredField("khungSoDoPhong");
            f.setAccessible(true);
            TraCuuPhongHotelPanel soDo = (TraCuuPhongHotelPanel) f.get(hotel);
            List<PhongHotel> mau = taoDanhSachPhongMau();
            assertThat(mau).hasSize(18);
            Field dsField = TraCuuPhongHotelPanel.class.getDeclaredField("cacPhong");
            dsField.setAccessible(true);
            dsField.set(soDo, mau);
            Field chonField = TraCuuPhongHotelPanel.class.getDeclaredField("maPhongDangChon");
            chonField.setAccessible(true);
            chonField.set(soDo, "P002");
            Method mDem = TraCuuPhongHotelPanel.class.getDeclaredMethod("capNhatSoLuongTrangThai");
            mDem.setAccessible(true);
            mDem.invoke(soDo);
            Method mVe = TraCuuPhongHotelPanel.class.getDeclaredMethod("ve", List.class);
            mVe.setAccessible(true);
            mVe.invoke(soDo, mau);
        } catch (ReflectiveOperationException loi) {
            throw new AssertionError("Không nạp được dữ liệu mẫu cho sơ đồ phòng Hotel.", loi);
        }
    }

    protected static List<PhongHotel> taoDanhSachPhongMau() {
        List<PhongHotel> ds = new ArrayList<>();
        themPhongTieuChuan(ds);
        themPhongVip(ds);
        themPhongPenthouse(ds);
        return ds;
    }

    private static void themPhongTieuChuan(List<PhongHotel> ds) {
        String tc = "Phòng Tiêu Chuẩn";
        ds.add(new PhongHotel("P001", tc, 200_000, 1, "", TrangThaiPhongHotel.TRONG.maDB()));
        PhongHotel p002 =
                new PhongHotel(
                        "P002",
                        tc,
                        200_000,
                        1,
                        "Nhạy cảm tiếng ồn",
                        TrangThaiPhongHotel.DANG_O.maDB());
        p002.setDangO(
                taoLichMau(
                        "HD0012",
                        "Milo",
                        "Nguyễn Minh Anh",
                        "0909123456",
                        LocalDateTime.now().minusDays(1),
                        LocalDateTime.now().plusDays(2)));
        ds.add(p002);

        PhongHotel p003 =
                new PhongHotel("P003", tc, 200_000, 1, "", TrangThaiPhongHotel.DANG_O.maDB());
        p003.setDangO(
                taoLichMau(
                        "HD0010",
                        "Bông",
                        "Trần Gia Huy",
                        "0912888777",
                        LocalDateTime.now().minusDays(3),
                        LocalDateTime.now().minusHours(5)));
        ds.add(p003);
        ds.add(new PhongHotel("P004", tc, 200_000, 1, "", TrangThaiPhongHotel.DANG_DON.maDB()));
        ds.add(new PhongHotel("P005", tc, 200_000, 1, "", TrangThaiPhongHotel.TRONG.maDB()));
        ds.add(new PhongHotel("P006", tc, 200_000, 1, "", TrangThaiPhongHotel.BAO_TRI.maDB()));
    }

    private static void themPhongVip(List<PhongHotel> ds) {
        String vip = "Phòng VIP";
        PhongHotel p007 =
                new PhongHotel("P007", vip, 450_000, 2, "", TrangThaiPhongHotel.DANG_O.maDB());
        p007.setDangO(
                taoLichMau(
                        "HD0015",
                        "Mun",
                        "Lê Ngọc Hà",
                        "0933444555",
                        LocalDateTime.now().minusDays(1),
                        LocalDateTime.now().plusDays(3)));
        ds.add(p007);
        PhongHotel p008 =
                new PhongHotel("P008", vip, 450_000, 2, "", TrangThaiPhongHotel.TRONG.maDB());
        p008.setDatTruoc(
                List.of(
                        taoLichMau(
                                "HD0018",
                                "Lu",
                                "Đỗ Thanh Tùng",
                                "0977111222",
                                LocalDateTime.now().plusDays(1),
                                LocalDateTime.now().plusDays(3))));
        ds.add(p008);
        ds.add(new PhongHotel("P009", vip, 450_000, 2, "", TrangThaiPhongHotel.DANG_DON.maDB()));
        ds.add(new PhongHotel("P010", vip, 450_000, 2, "", TrangThaiPhongHotel.TRONG.maDB()));
        ds.add(new PhongHotel("P011", vip, 450_000, 2, "", TrangThaiPhongHotel.BAO_TRI.maDB()));
        ds.add(new PhongHotel("P012", vip, 450_000, 2, "", TrangThaiPhongHotel.TRONG.maDB()));
    }

    private static void themPhongPenthouse(List<PhongHotel> ds) {
        String ph = "Phòng Penthouse";
        PhongHotel p013 =
                new PhongHotel("P013", ph, 900_000, 3, "", TrangThaiPhongHotel.DANG_O.maDB());
        p013.setDangO(
                taoLichMau(
                        "HD0020",
                        "Coco",
                        "Phạm Hoàng Long",
                        "0988666999",
                        LocalDateTime.now().minusHours(12),
                        LocalDateTime.now().plusDays(2)));
        ds.add(p013);
        ds.add(new PhongHotel("P014", ph, 900_000, 3, "", TrangThaiPhongHotel.TRONG.maDB()));
        ds.add(new PhongHotel("P015", ph, 900_000, 3, "", TrangThaiPhongHotel.TRONG.maDB()));
        ds.add(new PhongHotel("P016", ph, 900_000, 3, "", TrangThaiPhongHotel.TRONG.maDB()));
        ds.add(new PhongHotel("P017", ph, 900_000, 3, "", TrangThaiPhongHotel.DANG_DON.maDB()));
        ds.add(new PhongHotel("P018", ph, 900_000, 3, "", TrangThaiPhongHotel.TRONG.maDB()));
    }

    protected static HotelDTO.LichPhong taoLichMau(
            String maHd,
            String tenThu,
            String tenKhach,
            String sdt,
            LocalDateTime vao,
            LocalDateTime ra) {
        HopDongLuuTru hd = new HopDongLuuTru();
        hd.setMaHopDong(maHd);
        hd.setTienCoc(500_000);
        hd.setCocYeuCau(500_000L);
        ThuCung tc = new ThuCung();
        tc.setTen(tenThu);
        KhachHang kh = new KhachHang();
        kh.setHoTen(tenKhach);
        kh.setSoDienThoai(sdt);
        return new HotelDTO.LichPhong(hd, tc, kh, vao, ra);
    }

    protected static BufferedImage veLenAnh(Component thanhPhan, int rong, int cao) {
        thanhPhan.setBounds(0, 0, rong, cao);
        layOutDeQuy(thanhPhan);
        BufferedImage anh = new BufferedImage(rong, cao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = anh.createGraphics();
        thanhPhan.paint(g2);
        g2.dispose();
        return anh;
    }

    protected static void layOutDeQuy(Component thanhPhan) {
        thanhPhan.doLayout();
        if (thanhPhan instanceof Container con) {
            for (Component child : con.getComponents()) {
                layOutDeQuy(child);
            }
        }
    }

    protected static void luuAnhNeuCauHinh(BufferedImage anh, String tenTep) {
        String thuMuc = System.getProperty("petstation.chupManHinhThuMuc");
        if (thuMuc == null || thuMuc.isBlank()) {
            return;
        }
        try {
            File out = new File(thuMuc, tenTep);
            ImageIO.write(anh, "png", out);
        } catch (IOException loi) {
            throw new AssertionError("Không lưu được ảnh kiểm thử giao diện.", loi);
        }
    }
}
