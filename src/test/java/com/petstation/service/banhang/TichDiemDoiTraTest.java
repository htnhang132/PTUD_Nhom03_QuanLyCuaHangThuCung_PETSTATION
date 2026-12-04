package com.petstation.service.banhang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.petstation.service.hethong.CaiDatService;

import org.junit.jupiter.api.Test;

class TichDiemDoiTraTest {

    @Test
    void doiTraDungTyLeCauHinhVaKhongTuThayBangTyLeMacDinhKhiLoi() {
        CaiDatService caiDat = mock(CaiDatService.class);
        try (var macDinh = mockStatic(CaiDatService.class)) {
            macDinh.when(CaiDatService::macDinh).thenReturn(caiDat);
            when(caiDat.laySoTienChoMoiDiemTichLuy()).thenReturn(25000L);
            assertThat(DoiTraService.tinhDiemChenhLech(120000)).isEqualTo(4);
            when(caiDat.laySoTienChoMoiDiemTichLuy()).thenReturn(0L);
            assertThatThrownBy(() -> DoiTraService.tinhDiemChenhLech(120000))
                    .isInstanceOf(IllegalArgumentException.class);
            when(caiDat.laySoTienChoMoiDiemTichLuy())
                    .thenThrow(new IllegalStateException("Không đọc được cấu hình"));
            assertThatThrownBy(() -> DoiTraService.tinhDiemChenhLech(120000))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
