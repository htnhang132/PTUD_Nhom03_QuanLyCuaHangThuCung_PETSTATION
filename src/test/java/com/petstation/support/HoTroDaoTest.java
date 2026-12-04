package com.petstation.support;

import com.petstation.dto.PhienDangNhap;
import com.petstation.model.chung.Quyen;
import com.petstation.model.chung.VaiTro;
import com.petstation.model.hethong.TaiKhoan;
import com.petstation.model.nhansu.NhanVien;
import com.petstation.service.hethong.PhienDangNhapService;

import org.junit.jupiter.api.AfterEach;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** DAO giả có kiểu và phiên dùng trong các test hợp đồng service. */
public abstract class HoTroDaoTest {

    @SuppressWarnings("unchecked")
    protected static <T> T giaLap(Class<T> giaoDien, InvocationHandler boXuLy) {
        return (T)
                Proxy.newProxyInstance(
                        giaoDien.getClassLoader(), new Class<?>[] {giaoDien}, boXuLy);
    }

    protected static <T> T trong(Class<T> giaoDien) {
        return giaLap(
                giaoDien,
                (proxy, method, args) -> {
                    Class<?> kieuTraVe = method.getReturnType();
                    if (kieuTraVe == boolean.class) return false;
                    if (kieuTraVe == int.class) return 0;
                    if (kieuTraVe == long.class) return 0L;
                    if (kieuTraVe == double.class) return 0.0;
                    if (List.class.isAssignableFrom(kieuTraVe)) return List.of();
                    if (Optional.class.isAssignableFrom(kieuTraVe)) return Optional.empty();
                    return null;
                });
    }

    protected static PhienDangNhap taoPhien(VaiTro vaiTro, Set<Quyen> cacQuyen) {
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap("tester");
        tk.setVaiTro(vaiTro);
        NhanVien nv = new NhanVien();
        nv.setMaNhanVien("NV0001");
        nv.setHoTen("Nhân viên kiểm thử");
        return new PhienDangNhap(tk, nv, cacQuyen);
    }

    @AfterEach
    protected void donDep() {
        PhienDangNhapService.macDinh().datPhienDangNhap(null);
    }
}
