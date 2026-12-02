package com.petstation.gui.spa;

import com.petstation.gui.chung.MauUngDung;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;

/** Bố cục co giãn và các thành phần trình bày của phiếu Spa. */
final class BoCucPhieuSpa {

    private BoCucPhieuSpa() {}

    static JPanel taoLuoi() {
        return new LuoiSpaCoGian();
    }

    private static final class LuoiSpaCoGian extends JPanel {
        private boolean dangHep;

        LuoiSpaCoGian() {
            super(new GridBagLayout());
        }

        @Override
        public void doLayout() {
            if (getComponentCount() >= 2) {
                GridBagLayout layout = (GridBagLayout) getLayout();
                Component trai = getComponent(0), phai = getComponent(1);
                GridBagConstraints a = layout.getConstraints(trai);
                GridBagConstraints b = layout.getConstraints(phai);
                boolean hep = getWidth() < 1050;
                boolean doiBoCuc = dangHep != hep;
                dangHep = hep;
                a.gridx = 0;
                a.gridy = 0;
                a.weightx = 1;
                a.weighty = hep ? 0 : 1;
                b.gridx = hep ? 0 : 1;
                b.gridy = hep ? 1 : 0;
                b.weightx = 1;
                b.weighty = 1;
                a.insets = new Insets(0, 0, hep ? 12 : 0, hep ? 0 : 12);
                b.insets = new Insets(0, 0, 0, 0);
                layout.setConstraints(trai, a);
                layout.setConstraints(phai, b);
                if (doiBoCuc) revalidate();
            }
            super.doLayout();
        }

        @Override
        public Dimension getPreferredSize() {
            if (getComponentCount() < 2 || !dangHep) return super.getPreferredSize();
            Dimension trai = getComponent(0).getPreferredSize();
            Dimension phai = getComponent(1).getPreferredSize();
            Insets le = getInsets();
            return new Dimension(
                    Math.max(trai.width, phai.width) + le.left + le.right,
                    trai.height + phai.height + 12 + le.top + le.bottom);
        }
    }

    private static final class KhungCuonCoGian extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(
                Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(
                Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    static JPanel taoKhungCuonTheoChieuRong() {
        return new KhungCuonCoGian();
    }

    static JScrollPane taoVungCuon(JPanel noiDung) {
        JScrollPane cuon = new JScrollPane(noiDung);
        cuon.setBorder(null);
        cuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getViewport().setBackground(MauUngDung.NEN_KEM);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        return cuon;
    }

    static JPanel hangBieuMau(String tieuDe, Component... cac) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 0, 2, 8);
        g.anchor = GridBagConstraints.WEST;
        JLabel nhan = new JLabel(tieuDe);
        nhan.setFont(MauUngDung.taoPhongChu(Font.BOLD, 12));
        nhan.setForeground(MauUngDung.VAN_BAN_TOI);
        nhan.setPreferredSize(new Dimension(96, 30));
        p.add(nhan, g);

        JPanel phai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        phai.setOpaque(false);
        for (Component c : cac) {
            phai.add(c);
        }
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        p.add(phai, g);
        return p;
    }

    static JPanel hangBieuMauRong(String tieuDe, Component noiDung) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        JLabel nhan = new JLabel(tieuDe);
        nhan.setFont(MauUngDung.taoPhongChu(Font.BOLD, 12));
        nhan.setForeground(MauUngDung.VAN_BAN_TOI);
        nhan.setPreferredSize(new Dimension(96, 30));
        p.add(nhan, BorderLayout.WEST);
        p.add(noiDung, BorderLayout.CENTER);
        return p;
    }

    static JScrollPane taoOChuCuon(JTextArea oNhap, int soDong, int chieuCao) {
        oNhap.setFont(MauUngDung.taoPhongChu(Font.PLAIN, 13));
        oNhap.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        oNhap.setLineWrap(true);
        oNhap.setWrapStyleWord(true);
        oNhap.setRows(soDong);
        JScrollPane cuon = new JScrollPane(oNhap);
        cuon.setPreferredSize(new Dimension(320, chieuCao));
        return cuon;
    }

    static JLabel nhanNho(String vanBan) {
        JLabel l = new JLabel(vanBan);
        l.setFont(MauUngDung.taoPhongChu(Font.BOLD, 12));
        l.setForeground(MauUngDung.VAN_BAN_TOI);
        return l;
    }

    static JLabel goiY(String noiDung) {
        JLabel l = new JLabel(noiDung);
        l.setFont(MauUngDung.taoPhongChu(Font.ITALIC, 11));
        l.setForeground(MauUngDung.VAN_BAN_XAM);
        return l;
    }
}
