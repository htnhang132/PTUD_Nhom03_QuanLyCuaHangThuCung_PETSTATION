package com.petstation.dao.pheduyet.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import com.petstation.database.ThaoTacSQL;

import org.junit.jupiter.api.Test;

import java.util.Collections;

class DeXuatGiaDAOImplTest {
    @Test
    void docGiaDaDinhDangVaGiaKemMaSanPham() {
        try (var sql = mockStatic(ThaoTacSQL.class)) {
            var dao = new DeXuatGiaDAOImpl();
            for (String[] noiDung :
                    new String[][] {
                        {"25,000 đ", "30,000 đ"},
                        {"25.000₫", "30.000₫"},
                        {"SP000041: 25000", "SP000041: 30000"},
                        {"25000.00", "30000.00"}
                    }) {
                sql.when(() -> ThaoTacSQL.truyVan(anyString(), eq("YC1"), eq("YC1")))
                        .thenReturn(
                                Collections.singletonList(
                                        new Object[] {"SP000041", noiDung[0], noiDung[1], 20000L}));
                var gia = dao.timChoDuyet("YC1").orElseThrow();
                assertThat(gia.giaCu()).isEqualTo(25000);
                assertThat(gia.giaMoi()).isEqualTo(30000);
                assertThat(gia.giaHienTai()).isEqualTo(20000);
            }
        }
    }

    @Test
    void chanGiaDeXuatHongHoacBangKhong() {
        try (var sql = mockStatic(ThaoTacSQL.class)) {
            for (String gia : new String[] {"30,00 đ", "-30000", "", "0", "chưa có giá"}) {
                sql.when(() -> ThaoTacSQL.truyVan(anyString(), eq("YC1"), eq("YC1")))
                        .thenReturn(
                                Collections.singletonList(
                                        new Object[] {"SP000041", "25000", gia, 25000L}));
                assertThatThrownBy(() -> new DeXuatGiaDAOImpl().timChoDuyet("YC1"))
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("Giá");
            }
        }
    }
}
