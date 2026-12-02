# Kiến trúc dự án Pet Station

Tài liệu mô tả mã nguồn hiện tại, đối chiếu ngày 01/12/2026. Pet Station là ứng dụng desktop quản lý cửa hàng thú cưng, viết bằng Java 17, dùng Swing/FlatLaf và lưu dữ liệu trong SQL Server. Giao diện, nghiệp vụ và truy cập dữ liệu chạy trong cùng một tiến trình Java; SQL Server là dịch vụ lưu trữ bên ngoài.

Hướng dẫn cài đặt nằm ở [SETUP.md](SETUP.md). Quy ước phát triển nằm ở [CONTRIBUTING.md](CONTRIBUTING.md) và [Chuẩn code](docs/CHUAN_CODE.md). Kết quả kiểm thử và các hạn chế được ghi trong [Rà soát mã nguồn](docs/RA_SOAT_MA_NGUON.md).

## 1. Các tầng và luồng phụ thuộc

```mermaid
flowchart TD
    NV["Nhân viên"] --> GUI["GUI: Swing Frame, Panel, Dialog"]
    GUI --> DV["Service: quyền và nghiệp vụ"]
    DV --> DAO["DAO: interface và implementation theo phân hệ"]
    DV --> GD["QuanLyGiaoDich"]
    DAO --> JDBC["ThaoTacSQL / Connection JDBC"]
    GD --> JDBC
    JDBC --> KN["KetNoiCSDL: DriverManager"]
    KN --> DB[("Microsoft SQL Server")]
```

Model và DTO được các tầng sử dụng để biểu diễn dữ liệu, trạng thái và kết quả xử lý. Sơ đồ thể hiện luồng thao tác chính; kết quả truy vấn được trả ngược về giao diện. Các callback sự kiện cho phép service thông báo thay đổi mà không cần phụ thuộc vào lớp Swing.

| Package    | Trách nhiệm trong mã hiện tại                                                      | Ví dụ                                                                    |
| ---------- | ---------------------------------------------------------------------------------- | ------------------------------------------------------------------------ |
| `gui`      | Tạo bố cục, nhận sự kiện, kiểm tra định dạng nhập, gọi service và hiển thị kết quả | `LapHoaDonPanel`, `LuuTruHotelPanel`                                     |
| `service`  | Kiểm tra phiên/quyền, validation nghiệp vụ, điều phối DAO và transaction           | `BanHangService`, `SpaService`, `LuuTruService`                          |
| `dao`      | Định nghĩa hợp đồng dữ liệu, viết SQL tham số hóa và ánh xạ kết quả                | `HoaDonDAO`, `HoaDonDAOImpl`                                             |
| `database` | Đọc cấu hình kết nối, mở JDBC, thực thi SQL và quản lý giao dịch                   | `CauHinhCSDL`, `KetNoiCSDL`, `ThaoTacSQL`, `QuanLyGiaoDich`              |
| `model`    | Đối tượng nghiệp vụ, quan hệ đối tượng, enum và tính toán/validation của đối tượng | `HoaDon`, `ChiTietHoaDon`, `ThuCung`, `TrangThaiPhongHotel`              |
| `dto`      | Truyền dữ liệu cho màn hình, báo cáo và service                                    | `PhienDangNhap`, `ChiTietBienLai`, `ChiTietBaoCao`, `HotelDTO`, `SpaDTO` |
| `util`     | Khởi tạo hạ tầng và tiện ích định dạng, xuất Excel, ảnh, QR, nhận mã quét          | `KhoiTaoUngDung`, `DinhDang`, `GhiExcel`, `BarcodeUsbServer`             |

GUI gọi service; service sử dụng DAO và hạ tầng giao dịch. DAO không gọi ngược GUI/service; model và DTO không phụ thuộc các tầng xử lý. Các ranh giới này được kiểm tra trong [KienTrucPhanTangTest](src/test/java/com/petstation/architecture/KienTrucPhanTangTest.java).

`GioHang` là trường hợp cần phân biệt: dù nằm trong `dto`, lớp này chứa trạng thái đơn hàng, tính tiền và hợp đồng `ChinhSach`, không chỉ chứa dữ liệu. `GioHangService` cung cấp chính sách kết nối giỏ hàng với nghiệp vụ bán hàng.

## 2. Cấu trúc thư mục

Cây sau liệt kê các phần chính của repository và vị trí cấu hình cục bộ. Thư mục `config/` do người dùng tạo khi chọn cách cấu hình bằng file. Các phân hệ cụ thể được trình bày ở mục 3.

```text
PTUD_Nhom03_QuanLyCuaHangThuCung/
├── pom.xml
├── mvnw / mvnw.cmd
├── .mvn/wrapper/
├── .github/workflows/verify.yml
├── config/                         # Tạo cục bộ khi dùng config/db.properties
├── database/
│   ├── 001_schema.sql              # Cài mới và nâng cấp cấu trúc
│   └── 002_sample_data.sql         # Nạp dữ liệu mẫu khi database trống
├── scripts/
│   ├── check-environment.ps1
│   ├── setup-database.ps1
│   ├── format-java.ps1
│   └── run-java.ps1
├── docs/                           # Truy vết, quy ước, rà soát, kịch bản kiểm thử
└── src/
    ├── main/
    │   ├── java/com/petstation/
    │   │   ├── App.java
    │   │   ├── database/
    │   │   ├── dto/
    │   │   ├── model/              # Chia theo nghiệp vụ; enum dùng chung ở chung/
    │   │   ├── service/            # Chia theo phân hệ
    │   │   ├── dao/
    │   │   │   ├── banhang/
    │   │   │   │   ├── HoaDonDAO.java
    │   │   │   │   └── impl/HoaDonDAOImpl.java
    │   │   │   ├── thongke/
    │   │   │   │   ├── ThongKeDAO.java
    │   │   │   │   └── impl/
    │   │   │   │       ├── ThongKeDAOImpl.java
    │   │   │   │       └── ChiTietThongKeSQL.java
    │   │   │   └── ...             # Các phân hệ còn lại có interface và impl/
    │   │   ├── gui/
    │   │   │   ├── chung/
    │   │   │   │   ├── thanhphan/  # Bảng, biểu đồ, trường nhập, chọn ngày...
    │   │   │   │   └── trogiup/    # Hướng dẫn theo màn hình
    │   │   │   └── ...             # Panel/Dialog theo phân hệ
    │   │   └── util/
    │   └── resources/
    │       ├── db.properties.example
    │       ├── images/
    │       └── logback.xml
    └── test/java/com/petstation/
        ├── architecture/
        ├── dao/
        ├── database/
        ├── dto/
        ├── gui/
        ├── integration/
        ├── model/
        ├── service/
        ├── support/
        └── util/
```

DAO được đặt tại `dao/<phan-he>` và implementation tại `dao/<phan-he>/impl`. Các thành phần Swing dùng chung nằm trong `gui/chung` và `gui/chung/thanhphan`.

## 3. Tổ chức theo phân hệ

`gui`, `service` và `dao` sử dụng cùng các tên phân hệ dưới đây. `model` có các nhóm đối tượng nghiệp vụ tương ứng; kết quả thống kê chủ yếu được biểu diễn bằng DTO.

| Phân hệ     | Nội dung chính                                                                         |
| ----------- | -------------------------------------------------------------------------------------- |
| `banhang`   | Ca thu ngân, giỏ hàng, hóa đơn, thanh toán, đơn treo, đổi phụ kiện và biên lai         |
| `khachhang` | Khách hàng, thú cưng, hồ sơ tiêm phòng, lịch sử giao dịch, khuyến mãi, điểm và voucher |
| `spa`       | Gói/bảng giá, đặt lịch, tiếp nhận, chi tiết dịch vụ và phiếu treo Spa                  |
| `luutru`    | Phòng Hotel, giữ phòng, hợp đồng, thu cọc, nhận/trả phòng và nhật ký chăm sóc          |
| `kho`       | Sản phẩm, lô hàng, nhập kho, công nợ nhập hàng, xuất hủy và kiểm kê                    |
| `nhansu`    | Nhân viên, lịch tuần, phân ca, nghỉ phép và đổi ca                                     |
| `pheduyet`  | Đề xuất giá và các yêu cầu cần phê duyệt                                               |
| `thongke`   | Doanh thu, hàng hóa, Spa, Hotel, khách hàng, công nợ và nhân viên                      |
| `hethong`   | Đăng nhập, tài khoản, vai trò/quyền, cài đặt, nhật ký và tổng quan                     |
| `chung`     | Danh mục/nghiệp vụ dùng chung, điều hướng, quy trình và cơ chế sự kiện                 |

Ở phân hệ thống kê, [ThongKeDAOImpl](src/main/java/com/petstation/dao/thongke/impl/ThongKeDAOImpl.java) trực tiếp chứa truy vấn tổng hợp và ánh xạ kết quả. Chỉ phần truy vấn các dòng chứng từ khi mở chi tiết báo cáo được giao cho [ChiTietThongKeSQL](src/main/java/com/petstation/dao/thongke/impl/ChiTietThongKeSQL.java). Service tiếp tục sử dụng interface `ThongKeDAO`.

## 4. Khởi động, đăng nhập và điều hướng

Luồng khởi động được triển khai trong [App](src/main/java/com/petstation/App.java) và [KhoiTaoUngDung](src/main/java/com/petstation/util/KhoiTaoUngDung.java):

1. `App.main()` thiết lập xử lý lỗi, FlatLaf và giá trị mặc định của hộp thoại.
2. Luồng `petstation-startup` gọi `KhoiTaoUngDung.tao()`: nạp `CauHinhCSDL`, tạo `KetNoiCSDL`, cấu hình `ThaoTacSQL`, lắp `QuanLyGiaoDich` và các DAO cho `XacThucService`.
3. `KetNoiCSDL.xacMinh()` kiểm tra kết nối, SQL Server 2019 trở lên và phiên bản schema `20261201`.
4. `DangNhapFrame` được mở trên EDT. Thao tác xác thực chạy nền qua `TacVuNen` và gọi `XacThucService`.
5. Khi đăng nhập thành công, `PhienDangNhapService` giữ `PhienDangNhap`; giao diện chuyển sang `ChinhFrame`.

`ChinhFrame` dùng `CardLayout`, lưu các panel đã mở theo `MaManHinh` và điều hướng qua `DangKyManHinh`. Bộ đăng ký tạo màn hình, khai báo quyền tương ứng và giữ giỏ hàng dùng chung cho luồng bán hàng. `CauTrucMenu` và các thanh điều khiển nằm trong `gui/chung`.

`XacThucService` kiểm tra trạng thái tài khoản, mật khẩu BCrypt và nhân viên đang làm việc, rồi tạo phiên chứa tài khoản, nhân viên và tập quyền. Các service nghiệp vụ tiếp tục kiểm tra quyền qua `PhienDangNhapService` khi thực hiện thao tác.

## 5. Swing, tác vụ nền và sự kiện

Thành phần Swing được cập nhật trên Event Dispatch Thread (EDT). [TacVuNen](src/main/java/com/petstation/gui/chung/TacVuNen.java) bọc `SwingWorker`: công việc chạy ở `doInBackground()`, kết quả/lỗi được đưa về `done()` trên EDT. Các overload `chayCoPhien()` kiểm tra phiên và điều kiện hợp lệ trước khi áp kết quả lên màn hình.

Các lớp dùng chung gồm `CoSoPanel`, `QuanLyDanhMucPanel`, `ThanhDanhSach`, `DinhDangBang`, `MauUngDung`, `HopThoai` và các bộ soạn thảo trường nhập. Một số phần biểu mẫu đã được tách rõ trách nhiệm:

- `DauVaoDanhMuc`: tạo, đọc và cập nhật trường nhập cho `QuanLyDanhMucPanel`.
- `PhanCaDialog`: chọn nhân viên và lưu phân ca từ `LichTuanPanel`.
- `BoCucPhieuSpa`: các thành phần trình bày và bố cục co giãn của `LapPhieuSpaPanel`.

[PhatSuKien](src/main/java/com/petstation/service/chung/PhatSuKien.java) và `BoLangNgheSuKien<T>` thực hiện Observer trong cùng tiến trình. Lỗi của một listener được ghi log để các listener khác vẫn nhận thông báo. `QuanLyGiaoDich.sauKhiCommit()` hỗ trợ đăng ký tác vụ chỉ thực hiện khi giao dịch ngoài cùng thành công; lỗi thông báo sau commit được ghi log riêng.

Tiện ích `BarcodeUsbServer` chạy HTTP cục bộ tại `127.0.0.1`, mặc định cổng `8765`, để nhận mã quét qua `/api/scan`. Nó dùng mã ghép nối và gọi lại giao diện; đây là thành phần hỗ trợ bên trong ứng dụng desktop.

## 6. JDBC, giao dịch và cấu trúc dữ liệu

### Kết nối và transaction

[KetNoiCSDL](src/main/java/com/petstation/database/KetNoiCSDL.java) dùng `DriverManager.getConnection()`. Mỗi lần mở tạo kết nối JDBC trực tiếp; dự án hiện không có connection pool.

[ThaoTacSQL](src/main/java/com/petstation/database/ThaoTacSQL.java) cung cấp truy vấn, cập nhật, truyền tham số và ánh xạ kết quả. Kết nối của giao dịch hiện tại được giữ bằng `ThreadLocal<Connection>`. Các DAO tham gia cùng nghiệp vụ sử dụng lại kết nối đó; một số DAO xác thực nhận `Connection` trực tiếp từ service.

[QuanLyGiaoDich](src/main/java/com/petstation/database/QuanLyGiaoDich.java) điều phối commit/rollback. Giao dịch lồng nhau dùng savepoint trên cùng kết nối; callback sau commit chỉ được chuyển ra thực hiện khi giao dịch ngoài cùng thành công. Kết nối do hạ tầng sở hữu được đóng bằng try-with-resources.

### Schema và dữ liệu lịch sử

Ứng dụng kiểm tra schema `20261201` khi khởi động. [001_schema.sql](database/001_schema.sql) xử lý cài mới/nâng cấp, được điều phối bởi [setup-database.ps1](scripts/setup-database.ps1). Nâng cấp có sao lưu và `RESTORE VERIFYONLY` trước khi thay đổi cấu trúc. [002_sample_data.sql](database/002_sample_data.sql) nạp mẫu khi database trống và bỏ qua khi đã có dữ liệu.

| Bảng chi tiết        | Khóa chính hiện tại                |
| -------------------- | ---------------------------------- |
| `chi_tiet_hoa_don`   | `(ma_hoa_don, ma_hang_muc)`        |
| `chi_tiet_phieu_spa` | `(ma_phieu, ma_goi)`               |
| `phan_bo_lo_hoa_don` | `(ma_hoa_don, ma_hang_muc, ma_lo)` |

`hang_muc_thanh_toan` cung cấp hạng mục tham chiếu cho dòng hóa đơn: mã sản phẩm, mã gói Spa và hạng mục Hotel `HOTEL-ROOM`. Phân bổ lô gắn với đúng dòng hóa đơn và sản phẩm.

Chứng từ giữ giá đã chốt, phân bổ lô/giá vốn, điểm đã ghi nhận và lịch sử thu cọc. Đọc lại hóa đơn không dùng giá danh mục hoặc tỷ lệ tích điểm hiện tại để tính lại lịch sử.

## 7. Các luồng nghiệp vụ tiêu biểu

| Luồng      | Các lớp và bước xử lý chính                                                                                                                                                                                                                                                                       |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Thanh toán | `LapHoaDonPanel`/`ThanhToanPanel` → `GioHang`/`BanHangService` → transaction → kiểm tra quyền, ca, dữ liệu đơn và khóa chống thu trùng → DAO ghi hóa đơn/chi tiết, phân bổ lô FEFO, cập nhật điểm/voucher và liên kết chứng từ nguồn → commit → trả biên lai. Lỗi trong transaction làm rollback. |
| Spa        | `TiepNhanSpaPanel`/`LapPhieuSpaPanel` → `LapPhieuSpaService`/`SpaService` → DAO lịch hẹn, phiếu và chi tiết dịch vụ. Mỗi gói giữ số lượng/giá đã chốt; khi quyết toán, dữ liệu được đưa sang luồng hóa đơn.                                                                                       |
| Hotel      | `LuuTruHotelPanel`/`TraCuuPhongHotelPanel` → `LuuTruService` → DAO hợp đồng/phòng và hóa đơn. Luồng gồm giữ phòng, thu cọc, kiểm tra hồ sơ tiếp nhận và xác nhận sức khỏe, nhận phòng, chăm sóc, quyết toán trừ cọc và dọn phòng.                                                                 |
| Kho        | Màn nhập/xuất/kiểm kê → `NhapXuatKhoService`/`KiemKeService` → DAO chứng từ/lô. Các bước kiểm tra tồn và cập nhật liên quan được điều phối bằng transaction; yêu cầu cần duyệt đi qua phân hệ phê duyệt.                                                                                          |
| Báo cáo    | Các `ThongKe…Panel` kế thừa `BaoCaoPanel` → service thống kê/báo cáo → `ThongKeDAO` → `ThongKeDAOImpl` cho số liệu tổng hợp, `ChiTietThongKeSQL` cho dòng chi tiết → DTO → bảng/biểu đồ hoặc xuất file.                                                                                           |

Các lớp cho từng màn hình được truy vết trong [Bản đồ truy vết code](docs/BAN_DO_TRUY_VET_CODE.md).

## 8. Cấu hình, thư viện và đóng gói

[CauHinhCSDL](src/main/java/com/petstation/database/CauHinhCSDL.java) ưu tiên giá trị từ biến môi trường `PETSTATION_DB_URL`, `PETSTATION_DB_USER`, `PETSTATION_DB_PASSWORD`. `PETSTATION_DB_CONFIG` chỉ định file cấu hình; khi không chỉ định, lớp tìm lần lượt `config/db.properties`, `db.properties`, rồi `src/main/resources/db.properties` để tương thích cách chạy cũ.

File mẫu nằm tại [db.properties.example](src/main/resources/db.properties.example). Các file chứa cấu hình đăng nhập cục bộ được Git bỏ qua; Maven loại `db.properties` và `demo-access.properties` khỏi tài nguyên đóng gói.

| Thành phần     | Công nghệ được khai báo                                       |
| -------------- | ------------------------------------------------------------- |
| Ngôn ngữ/build | Java `release=17`, Maven Wrapper 3.9.11                       |
| Giao diện      | Swing, FlatLaf 3.5.4                                          |
| Database       | SQL Server 2019+, Microsoft JDBC 12.8.1.jre11                 |
| Tiện ích       | Apache POI 5.4.1, ZXing 3.5.3, jBCrypt 0.4                    |
| Log            | SLF4J, Logback; cấu hình tại `src/main/resources/logback.xml` |
| Kiểm thử       | JUnit 5, AssertJ, Mockito                                     |

Dependency và plugin nằm trong [pom.xml](pom.xml). Maven Shade tạo `target/petstation.jar` với entry point `com.petstation.App` và các dependency cần chạy. Hướng dẫn cấu hình/xác thực SQL và mở ứng dụng nằm trong [SETUP.md](SETUP.md).

## 9. Kiểm thử và giới hạn kiến trúc

Test đơn vị/giao diện đặt theo package của phân hệ; `support` chứa phiên, dữ liệu mẫu và tiện ích dùng chung. `database/KetNoiGiaLap` hỗ trợ test service cần truy cập kết nối theo package. `architecture` kiểm tra ranh giới phụ thuộc, quy ước source và liên kết tài liệu.

`integration` chứa các bộ SQL về bán hàng, Spa, Hotel, khóa ghép, tích điểm, báo cáo, dữ liệu mẫu và hai loại phiếu treo. Các tình huống nghiệp vụ chạy trong fixture rollback. Bộ SQL kiểm tra tên database dành riêng cho kiểm thử trước khi thao tác.

```powershell
# Build và chạy test; các bộ SQL chỉ chạy khi bật cấu hình tương ứng
.\mvnw.cmd -B -ntp verify

# Chuẩn bị database riêng và bật đủ các bộ SQL
powershell -ExecutionPolicy Bypass -File scripts/setup-database.ps1 -Database PetStationIntegrationTest_CompositeKeys -RunTests
```

[Workflow CI](.github/workflows/verify.yml) khai báo ma trận Windows/Linux, JDK 17/21, kiểm tra format và Maven verify. Workflow hiện không cấu hình SQL Server để chạy các bộ tích hợp. Kết quả thực chạy, kịch bản kiểm thử và giới hạn thiết bị/UI được ghi tại [Rà soát mã nguồn](docs/RA_SOAT_MA_NGUON.md) và [Kiểm thử và yêu cầu](docs/KIEM_THU_VA_YEU_CAU.md).

Các giới hạn cần giữ rõ khi phát triển:

- Constructor nhận DAO giúp kiểm thử và thay dependency, nhưng nhiều service vẫn có constructor mặc định hoặc `macDinh()`; việc khởi tạo chưa tập trung hoàn toàn tại một nơi.
- Adapter danh mục/bảng động còn dùng `Object[]`; nhiều kết quả nghiệp vụ đã có DTO nhưng chưa thể coi toàn bộ API đều có kiểu riêng.
- Một số panel vẫn lớn dù đã tách phần biểu mẫu và helper. Cần xem trách nhiệm và luồng sự kiện khi mở rộng chúng.
- Observer và callback sau commit chỉ tồn tại trong tiến trình; chưa có hàng đợi bền vững để bảo đảm phát lại thông báo khi ứng dụng dừng.
- Test tự động không thay thế thao tác thủ công toàn bộ giao diện, thiết bị in/quét thật hoặc đo tải nhiều máy đồng thời.
