package com.petstation.database;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Savepoint;

/** Kết nối giả dùng chung cho test service, không mở kết nối SQL thật. */
public final class KetNoiGiaLap {

    private KetNoiGiaLap() {}

    public static AutoCloseable chayTrongKetNoiGia() {
        Savepoint diemLuuGia =
                (Savepoint)
                        Proxy.newProxyInstance(
                                Savepoint.class.getClassLoader(),
                                new Class<?>[] {Savepoint.class},
                                (proxy, method, args) -> null);
        Connection ketNoiGia =
                (Connection)
                        Proxy.newProxyInstance(
                                Connection.class.getClassLoader(),
                                new Class<?>[] {Connection.class},
                                (proxy, method, args) -> {
                                    if ("setSavepoint".equals(method.getName())) return diemLuuGia;
                                    return null;
                                });
        ThaoTacSQL.ganKetNoiHienTai(ketNoiGia);
        return () -> ThaoTacSQL.ganKetNoiHienTai(null);
    }
}
