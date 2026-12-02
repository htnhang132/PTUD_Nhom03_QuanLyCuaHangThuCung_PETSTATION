package com.petstation.gui.chung;

import com.petstation.gui.chung.QuanLyDanhMucPanel.Kieu;
import com.petstation.gui.chung.QuanLyDanhMucPanel.TruongDuLieu;
import com.petstation.gui.chung.thanhphan.BoChonNgay;
import com.petstation.gui.chung.thanhphan.BoSoanThaoTruong;
import com.petstation.gui.chung.thanhphan.TruongMatKhauAnHien;
import com.petstation.util.DinhDang;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.ToolTipManager;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Tạo, đọc và cập nhật các trường nhập của biểu mẫu danh mục. */
final class DauVaoDanhMuc {

    private final List<TruongDuLieu> cacTruong;

    private final JComponent[] cacDauVao;

    private final BoSoanThaoTruong[] cacBoSoanThao;

    private final Component cha;

    private final IntConsumer khiEnter;

    DauVaoDanhMuc(
            List<TruongDuLieu> cacTruong,
            JComponent[] cacDauVao,
            BoSoanThaoTruong[] cacBoSoanThao,
            Component cha,
            IntConsumer khiEnter) {
        this.cacTruong = cacTruong;
        this.cacDauVao = cacDauVao;
        this.cacBoSoanThao = cacBoSoanThao;
        this.cha = cha;
        this.khiEnter = khiEnter;
    }

    JComponent taoDauVao(int chiSo, TruongDuLieu truongDangXet) {
        if (truongDangXet.nhieuDong) return taoVungVanBanCuon(2, 56, 48);
        return switch (truongDangXet.kieu) {
            case MAT_KHAU -> taoMatKhauDauVao(chiSo);
            case HOP_CHON ->
                    truongDangXet.timNhanh
                            ? taoHopChonTimNhanh(truongDangXet)
                            : taoHopChonDauVao(truongDangXet);
            case VUNG -> taoVungVanBanCuon(3, 96, 72);
            case TUY_CHINH -> {
                BoSoanThaoTruong boSoanThao = truongDangXet.boSoanThaoBoTao.get();
                cacBoSoanThao[chiSo] = boSoanThao;
                yield boSoanThao.layThanhPhan();
            }
            case TEP -> taoChonTepDauVao(chiSo, truongDangXet);
            case NGAY -> taoChonNgayDauVao(chiSo, truongDangXet);
            default -> layVanBanDauVao(chiSo, truongDangXet);
        };
    }

    private TruongMatKhauAnHien taoMatKhauDauVao(int chiSo) {
        TruongMatKhauAnHien oMatKhau = new TruongMatKhauAnHien(20);
        oMatKhau.setPreferredSize(new Dimension(100, MauUngDung.CAO_DAU_VAO));
        oMatKhau.setMinimumSize(new Dimension(80, MauUngDung.CAO_DAU_VAO));
        oMatKhau.layTruongMatKhau().addActionListener(e -> khiEnter.accept(chiSo));
        return oMatKhau;
    }

    private JPanel taoHopChonTimNhanh(TruongDuLieu truongDangXet) {
        JComboBox<String> cboHop = taoHopChonDauVao(truongDangXet);
        JTextField oLoc = new JTextField();
        oLoc.setFont(MauUngDung.taoPhongChu(Font.PLAIN, 12));
        oLoc.setPreferredSize(new Dimension(100, MauUngDung.CAO_DAU_VAO));
        oLoc.putClientProperty("JTextField.placeholderText", "Lọc nhanh theo mã, tên, SĐT...");
        oLoc.putClientProperty("JTextField.showClearButton", true);
        JPanel khung = new JPanel(new BorderLayout(0, 4));
        khung.setOpaque(false);
        khung.add(oLoc, BorderLayout.NORTH);
        khung.add(cboHop, BorderLayout.CENTER);
        khung.putClientProperty("combo", cboHop);
        khung.putClientProperty("filter", oLoc);
        cboHop.addActionListener(
                e -> {
                    Object sel = cboHop.getSelectedItem();
                    if (sel != null) khung.putClientProperty("lastSelected", sel.toString());
                });
        oLoc.addKeyListener(
                new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                            cboHop.requestFocusInWindow();
                            if (cboHop.getItemCount() > 0 && cboHop.isShowing()) {
                                cboHop.showPopup();
                            }
                            e.consume();
                        } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE
                                && !oLoc.getText().isEmpty()) {
                            oLoc.setText("");
                            e.consume();
                        }
                    }
                });
        oLoc.addActionListener(
                e -> {
                    cboHop.requestFocusInWindow();
                    if (cboHop.getItemCount() > 1 && cboHop.isShowing()) {
                        cboHop.showPopup();
                    }
                });
        CoSoPanel.themBoLangNgheTaiLieu(
                oLoc, () -> locHopChonTimNhanh(khung, cboHop, truongDangXet, oLoc.getText()));
        return khung;
    }

    private void locHopChonTimNhanh(
            JPanel khung, JComboBox<String> cboHop, TruongDuLieu truong, String tuKhoa) {
        if (Boolean.TRUE.equals(khung.getClientProperty("resetting"))) return;
        String[] tatCa =
                khung.getClientProperty("all") instanceof String[] ds
                        ? ds
                        : layCacLuaChonCua(truong);
        String tk = tuKhoa == null ? "" : tuKhoa.trim().toLowerCase(Locale.ROOT);
        Object dangChonTruoc =
                cboHop.getSelectedItem() != null
                        ? cboHop.getSelectedItem()
                        : khung.getClientProperty("lastSelected");
        List<String> khop = new ArrayList<>();
        for (String muc : tatCa) {
            if (tk.isEmpty() || CoSoPanel.khopTimKiem(muc, tk)) {
                khop.add(muc);
            }
        }
        cboHop.setModel(new DefaultComboBoxModel<>(khop.toArray(String[]::new)));
        if (dangChonTruoc != null && khop.contains(dangChonTruoc.toString())) {
            cboHop.setSelectedItem(dangChonTruoc);
        } else if (!khop.isEmpty()) {
            cboHop.setSelectedIndex(0);
        }
    }

    private static JScrollPane taoVungVanBanCuon(int soDong, int caoUuTien, int caoToiThieu) {
        JTextArea oNhapLieu =
                new JTextArea(soDong, 20) {
                    @Override
                    public boolean getScrollableTracksViewportWidth() {
                        return true;
                    }
                };
        oNhapLieu.setLineWrap(true);
        oNhapLieu.setWrapStyleWord(true);
        oNhapLieu.setFont(MauUngDung.taoPhongChu(Font.PLAIN, 13));
        oNhapLieu.setBorder(new EmptyBorder(4, 6, 4, 6));
        JScrollPane scr =
                new JScrollPane(
                        oNhapLieu,
                        ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                        ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scr.setBorder(BorderFactory.createLineBorder(MauUngDung.VIEN));
        scr.setPreferredSize(new Dimension(100, caoUuTien));
        scr.setMinimumSize(new Dimension(100, caoToiThieu));
        return scr;
    }

    private JComboBox<String> taoHopChonDauVao(TruongDuLieu truongDangXet) {
        JComboBox<String> cboHop =
                new JComboBox<>(layCacLuaChonCua(truongDangXet)) {
                    @Override
                    public String getToolTipText(MouseEvent event) {
                        Object chon = getSelectedItem();
                        if (chon != null) {
                            String vanBan = chon.toString();
                            if (!vanBan.isEmpty()
                                    && getWidth() > 32
                                    && getFontMetrics(getFont()).stringWidth(vanBan)
                                            > getWidth() - 32) {
                                return vanBan;
                            }
                        }
                        return super.getToolTipText(event);
                    }
                };
        cboHop.setFont(MauUngDung.taoPhongChu(Font.PLAIN, 13));
        cboHop.setPreferredSize(new Dimension(120, MauUngDung.CAO_DAU_VAO));
        cboHop.setMinimumSize(new Dimension(80, MauUngDung.CAO_DAU_VAO));
        ToolTipManager.sharedInstance().registerComponent(cboHop);
        return cboHop;
    }

    private JPanel taoChonTepDauVao(int chiSo, TruongDuLieu truongDangXet) {
        JPanel khungTam = new JPanel(new BorderLayout(6, 0));
        khungTam.setOpaque(false);
        JTextField oGiaTriTam = layVanBanDauVao(chiSo, truongDangXet);
        NutDinhDang btnChon = new NutDinhDang("Chọn ảnh...", NutDinhDang.KieuNut.TRONG_SUOT);
        btnChon.addActionListener(
                suKien -> {
                    JFileChooser chonTep = new JFileChooser();
                    chonTep.setFileFilter(
                            new FileNameExtensionFilter("Ảnh (jpg, png)", "jpg", "jpeg", "png"));
                    if (chonTep.showOpenDialog(cha) == JFileChooser.APPROVE_OPTION)
                        oGiaTriTam.setText(chonTep.getSelectedFile().getAbsolutePath());
                });
        khungTam.add(oGiaTriTam, BorderLayout.CENTER);
        khungTam.add(btnChon, BorderLayout.EAST);
        khungTam.putClientProperty("text", oGiaTriTam);
        return khungTam;
    }

    private JPanel taoChonNgayDauVao(int chiSo, TruongDuLieu truongDangXet) {
        JPanel khungTam = new JPanel(new BorderLayout(6, 0));
        khungTam.setOpaque(false);
        JTextField oGiaTriTam = layVanBanDauVao(chiSo, truongDangXet);
        JButton btnChonNgay = BoChonNgay.taoNutLich(oGiaTriTam, DinhDang.NGAY_CHUAN);
        btnChonNgay.setName("chonNgay:" + truongDangXet.nhan);
        btnChonNgay.setPreferredSize(new Dimension(36, MauUngDung.CAO_DAU_VAO));
        khungTam.add(oGiaTriTam, BorderLayout.CENTER);
        khungTam.add(btnChonNgay, BorderLayout.EAST);
        khungTam.putClientProperty("text", oGiaTriTam);
        khungTam.putClientProperty("button", btnChonNgay);
        return khungTam;
    }

    private JTextField layVanBanDauVao(int chiSo, TruongDuLieu truongDangXet) {
        JTextField oGiaTriTam =
                new JTextField() {
                    @Override
                    public String getToolTipText(MouseEvent event) {
                        String vanBan = getText();
                        if (vanBan != null && !vanBan.isEmpty()) {
                            Insets le = getInsets();
                            int rongKhaDung = getWidth() - le.left - le.right;
                            int rongChu = getFontMetrics(getFont()).stringWidth(vanBan);
                            if (rongKhaDung > 0 && rongChu > rongKhaDung) {
                                return vanBan;
                            }
                        }
                        return super.getToolTipText(event);
                    }
                };
        oGiaTriTam.setFont(MauUngDung.taoPhongChu(Font.PLAIN, 13));
        oGiaTriTam.setPreferredSize(new Dimension(100, MauUngDung.CAO_DAU_VAO));
        oGiaTriTam.setMinimumSize(new Dimension(80, MauUngDung.CAO_DAU_VAO));
        if (truongDangXet.kieu == Kieu.NGAY)
            oGiaTriTam.setToolTipText("Định dạng dd/MM/yyyy hoặc chọn từ lịch");
        if (truongDangXet.kieu == Kieu.TIEN_TE) {
            oGiaTriTam.addFocusListener(
                    new FocusAdapter() {
                        @Override
                        public void focusGained(FocusEvent e) {
                            if (!oGiaTriTam.isEnabled()) return;
                            String raw = docTienTeHopLe(oGiaTriTam.getText());
                            if (!"?".equals(raw)) {
                                oGiaTriTam.setText(raw);
                            }
                            oGiaTriTam.selectAll();
                        }

                        @Override
                        public void focusLost(FocusEvent e) {
                            String raw = docTienTeHopLe(oGiaTriTam.getText());
                            if (!raw.isEmpty() && !"?".equals(raw)) {
                                oGiaTriTam.setText(DinhDang.dinhDang(DinhDang.doc(raw)));
                            }
                        }
                    });
        }
        if (truongDangXet.kieu != Kieu.TEP) {
            oGiaTriTam.addActionListener(e -> khiEnter.accept(chiSo));
        }
        ToolTipManager.sharedInstance().registerComponent(oGiaTriTam);
        return oGiaTriTam;
    }

    static String[] layCacLuaChonCua(TruongDuLieu truongDangXet) {
        if (truongDangXet.dongCacLuaChon != null)
            return truongDangXet.dongCacLuaChon.get().toArray(String[]::new);
        return truongDangXet.cacLuaChon;
    }

    @SuppressWarnings("unchecked")
    static JComboBox<String> layHopChonTuComponent(JComponent comp) {
        if (comp instanceof JComboBox<?> cbo) return (JComboBox<String>) cbo;
        if (comp != null && comp.getClientProperty("combo") instanceof JComboBox<?> cbo) {
            return (JComboBox<String>) cbo;
        }
        return null;
    }

    String layDauVao(int chiSo) {
        TruongDuLieu truongDangXet = cacTruong.get(chiSo);
        JComponent vao = cacDauVao[chiSo];
        if (truongDangXet.nhieuDong || truongDangXet.kieu == Kieu.VUNG) {
            return ((JTextArea) ((JScrollPane) vao).getViewport().getView()).getText().trim();
        }
        return switch (truongDangXet.kieu) {
            case HOP_CHON -> {
                JComboBox<String> cboHop = layHopChonTuComponent(vao);
                Object chuoi = cboHop == null ? null : cboHop.getSelectedItem();
                yield chuoi == null ? "" : chuoi.toString();
            }
            case TUY_CHINH -> cacBoSoanThao[chiSo].lay();
            case TEP -> ((JTextField) vao.getClientProperty("text")).getText().trim();
            case NGAY -> {
                String vanBan = ((JTextField) vao.getClientProperty("text")).getText().trim();
                LocalDate ngay = BoChonNgay.docNgayLinhHoat(vanBan, DinhDang.NGAY_CHUAN);
                yield ngay != null ? DinhDang.NGAY_CHUAN.format(ngay) : vanBan;
            }
            case TIEN_TE -> docTienTeHopLe(((JTextField) vao).getText());
            case MAT_KHAU -> ((TruongMatKhauAnHien) vao).layVanBanMatKhau().trim();
            default -> ((JTextField) vao).getText().trim();
        };
    }

    private static String docTienTeHopLe(String vanBan) {
        if (vanBan == null || vanBan.isBlank()) return "";
        long giaTriSo = DinhDang.docTienKhongAm(vanBan);
        return giaTriSo < 0 ? "?" : String.valueOf(giaTriSo);
    }

    void datDauVao(int chiSo, String giaTri) {
        TruongDuLieu truongDangXet = cacTruong.get(chiSo);
        JComponent vao = cacDauVao[chiSo];
        String giaTri2 = giaTri == null ? "" : giaTri;
        if (truongDangXet.nhieuDong || truongDangXet.kieu == Kieu.VUNG) {
            JTextArea oNhapLieu = (JTextArea) ((JScrollPane) vao).getViewport().getView();
            oNhapLieu.setText(giaTri2);
            oNhapLieu.setCaretPosition(0);
            return;
        }
        switch (truongDangXet.kieu) {
            case HOP_CHON -> napLuaChonHopChon(vao, truongDangXet, giaTri2);
            case TUY_CHINH -> cacBoSoanThao[chiSo].dat(giaTri2);
            case TEP, NGAY -> ((JTextField) vao.getClientProperty("text")).setText(giaTri2);
            case TIEN_TE ->
                    ((JTextField) vao)
                            .setText(
                                    giaTri2.isEmpty()
                                            ? ""
                                            : DinhDang.dinhDang(DinhDang.doc(giaTri2)));
            case MAT_KHAU -> {
                TruongMatKhauAnHien tm = (TruongMatKhauAnHien) vao;
                if (giaTri2.isEmpty()) tm.xoa();
                else tm.layTruongMatKhau().setText(giaTri2);
            }
            default -> ((JTextField) vao).setText(giaTri2);
        }
    }

    void napLuaChonHopChon(JComponent vao, TruongDuLieu truongDangXet, String giaTriCanChon) {
        JComboBox<String> cboHop = layHopChonTuComponent(vao);
        if (cboHop == null) return;
        String[] cacLuaChon = layCacLuaChonCua(truongDangXet);
        if (vao instanceof JPanel khung
                && khung.getClientProperty("filter") instanceof JTextField oLoc) {
            khung.putClientProperty("all", cacLuaChon);
            khung.putClientProperty("resetting", Boolean.TRUE);
            try {
                oLoc.setText("");
            } finally {
                khung.putClientProperty("resetting", Boolean.FALSE);
            }
        }
        cboHop.setModel(new DefaultComboBoxModel<>(cacLuaChon));
        String giaTriChon = giaTriCanChon;
        cboHop.setSelectedItem(giaTriChon);
        if ((cboHop.getSelectedItem() == null || !cboHop.getSelectedItem().equals(giaTriChon))
                && !giaTriChon.isEmpty()) {
            String tienTo = giaTriChon + " - ";
            for (String muc : cacLuaChon) {
                if (muc != null && (muc.equals(giaTriChon) || muc.startsWith(tienTo))) {
                    giaTriChon = muc;
                    cboHop.setSelectedItem(muc);
                    break;
                }
            }
        }
        if (cboHop.getSelectedItem() == null || !cboHop.getSelectedItem().equals(giaTriChon)) {
            if (!giaTriChon.isEmpty()) {
                cboHop.addItem(giaTriChon);
                cboHop.setSelectedItem(giaTriChon);
            } else if (cboHop.getItemCount() > 0) cboHop.setSelectedIndex(0);
        }
    }

    void datDauVaoDuocBat(int chiSo, boolean duocBat) {
        TruongDuLieu truongDangXet = cacTruong.get(chiSo);
        JComponent vao = cacDauVao[chiSo];
        if (truongDangXet.nhieuDong || truongDangXet.kieu == Kieu.VUNG) {
            JTextArea oNhapLieu = (JTextArea) ((JScrollPane) vao).getViewport().getView();
            oNhapLieu.setEditable(duocBat);
            oNhapLieu.setEnabled(duocBat);
            oNhapLieu.setForeground(duocBat ? MauUngDung.VAN_BAN_TOI : MauUngDung.VO_HIEU_HOA);
            oNhapLieu.setDisabledTextColor(MauUngDung.VO_HIEU_HOA);
            Color bg = duocBat ? Color.WHITE : MauUngDung.XAM_TRUNG_TINH;
            oNhapLieu.setBackground(bg);
            ((JScrollPane) vao).getViewport().setBackground(bg);
            vao.setBackground(bg);
        } else if (truongDangXet.kieu == Kieu.TUY_CHINH) {
            cacBoSoanThao[chiSo].datDuocBat(duocBat);
        } else if (truongDangXet.kieu == Kieu.TEP
                || truongDangXet.kieu == Kieu.NGAY
                || (truongDangXet.kieu == Kieu.HOP_CHON
                        && vao.getClientProperty("combo") != null)) {
            vao.setEnabled(duocBat);
            for (Component khoaDangXet : ((JPanel) vao).getComponents())
                khoaDangXet.setEnabled(duocBat);
            if (vao.getClientProperty("filter") instanceof JTextField oLoc) {
                oLoc.setVisible(duocBat);
                vao.revalidate();
            }
        } else {
            vao.setEnabled(duocBat);
        }
    }
}
