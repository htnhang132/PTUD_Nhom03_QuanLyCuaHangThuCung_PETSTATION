package com.petstation.gui.nhansu;

import com.petstation.gui.chung.CoSoPanel;
import com.petstation.gui.chung.HopThoai;
import com.petstation.gui.chung.MauUngDung;
import com.petstation.gui.chung.NutDinhDang;
import com.petstation.gui.chung.TacVuNen;
import com.petstation.gui.chung.thanhphan.DinhDangBang;
import com.petstation.service.hethong.NhatKyHeThongService;
import com.petstation.service.hethong.PhienDangNhapService;
import com.petstation.service.nhansu.LichLamViecService;
import com.petstation.service.nhansu.LichLamViecService.Muc;
import com.petstation.util.DinhDang;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Điều khiển biểu mẫu chọn nhân viên và lưu phân ca cho một ca làm việc. */
final class PhanCaDialog {

    private final Component cha;

    private final Runnable khiCapNhat;

    PhanCaDialog(Component cha, Runnable khiCapNhat) {
        this.cha = cha;
        this.khiCapNhat = khiCapNhat;
    }

    static final class DuLieuPhanCa {
        final List<Object[]> dsNhanVien;
        final List<Muc> lichTuan;
        final Map<String, Integer> gioTuanTheoNv;
        final int gioToiDaTuan;

        DuLieuPhanCa(
                List<Object[]> dsNhanVien,
                List<Muc> lichTuan,
                Map<String, Integer> gioTuanTheoNv,
                int gioToiDaTuan) {
            this.dsNhanVien = dsNhanVien;
            this.lichTuan = lichTuan;
            this.gioTuanTheoNv = gioTuanTheoNv;
            this.gioToiDaTuan = gioToiDaTuan;
        }
    }

    void hienThi(LocalDate ngay, int caLamViec, DuLieuPhanCa duLieu) {
        Window owner = SwingUtilities.getWindowAncestor(cha);
        JDialog dlg =
                new JDialog(
                        owner,
                        "Phân ca: "
                                + LichLamViecService.CAC_CA_LAM_VIEC[caLamViec]
                                + " ("
                                + LichLamViecService.CA_LAM_VIEC_CAC_THOI_GIAN[caLamViec]
                                + ") - Ngày "
                                + ngay.format(DinhDang.NGAY_CHUAN),
                        Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new BorderLayout(0, 10));
        LichTuanPanel.dangKyPhimTatHuyDialog(dlg);
        List<Muc> hienCo =
                new ArrayList<>(
                        duLieu.lichTuan.stream()
                                .filter(
                                        m ->
                                                m.layNgay().equals(ngay)
                                                        && m.layCaLamViec() == caLamViec)
                                .toList());
        Set<String> maHienCo = new HashSet<>();
        for (Muc m : hienCo) if (!m.kiemTraNghiPhep()) maHienCo.add(m.layMaNhanVien());
        DefaultTableModel model = taoMoHinhPhanCa(ngay, caLamViec, maHienCo, duLieu);
        JTable table = taoBangPhanCa(model);
        table.setPreferredScrollableViewportSize(new Dimension(640, 320));
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        JPanel khungDuoiChinh = taoChanTrangPhanCa(dlg, ngay, caLamViec, hienCo, maHienCo, model);
        dlg.add(taoBoLocPhanCa(sorter), BorderLayout.NORTH);
        dlg.add(new JScrollPane(table), BorderLayout.CENTER);
        dlg.add(khungDuoiChinh, BorderLayout.SOUTH);
        HopThoai.canChinhKichThuocVuaManHinh(dlg, 660, 420);
        HopThoai.chuanHoaCuaSo(dlg, owner);
        dlg.setVisible(true);
    }

    private DefaultTableModel taoMoHinhPhanCa(
            LocalDate ngay, int caLamViec, Set<String> maHienCo, DuLieuPhanCa duLieu) {
        String[] columns = {
            "Chọn", "Mã NV", "Họ tên", "Chức vụ", "Giờ tuần này", "Trạng thái / Ghi chú"
        };
        DefaultTableModel model =
                new DefaultTableModel(columns, 0) {
                    @Override
                    public Class<?> getColumnClass(int col) {
                        return col == 0 ? Boolean.class : String.class;
                    }

                    @Override
                    public boolean isCellEditable(int row, int col) {
                        return col == 0;
                    }
                };
        for (Object[] nv : duLieu.dsNhanVien) {
            if ("Nghỉ việc".equals(String.valueOf(nv[6]))) continue;
            String ma = String.valueOf(nv[0]);
            String chucVu = String.valueOf(nv[4]).toLowerCase();
            if (!maHienCo.contains(ma)
                    && (chucVu.contains("trưởng") || chucVu.contains("quản lý"))) {
                continue;
            }
            int gioTuan = duLieu.gioTuanTheoNv.getOrDefault(ma, 0);
            boolean daCoTrongCa = maHienCo.contains(ma);
            String canhBao =
                    xacDinhCanhBaoPhanCa(
                            ngay,
                            caLamViec,
                            ma,
                            daCoTrongCa,
                            gioTuan,
                            duLieu.gioToiDaTuan,
                            duLieu.lichTuan);
            model.addRow(
                    new Object[] {
                        daCoTrongCa,
                        ma,
                        String.valueOf(nv[1]),
                        String.valueOf(nv[4]),
                        gioTuan + " giờ",
                        canhBao
                    });
        }
        return model;
    }

    private static String xacDinhCanhBaoPhanCa(
            LocalDate ngay,
            int caLamViec,
            String ma,
            boolean daCoTrongCa,
            int gioTuan,
            int gioToiDaTuan,
            List<Muc> lichTuan) {
        for (Muc m : lichTuan) {
            if (!m.layNgay().equals(ngay) || !m.layMaNhanVien().equals(ma)) continue;
            if (m.kiemTraNghiPhep()) return "[!] Đang nghỉ phép";
            if (m.layCaLamViec() != caLamViec)
                return "[!] Đã có " + LichLamViecService.CAC_CA_LAM_VIEC[m.layCaLamViec()];
        }
        if (gioTuan >= gioToiDaTuan) {
            return "[!] Đã làm " + gioTuan + "h/" + gioToiDaTuan + "h tuần này";
        }
        if (!daCoTrongCa && gioTuan + 7 > gioToiDaTuan) {
            return "[!] Sẽ vượt " + gioToiDaTuan + "h nếu thêm (+7h)";
        }
        return "";
    }

    private static JTable taoBangPhanCa(DefaultTableModel model) {
        JTable table = new JTable(model);
        DinhDangBang.apDung(table);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        int[] widths = {0, 75, 140, 110, 90, 150};
        for (int i = 1; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        return table;
    }

    private JPanel taoBoLocPhanCa(TableRowSorter<DefaultTableModel> sorter) {
        JPanel khungTrenChinh = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        khungTrenChinh.setOpaque(false);
        JTextField oTimKiemNhanh = new JTextField(14);
        oTimKiemNhanh.setPreferredSize(new Dimension(180, MauUngDung.CAO_DAU_VAO));
        oTimKiemNhanh.putClientProperty("JTextField.showClearButton", true);
        oTimKiemNhanh.putClientProperty(
                "JTextField.placeholderText", "Tìm tên hoặc mã nhân viên...");
        JComboBox<String> cboRole =
                new JComboBox<>(new String[] {"Tất cả", "Bán hàng", "Spa", "Kho"});
        cboRole.setPreferredSize(new Dimension(160, MauUngDung.CAO_DAU_VAO));
        Runnable filterAction =
                () ->
                        apDungLocPhanCa(
                                sorter,
                                oTimKiemNhanh.getText(),
                                (String) cboRole.getSelectedItem());
        CoSoPanel.themBoLangNgheTaiLieu(oTimKiemNhanh, filterAction);
        cboRole.addActionListener(e -> filterAction.run());
        khungTrenChinh.add(new JLabel("Tìm:"));
        khungTrenChinh.add(oTimKiemNhanh);
        khungTrenChinh.add(new JLabel("Chức vụ:"));
        khungTrenChinh.add(cboRole);
        return khungTrenChinh;
    }

    private static void apDungLocPhanCa(
            TableRowSorter<DefaultTableModel> sorter, String tuKhoa, String role) {
        String text = tuKhoa.trim().toLowerCase();
        sorter.setRowFilter(
                new RowFilter<DefaultTableModel, Integer>() {
                    @Override
                    public boolean include(
                            Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                        String ma = entry.getStringValue(1).toLowerCase();
                        String ten = entry.getStringValue(2).toLowerCase();
                        String cv = entry.getStringValue(3);
                        boolean matchText =
                                text.isEmpty() || ma.contains(text) || ten.contains(text);
                        boolean matchRole =
                                "Tất cả".equals(role)
                                        || cv.toLowerCase().contains(role.toLowerCase());
                        return matchText && matchRole;
                    }
                });
    }

    private JPanel taoChanTrangPhanCa(
            JDialog dlg,
            LocalDate ngay,
            int caLamViec,
            List<Muc> hienCo,
            Set<String> maHienCo,
            DefaultTableModel model) {
        JPanel khungDuoiChinh = new JPanel(new BorderLayout(10, 0));
        khungDuoiChinh.setBorder(new EmptyBorder(8, 12, 10, 12));
        JLabel nhanThongTin =
                new JLabel(
                        "Yêu cầu tối thiểu: "
                                + LichLamViecService.NHO_NHAT_NHAN_VIEN[caLamViec]
                                + " nhân viên cho ca này.");
        nhanThongTin.setFont(MauUngDung.taoPhongChu(Font.ITALIC, 12));
        nhanThongTin.setForeground(MauUngDung.VAN_BAN_XAM);
        JPanel khungChuaNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        NutDinhDang nutLuuThayDoi = new NutDinhDang("Lưu phân ca", NutDinhDang.KieuNut.CHINH);
        NutDinhDang nutHuyBo = new NutDinhDang("Hủy", NutDinhDang.KieuNut.TRONG_SUOT);
        dlg.getRootPane().setDefaultButton(nutLuuThayDoi);
        nutLuuThayDoi.addActionListener(
                e -> luuPhanCa(dlg, nutLuuThayDoi, ngay, caLamViec, hienCo, maHienCo, model));
        nutHuyBo.addActionListener(e -> dlg.dispose());
        khungChuaNut.add(nutHuyBo);
        khungChuaNut.add(nutLuuThayDoi);
        khungDuoiChinh.add(nhanThongTin, BorderLayout.WEST);
        khungDuoiChinh.add(khungChuaNut, BorderLayout.EAST);
        return khungDuoiChinh;
    }

    private void luuPhanCa(
            JDialog dlg,
            NutDinhDang nutLuuThayDoi,
            LocalDate ngay,
            int caLamViec,
            List<Muc> hienCo,
            Set<String> maHienCo,
            DefaultTableModel model) {
        int selectedCount = 0;
        List<String> toAdd = new ArrayList<>();
        List<String> toRemove = new ArrayList<>();
        for (int r = 0; r < model.getRowCount(); r++) {
            String ma = String.valueOf(model.getValueAt(r, 1));
            if (Boolean.TRUE.equals(model.getValueAt(r, 0))) {
                selectedCount++;
                if (!maHienCo.contains(ma)) toAdd.add(ma);
            } else if (maHienCo.contains(ma)) {
                toRemove.add(ma);
            }
        }
        int toiThieu = LichLamViecService.NHO_NHAT_NHAN_VIEN[caLamViec];
        if (selectedCount < toiThieu
                && !HopThoai.xacNhan(
                        dlg,
                        "Ca này có "
                                + selectedCount
                                + " người (ít hơn mức tối thiểu "
                                + toiThieu
                                + "). Vẫn tiếp tục lưu?")) {
            return;
        }
        var phien = PhienDangNhapService.macDinh().yeuCauHienTai();
        nutLuuThayDoi.setEnabled(false);
        TacVuNen.chayCoPhien(
                phien,
                dlg::isDisplayable,
                () -> capNhatPhanCaNen(ngay, caLamViec, hienCo, toAdd, toRemove),
                () -> nutLuuThayDoi.setEnabled(true),
                ketQua -> xuLyKetQuaPhanCa(dlg, ketQua, maHienCo, hienCo, model),
                loi -> TacVuNen.baoLoi(dlg, loi));
    }

    private KetQuaPhanCa capNhatPhanCaNen(
            LocalDate ngay,
            int caLamViec,
            List<Muc> hienCo,
            List<String> toAdd,
            List<String> toRemove) {
        List<String> cacLoi = new ArrayList<>();
        List<String> daThem = new ArrayList<>();
        List<String> daXoa = new ArrayList<>();
        for (String ma : toAdd) {
            String err = LichLamViecService.macDinh().phanCong(ngay, caLamViec, ma);
            if (err != null) cacLoi.add("Lỗi phân ca " + ma + ": " + err);
            else daThem.add(ma);
        }
        for (String ma : toRemove) {
            hienCo.stream()
                    .filter(x -> x.layMaNhanVien().equals(ma))
                    .findFirst()
                    .ifPresent(
                            m -> {
                                LichLamViecService.macDinh().xoa(m);
                                daXoa.add(ma);
                            });
        }
        NhatKyHeThongService.macDinh()
                .ghiNhatKy(
                        "Phân lịch",
                        "Cập nhật "
                                + LichLamViecService.CAC_CA_LAM_VIEC[caLamViec]
                                + " ngày "
                                + ngay.format(DinhDang.NGAY_CHUAN));
        List<Muc> capNhat =
                LichLamViecService.macDinh().layO(ngay, caLamViec).stream()
                        .filter(m -> !m.kiemTraNghiPhep())
                        .toList();
        return new KetQuaPhanCa(cacLoi, daThem, daXoa, capNhat);
    }

    private void xuLyKetQuaPhanCa(
            JDialog dlg,
            KetQuaPhanCa ketQua,
            Set<String> maHienCo,
            List<Muc> hienCo,
            DefaultTableModel model) {
        maHienCo.addAll(ketQua.daThem);
        maHienCo.removeAll(ketQua.daXoa);
        hienCo.clear();
        hienCo.addAll(ketQua.lichCapNhat);
        for (int r = 0; r < model.getRowCount(); r++) {
            String ma = String.valueOf(model.getValueAt(r, 1));
            model.setValueAt(maHienCo.contains(ma), r, 0);
        }
        for (String loi : ketQua.cacLoi) HopThoai.hienThiCanhBao(dlg, loi);
        khiCapNhat.run();
        if (ketQua.cacLoi.isEmpty()) dlg.dispose();
    }

    private static final class KetQuaPhanCa {
        private final List<String> cacLoi;
        private final List<String> daThem;
        private final List<String> daXoa;
        private final List<Muc> lichCapNhat;

        private KetQuaPhanCa(
                List<String> cacLoi,
                List<String> daThem,
                List<String> daXoa,
                List<Muc> lichCapNhat) {
            this.cacLoi = List.copyOf(cacLoi);
            this.daThem = List.copyOf(daThem);
            this.daXoa = List.copyOf(daXoa);
            this.lichCapNhat = List.copyOf(lichCapNhat);
        }
    }
}
