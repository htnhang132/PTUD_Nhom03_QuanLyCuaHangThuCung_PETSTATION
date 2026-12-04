# Cài đặt và chạy Pet Station

## 1. Phiên bản cần dùng

| Thành phần | Yêu cầu |
| --- | --- |
| Java | JDK 17 trở lên; nên thống nhất JDK 17 trong nhóm |
| Maven | Wrapper có sẵn trong repo, cố định 3.9.11 |
| Database | SQL Server 2019 trở lên, Express hoặc Developer đều được |
| Công cụ SQL | SSMS để chạy thủ công, hoặc `sqlcmd` để dùng script |
| IDE | VS Code có Extension Pack for Java; IntelliJ hỗ trợ Maven; Eclipse có m2e |

Mã được biên dịch với `release=17`, không bật preview. Maven kiểm tra phiên bản Java trước khi build. Driver SQL Server được Maven tải theo `pom.xml`; không thêm driver thủ công vào IDE. Microsoft ghi nhận driver 12.8 hỗ trợ JDK 17/21 trong [release notes](https://learn.microsoft.com/en-us/sql/connect/jdbc/release-notes-for-the-jdbc-driver?view=sql-server-ver17).

Đợt kiểm tra hiện tại chạy trên Windows, JDK 17 và SQL Server 2022. CI được cấu hình kiểm tra Windows/Linux với JDK 17/21; cần xem kết quả trên GitHub sau khi push, không coi cấu hình CI là bằng chứng mọi môi trường đã chạy thành công.

## 2. Kiểm tra Java và Maven

Clone toàn bộ repository và mở thư mục chứa `pom.xml`. Trong PowerShell:

```powershell
java -version
./mvnw.cmd -v
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-environment.ps1
```

`JAVA_HOME` phải trỏ đến thư mục **JDK**, không phải thư mục `bin`. Nếu sửa biến môi trường, mở terminal/IDE mới. JDK của Maven trong IDE phải cùng phiên bản với project SDK. Lần đầu Wrapper cần mạng để tải Maven và dependency. Với proxy của trường, cấu hình Maven trong `~/.m2/settings.xml`, không ghi mật khẩu proxy vào repository.

Linux/macOS dùng `bash ./mvnw` thay cho `./mvnw.cmd`; các script `.ps1` hỗ trợ Windows. Trên máy khác, có thể chạy hai SQL thủ công trong công cụ quản trị tương ứng và dùng Maven Wrapper trực tiếp.

## 3. Chuẩn bị SQL Server

Chạy dịch vụ SQL Server. Trong SQL Server Configuration Manager, bật TCP/IP, đặt hoặc kiểm tra cổng TCP, rồi khởi động lại dịch vụ nếu đổi cấu hình. Ví dụ này dùng `localhost,1433` cho sqlcmd và `localhost:1433` trong JDBC. Không mặc định mọi SQL Express đều dùng cổng 1433; named instance có thể dùng cổng động.

Phiên bản SSMS không phải phiên bản máy chủ. Kiểm tra bằng:

```sql
SELECT SERVERPROPERTY('ProductVersion'), SERVERPROPERTY('Edition');
```

### Cách A — Script Windows

Với Windows Authentication có quyền tạo database:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup-database.ps1 -Server 'localhost,1433'
```

Với SQL Authentication, dùng login do người quản trị máy cung cấp. Mật khẩu truyền qua biến môi trường, không đưa vào tham số lệnh:

```powershell
$env:SQLCMDPASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'SQL password' -AsSecureString)).Password
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup-database.ps1 -Server 'localhost,1433' -SqlUser 'your_sql_login'
Remove-Item Env:SQLCMDPASSWORD
```

Script tạo `PetStationDemo1` nếu chưa có, rồi chạy hai file SQL. Nếu database đã đúng bản hiện tại, lệnh không nạp lại mẫu. Database cũ cần nâng cấp theo mục dưới. Script không tạo SQL login hoặc tự đổi mật khẩu SQL Server.

### Nâng cấp database hiện có, giữ dữ liệu

Schema hiện tại là **20261201**. Hỗ trợ nâng cấp từ 20261106 và 20261124:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup-database.ps1 -Server 'localhost,1433' -Database PetStationDemo1
```

Đóng ứng dụng trước khi nâng cấp. Script sao lưu `COPY_ONLY,CHECKSUM`, kiểm chứng `RESTORE VERIFYONLY` rồi chạy migration trong transaction. SQL Authentication dùng thêm `-SqlUser` và `SQLCMDPASSWORD` như lệnh setup. Phần nâng cấp nằm trong `001_schema.sql`; không cần file migration/script khác. Đường dẫn backup được in trong kết quả SQL và được script lưu ở `target/database-setup/`; file `.bak` nằm trong thư mục backup của SQL Server. Chạy lại giữ dữ liệu nghiệp vụ.

`doi_chieu_du_lieu` lưu các dòng lịch sử thiếu phân bổ lô xác thực. Không tự suy ra phân bổ nhiều lô từ cột `ma_lo` cũ. Hủy/đổi trả các dòng này bị chặn đến khi người quản trị đối chiếu chứng từ. Spa nhiều dịch vụ cũ giữ tổng tiền gốc, đánh dấu dòng tổng hợp; không chia giá theo danh mục hiện tại. Xem [báo cáo triển khai](docs/RA_SOAT_MA_NGUON.md#ket-qua-trien-khai).

Schema 20261201 có 39 bảng ứng dụng (không tính `sysdiagrams`). Hai bảng chi tiết không còn khóa tự tăng:

| Bảng | Khóa chính và nguồn tham chiếu |
| --- | --- |
| `chi_tiet_hoa_don` | `(ma_hoa_don, ma_hang_muc)` → `hoa_don`, `hang_muc_thanh_toan` |
| `chi_tiet_phieu_spa` | `(ma_phieu, ma_goi)` → `phieu_tiep_nhan_spa`, `goi_dich_vu_spa` |
| `phan_bo_lo_hoa_don` | `(ma_hoa_don, ma_hang_muc, ma_lo)` → dòng hóa đơn và lô đúng sản phẩm |

`hang_muc_thanh_toan` dùng mã có sẵn của sản phẩm/gói Spa và mã nghiệp vụ `HOTEL-ROOM` cho dịch vụ lưu trú; không tạo sản phẩm giả cho dịch vụ. Mã sản phẩm và mã gói phải khác nhau. Một hóa đơn có một dòng cho mỗi hạng mục; một phiếu Spa có một dòng cho mỗi gói. Thêm lại cùng gói tăng số lượng, giữ nguyên đơn giá đã chốt. Xóa dịch vụ theo mã gói, không theo mã tự tăng.

Migration giữ số lượng, đơn giá, giảm giá, thuế và phân bổ lô. Chỉ gộp dòng trùng khi cùng giá/tên/thuế; dữ liệu thiếu mã gói hoặc trùng khác giá bị từ chối và rollback để đối chiếu, không tự tạo mã thay thế. Không dùng `-Reset` để xử lý trường hợp này. Khóa đối chiếu phân bổ cũ được đổi sang `mã hóa đơn|mã hạng mục`.

### Cách B — SSMS

Trong SSMS, mở và Execute toàn bộ hai file theo thứ tự dưới đây, không cần bật SQLCMD Mode. Hai file tự dùng database mặc định `PetStationDemo1`, tạo mới nếu chưa có hoặc nâng cấp phiên bản được hỗ trợ nếu đã có:

1. `database/001_schema.sql`: tạo mới hoặc nâng cấp lên schema 20261201, có backup/VERIFYONLY trước khi nâng cấp, DDL trong transaction. Chạy lại bản hiện tại không tạo trùng bảng.
2. `database/002_sample_data.sql`: nạp dữ liệu mẫu, phân bổ lô, chi tiết spa và chứng từ tồn đầu kỳ khi database chưa có dữ liệu nghiệp vụ. Nếu đã có dữ liệu thì bỏ qua nạp mẫu.

Hai file có `USE [PetStationDemo1]`. Khi dùng tên database khác, dùng script PowerShell với `-Database` để thay đúng database đích; chỉ chọn database trên thanh SSMS là chưa đủ.

Hai file không xóa dữ liệu hiện có và không nạp đè bộ mẫu. Ngày nghiệp vụ mẫu tính tương đối theo ngày nạp; khóa ngoại/CHECK luôn được kiểm tra. Chỉ dùng `-Reset` khi chủ động muốn xóa và tạo lại dữ liệu demo/test. Với database không rõ phiên bản/cấu trúc, `001` dừng trước khi sửa thay vì đoán cách nâng cấp.

## 4. Cấu hình ứng dụng

```powershell
New-Item -ItemType Directory -Force config | Out-Null
Copy-Item src/main/resources/db.properties.example config/db.properties
```

Sửa `config/db.properties`:

```properties
db.url=jdbc:sqlserver://localhost:1433;databaseName=PetStationDemo1;encrypt=true;trustServerCertificate=true
db.user=your_sql_login
db.password=your_sql_password
db.loginTimeoutSeconds=10
```

Ứng dụng dùng SQL Authentication. Login cần có user trong database và quyền đọc/ghi các bảng ứng dụng; script setup cần quyền cao hơn để tạo bảng/backup/reset. Nếu dùng login đã có trên máy khác, tạo ánh xạ user và cấp quyền trong SSMS. Không cần tên login/mật khẩu giống máy người viết code.

`trustServerCertificate=true` dùng cho môi trường học/demo có chứng chỉ tự ký. Khi vận hành cần chứng chỉ tin cậy và xác minh máy chủ. Không đưa file cấu hình thật lên Git hoặc gửi kèm source/JAR.

Ưu tiên biến môi trường `PETSTATION_DB_URL`, `PETSTATION_DB_USER`, `PETSTATION_DB_PASSWORD` hơn tệp. `PETSTATION_DB_CONFIG` chỉ định tệp riêng; đường dẫn tuyệt đối giúp tránh nhầm working directory. Mã vẫn đọc `src/main/resources/db.properties` cục bộ nếu chưa có `config/db.properties`, để tương thích máy phát triển cũ. Tệp được chỉ định mà không tồn tại sẽ báo lỗi.

## 5. Build và chạy

```powershell
./mvnw.cmd -B -ntp verify
java -jar target/petstation.jar
```

Hoặc `./mvnw.cmd compile exec:java '-Dexec.mainClass=com.petstation.App'`. Không dùng lệnh mặc định `javac App.java && java App`: lệnh đó thiếu classpath/resource Maven và có thể dùng mã hóa Windows thay cho UTF-8. Trong VS Code, cấu hình Code Runner của project đã chuyển nút **Run Code** cho Java sang `scripts/run-java.ps1`; script luôn chạy Maven Wrapper từ thư mục gốc. Có thể dùng **F5 → Pet Station** qua Java extension. Nếu vẫn thấy lệnh `javac App.java`, hãy mở đúng thư mục chứa `pom.xml` rồi chạy **Developer: Reload Window** để nạp lại settings.

Đặt working directory là thư mục gốc dự án. Nếu chỉ mang JAR sang máy khác, mang theo cấu hình ngoài, ảnh người dùng thêm và dữ liệu chăm sóc; ảnh 60 sản phẩm mẫu đã nằm trong JAR.

## 6. Mở bằng IDE

| IDE | Cách mở và cấu hình |
| --- | --- |
| VS Code | Open Folder tại thư mục có pom; cài Extension Pack for Java; chọn JDK 17; đợi Java/Maven tải xong; chạy cấu hình `Pet Station` hoặc lệnh Wrapper |
| IntelliJ IDEA | Open `pom.xml` như Maven Project; chọn Project SDK 17, Maven Importer/Runner JDK 17 và Maven Wrapper; Reload Maven; chạy `com.petstation.App`, working directory là project root |
| Eclipse | File → Import → Maven → Existing Maven Projects; chọn project root; Preferences → Java → Installed JREs chọn JDK 17; Maven → Update Project; Run As → Java Application cho `App` |

Không chép `.idea`, `.classpath`, `.project` hoặc `.settings` từ máy khác; IDE tự tạo từ Maven. IntelliJ cũng khuyến nghị [import cấu hình build tool](https://www.jetbrains.com/help/idea/import-project-or-module-wizard.html). Khi đổi nhánh/đổi package, Reload Maven và build lại; kiểm tra tab cũ chưa lưu trước khi ghi đè source mới.

## 7. Reset và khôi phục

Lệnh sau **thay toàn bộ bảng/dữ liệu ứng dụng của database đích** bằng bản demo mới:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup-database.ps1 -Database PetStationDemo2 -Reset
```

Script kiểm tra tên database và bảng lạ, tạo backup `COPY_ONLY,CHECKSUM`, chạy `RESTORE VERIFYONLY`, rồi mới xóa bảng ứng dụng và chạy hai SQL. Backup nằm tại thư mục backup của SQL Server; đường dẫn được ghi trong `target/database-backups/`. Nếu sao lưu hoặc kiểm chứng lỗi, reset không bắt đầu. Nếu lỗi sau bước xóa, dùng backup đã xác minh để khôi phục qua SSMS trước khi thao tác tiếp. Dừng ứng dụng và ngắt các kết nối ghi trong lúc reset; không dùng script này trên database bán hàng thật.

Khôi phục: SSMS → database → Tasks → Restore → Database → Device → chọn file `.bak` được ghi trong log, kiểm tra database đích rồi thực hiện. Người quản trị cần có quyền và xử lý các kết nối đang mở. Không xóa backup trước khi đã kiểm tra dữ liệu mới.

## 8. Kiểm thử

`./mvnw.cmd verify` chạy bộ không cần SQL và bỏ qua các lớp tích hợp theo cờ môi trường. Để thiết lập database kiểm thử **riêng** và chạy đủ cả ba nhóm SQL ngay trong cùng script:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup-database.ps1 -RunTests
```

`-RunTests` mặc định dùng `PetStationIntegrationTest` và từ chối tên database bán hàng. Muốn tạo lại dữ liệu test thêm `-Reset`. Các suite SQL cũng tự kiểm tra database đích. Xem [kịch bản kiểm thử](docs/KIEM_THU_VA_YEU_CAU.md) để ghi kết quả thủ công và các giới hạn còn lại.

## 9. Lỗi thường gặp

| Lỗi | Cách kiểm tra |
| --- | --- |
| `UnsupportedClassVersionError`, không hiểu record/switch | Java chạy app hoặc Maven JDK còn dưới 17; kiểm tra `java -version`, `mvnw -v` và SDK của IDE |
| Thiếu FlatLaf/POI/SQLServerDriver | Import bằng Maven, Reload Maven hoặc dùng JAR đã package; bỏ cấu hình JAR thủ công cũ |
| Connection refused / TCP timeout | Dịch vụ SQL, TCP/IP, cổng thật, firewall; dùng đúng server của máy mới |
| Login failed / cannot open database | Phân biệt tài khoản ứng dụng với SQL login; kiểm tra SQL Authentication, mật khẩu và user trong database |
| Thiếu bảng/cột | Chưa chạy bộ SQL hiện tại hoặc cấu hình nhầm database; không trộn SQL cũ với schema mới |
| Không thấy config/ảnh | Working directory sai; đặt `PETSTATION_DB_CONFIG` tuyệt đối và mang theo ảnh ngoài JAR |
| IDE đỏ code nhưng Wrapper chạy | Project chưa import đúng Maven/JDK; reload/update Maven, bỏ file cấu hình IDE chép từ máy khác |
| Chữ tiếng Việt lỗi | Lưu source/SQL UTF-8; dùng sqlcmd `-f 65001`; không chuyển file qua ANSI |

Maven Wrapper được cung cấp theo [hướng dẫn Apache Maven](https://maven.apache.org/tools/wrapper/index.html); dependency và phiên bản build khai báo tập trung trong `pom.xml`.

## 10. Ghép điện thoại quét mã vạch qua USB

Mở **Lập hóa đơn** sau khi đăng nhập và mở ca thu ngân. Nhãn USB hiển thị mã ghép
nối 16 ký tự và cổng `8765`. Client điện thoại gửi mã EAN-13 bằng
`POST /api/scan`, nội dung plain text, kèm header `X-PetStation-Token`.
Khi dùng ADB, chuyển tiếp cổng của client/cầu nối qua USB theo hướng dẫn của
công cụ điện thoại đang dùng. Chỉ phản chiếu màn hình bằng scrcpy chưa tạo ra
client gửi barcode cho ứng dụng.

Mã được giữ **trong cùng phiên đăng nhập**, kể cả khi chuyển sang Thanh toán,
Xem hóa đơn, danh mục hoặc quay lại POS để bán đơn tiếp. Rời POS chỉ tạm ngừng
nhận mã, không đóng server. Khi đăng xuất, đổi phiên nhân viên hoặc đóng cửa
sổ chính, kết nối cũ được thu hồi. Nút **Đổi mã** tại POS thu hồi ngay mã hiện
tại; sau thao tác này cần nhập mã mới trên điện thoại.

| Phản hồi | Ý nghĩa và cách xử lý trên client |
| --- | --- |
| `GET /health` trả `200`, `ready: true` | Cùng phiên và POS sẵn sàng nhận mã. |
| `409`, `code: SCANNER_PAUSED` | Vẫn dùng mã hiện tại; quay lại POS, chờ nạp hàng hoặc đóng hộp thoại rồi quét tiếp. Không tự thêm hàng khi đang ghi thanh toán hay giữ đơn Spa/Hotel/đổi hàng. |
| `401` | Mã bị thu hồi/sai hoặc phiên đã đổi; ghép lại bằng mã đang hiển thị. |
| `403` | Nhân viên không có quyền bán hàng; không gửi tiếp bằng phiên này. |
| `POST /api/scan` trả `202` | Đã nhận để xử lý; vẫn phải kiểm tra mặt hàng và số lượng thực tế trên POS. |
| `400` | Nội dung không đúng EAN-13 hoặc quá giới hạn 64 byte. |
| `503`/timeout | Giao diện bận; kiểm tra giỏ trước khi chủ động gửi lại, không tự lặp POST. |

Transport đưa phần kiểm tra trạng thái về Swing EDT. Mã đã nhận nhưng còn chờ
không được áp dụng sau khi đổi mã ghép nối, thay bộ nhận POS, đổi khóa giỏ hàng,
đăng xuất hoặc đổi nhân viên. Dữ liệu giỏ chỉ được thêm khi POS và danh sách hàng
đã sẵn sàng; việc ghi hóa đơn, FEFO và tiền vẫn qua luồng thanh toán hiện có.

Lớp `MayQuetBarcodeService` giữ kết nối theo phiên do `PhienDangNhapService`
quản lý; `LapHoaDonPanel` đăng ký/tạm ngừng bộ nhận; `ChinhFrame.dispose` dọn
kết nối của đúng phiên sở hữu cửa sổ. API tiếp tục chỉ bind `127.0.0.1`, không
mở cổng mạng LAN và không lưu mã ghép nối vào database hay file cấu hình.

Kiểm tra thủ công: ghép một lần, bán hai đơn liên tiếp; chuyển sang màn hình
khác rồi về POS; rút/cắm USB và khôi phục chuyển tiếp cổng trong cùng phiên;
bấm Đổi mã; đăng xuất rồi vào tài khoản khác. Kiểm tra mã cũ, trạng thái trên
điện thoại và số lượng thực tế trong giỏ. Các test không có SQL trong repository
không thay thế kiểm thử điện thoại/ADB/scrcpy và máy in thực tế.
