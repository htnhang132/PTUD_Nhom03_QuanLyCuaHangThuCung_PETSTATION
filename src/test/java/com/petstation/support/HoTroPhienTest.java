package com.petstation.support;

import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.service.hethong.PhienDangNhapService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.util.EnumSet;

/** Tạo phiên quản lý cho từng test và luôn dọn phiên sau khi chạy. */
public abstract class HoTroPhienTest {

    @BeforeEach
    protected void thietLapPhien() {
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap("admin_test");
        tk.setVaiTro(VaiTro.QUAN_LY_CUA_HANG);
        NhanVien nv = new NhanVien();
        nv.setMaNhanVien("NV0001");
        nv.setHoTen("Kiểm thử viên");
        PhienDangNhapService.macDinh()
                .datPhienDangNhap(new PhienDangNhap(tk, nv, EnumSet.allOf(Quyen.class)));
    }

    @AfterEach
    protected void donDepPhien() {
        PhienDangNhapService.macDinh().datPhienDangNhap(null);
    }
}
