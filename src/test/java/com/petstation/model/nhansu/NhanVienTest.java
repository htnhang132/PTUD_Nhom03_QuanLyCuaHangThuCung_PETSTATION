package com.petstation.model.nhansu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

class NhanVienTest {

    @Test
    void nhanVienChuaCoMaVaKhoaBamSauKhiGanMa() {
        NhanVien a = new NhanVien();
        NhanVien b = new NhanVien();
        assertThat(a).isNotEqualTo(b);
        HashSet<NhanVien> tap = new HashSet<>();
        tap.add(a);
        a.setMaNhanVien("NV1");
        assertThat(tap).contains(a);
        b.setMaNhanVien("NV1");
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }
}
