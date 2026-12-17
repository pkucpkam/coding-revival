# Hướng Dẫn Setup `src base` Theo Kiến Trúc e-BAF Công Ty (`FS`)

**Tài liệu liên quan:** [plan.md](./plan.md) · [roadmap.md](./roadmap.md)  
**Ngày lập:** 2026-12-18  
**Phạm vi:** Hướng dẫn dựng khung mã nguồn nền (`src base`) trong `fashion-project/source/` (hoặc repo riêng `ebaf-practice-repo`) theo đúng xương sống kỹ thuật mô tả trong [plan.md](./plan.md): tách lớp `UCBean` / `DBModule` / `.sql` / `BatchBean` / `JSP-JS`, chạy trên DB2 mode và tuân thủ strict transaction audit.

> **Ghi chú minh bạch:** Hai tài liệu tham chiếu `eBAF-Standalone-Repo-Design.md` và `GuildQuest` hiện **chưa có trong workspace này**. Do đó, các tên lớp/quy ước (`UCBean`, `DBModule`, `BatchBean`, `UserObject`, `SerialNumber`, `CountManager`, `ErrorLog`, `MiniAssert`, `H2Db2Executor`, `InMemoryDbEngine`, `ds`, naming `FSK0_0100` / `*_mod` / `SQL_*`) được bám sát theo [plan.md](./plan.md), còn cấu trúc Maven/IDE và chi tiết khung lớp nền được đề xuất theo chuẩn Java Servlet/JSP tương ứng (khi đối chiếu với repo thật ở công ty, chỉ cần đổi tên package lõi hoặc thư mục web nếu công ty dùng Eclipse `WebContent/`).

---

## 1. Mô Hình Phân Tầng Kiểu Công Ty

```mermaid
flowchart LR
    UI["JSP / HTML / JS tách lớp<br/>(FSD50210.jsp, FSO10100.js, preview.html)"] --> UC["UCBean Controller<br/>(FSK0_0100, FSO1_0100, ...)"]
    UC -->|"1. Mở/đóng/rollback Tx qua ds"| MOD["DBModule DAO<br/>(FSK0_0100_mod, FSO1_0100_mod, ...)"]
    MOD -->|"2. Nạp SQL theo key & bind :PARAM"| SQL["File .sql tách ngoài Java<br/>(WITH UR, DB2 syntax)"]
    SQL --> ENG["SqlEngine<br/>(H2Db2Executor MODE=DB2 / InMemoryDbEngine)"]
    UC -->|"3. Sau endTransaction()"| SE["Side-effect<br/>(Mail, Audit Log)"]
    SH["Shell Wrapper (.sh)"] --> BAT["BatchBean<br/>(HoldReleaseBatch, PaymentReconcileBatch, FSB6_B100)"]
    BAT --> MOD
    BAT --> CM["CountManager & ErrorLog"]
```

### Quy tắc ranh giới trách nhiệm giữa các lớp
1. **JSP / JS:** Chỉ hiển thị, gọi API và xử lý giao diện. Không giữ business rule cứng (như `if (seq === '300')`), không tự tính tiền/quyền thay server.
2. **`UCBean` (Controller):** Đọc request, lấy `UserObject` từ phiên đăng nhập (không tin `role`, `shopId`, `deptScope`, `price`, `totalAmt` từ client), quyết định ranh giới transaction (`beginTransaction` / `endTransaction` / `rollback`), gọi một hoặc nhiều `DBModule`, chạy side-effect **sau** `endTransaction()`, trả JSON `camelCase` hoặc forward JSP.
3. **`DBModule` (`*_mod`):** Chỉ thực thi truy vấn/cập nhật DB thông qua `ds` được truyền từ `UCBean` xuống. **Không tự mở hoặc commit transaction bên trong module** để tránh lỗi lồng transaction (Kata #2). Không nuốt exception.
4. **File `.sql`:** Tách câu SQL khỏi code Java, đặt key chuẩn `...<Module>.SQL_xxx`, mọi câu `SELECT` kết thúc bằng `WITH UR`, cấm `NULLIF(':PARAM','')` trong `INSERT`/`UPDATE`.
5. **`BatchBean`:** Dùng cho tác vụ chạy nền/cuối ngày/cuối tháng; nhận tham số `args[]` (`DELTA`/`FULL`, `WORK_YM`), thống kê qua `CountManager`, log lỗi qua `ErrorLog`, luôn gọi `printExitCode(getExitCode())` trong khối `finally`.

---

## 2. Cấu Trúc Thư Mục `src base` Đề Xuất

Đặt tại `fashion-project/source/` (hoặc root của `ebaf-practice-repo`):

```text
source/
├── pom.xml
├── scripts/
│   └── batch/
│       ├── run_hold_release.sh
│       ├── run_payment_reconcile.sh
│       └── run_settlement.sh
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/practice/
│   │   │       ├── ebaf/                         # Khung nền giả lập framework công ty
│   │   │       │   ├── auth/
│   │   │       │   │   └── UserObject.java       # Thông tin user, empNo, roles, shopIds, region
│   │   │       │   ├── batch/
│   │   │       │   │   ├── BatchBean.java        # Vòng đời batch, ExitCode, printExitCode()
│   │   │       │   │   ├── CountManager.java     # Đếm read / success / error
│   │   │       │   │   └── ErrorLog.java         # Ghi log lỗi theo bản ghi/lô
│   │   │       │   ├── bean/
│   │   │       │   │   └── UCBean.java           # Lớp cha cho các controller FSK0_0100...
│   │   │       │   ├── db/
│   │   │       │   │   ├── DBModule.java         # Lớp cha cho các *_mod
│   │   │       │   │   ├── DataSourceHandle.java # Đối tượng ds quản lý Tx & SQL execution
│   │   │       │   │   ├── SqlEngine.java        # Interface thực thi SQL
│   │   │       │   │   ├── H2Db2Executor.java    # Engine DB2 mode trên H2 (khuyến nghị)
│   │   │       │   │   ├── InMemoryDbEngine.java # (Tùy chọn) Engine tự viết nếu cần luyện thêm
│   │   │       │   │   ├── SqlLoader.java        # Nạp & validate .sql theo key Module.SQL_xxx
│   │   │       │   │   └── TxAuditGuard.java     # Strict audit: cấm SELECT thuần mở Tx
│   │   │       │   ├── test/
│   │   │       │   │   └── MiniAssert.java       # Bộ assert cho AC và FSB6_B100Check
│   │   │       │   └── util/
│   │   │       │       └── SerialNumber.java     # Sinh mã atomic yyyyMMdd_xxx
│   │   │       └── fs/                           # Nghiệp vụ sàn thời trang (chia theo 7 prefix)
│   │   │           ├── common/
│   │   │           │   └── FSUtil.java           # BigDecimal, Date strict, JSON camelCase, magic bytes
│   │   │           ├── fsk0/                     # Chặng 1: FSK0_0100.java, FSK0_0100_mod.java
│   │   │           ├── fso1/                     # Chặng 2: FSO1_0100.java, FSO1_0100_mod.java
│   │   │           ├── fsf2/                     # Chặng 3: FSF2_0100_mod.java
│   │   │           ├── fss3/                     # Chặng 4: FSS3_0100.java, FSS3_0200.java, FSS3_mod.java
│   │   │           ├── fsr4/                     # Chặng 5: FSR4_0900.java, FSR4_0400.java, FSR4_mod.java
│   │   │           ├── fsd5/                     # Chặng 6: FSD5_0200.java, FSD5_0200_mod.java
│   │   │           ├── fsb6/                     # Chặng 7: HoldReleaseBatch, PaymentReconcileBatch, FSB6_B100, FSB6_B100Check
│   │   │           └── bonus/                    # Bonus: Size PDF & Tìm kiếm TF-IDF/BM25
│   │   ├── resources/
│   │   │   ├── db/
│   │   │   │   ├── schema.sql                    # DDL 24 bảng FS_* (không FK)
│   │   │   │   └── seed.sql                      # Dữ liệu mẫu roles, S0099, nhân viên, vùng
│   │   │   └── sql/                              # Tách SQL theo chặng/module
│   │   │       ├── fsk0/                         # Các file SQL_*.sql của FSK0_0100_mod
│   │   │       ├── fso1/
│   │   │       ├── fsf2/
│   │   │       ├── fss3/
│   │   │       ├── fsr4/
│   │   │       ├── fsd5/
│   │   │       └── fsb6/
│   │   └── webapp/                               # (Hoặc WebContent/ nếu dùng Eclipse cũ)
│   │       ├── WEB-INF/
│   │       │   └── web.xml
│   │       ├── css/
│   │       ├── js/
│   │       │   ├── FSO10100.js
│   │       │   ├── FSFlowControl.js
│   │       │   ├── FSS30100.js
│   │       │   └── fsd5/
│   │       │       ├── mock_data.js
│   │       │       ├── data_service.js
│   │       │       └── dashboard.js
│   │       ├── jsp/
│   │       │   └── fsd5/
│   │       │       ├── FSD50210.jsp
│   │       │       └── FSD50220.jsp
│   │       └── preview/
│   │           └── preview.html                  # Chạy tĩnh không cần server (Chặng 6)
│   └── test/
│       └── java/
│           └── com/practice/fs/                  # Test theo chặng + smoke test base + test đồng thời
└── README.md
```

### Bảng đối chiếu nhanh nếu công ty dùng Eclipse Dynamic Web cũ

| Thành phần | Trong cấu trúc Maven trên | Trong dự án Eclipse / legacy công ty |
|---|---|---|
| Mã nguồn Java | `src/main/java/` | `src/` hoặc `JavaSource/` |
| File `.sql` | `src/main/resources/sql/<prefix>/` | Đặt cùng package với `*_mod.java` hoặc `config/sql/` |
| Web / JSP / JS | `src/main/webapp/` | `WebContent/` |
| Thư viện `.jar` | Khai báo qua `pom.xml` | `WebContent/WEB-INF/lib/*.jar` |

> **Mẹo giống công ty khi dùng Maven:** Nếu muốn đặt file `.sql` **nằm ngay cạnh** `*_mod.java` (ví dụ `src/main/java/com/practice/fs/fsk0/SQL_xxx.sql`) thay vì tách sang `src/main/resources/`, chỉ cần thêm `<resource><directory>src/main/java</directory><includes><include>**/*.sql</include></includes></resource>` vào `<build><resources>` trong `pom.xml`.

---

## 3. Đặc Tả Hợp Đồng Các Lớp Nền Cần Tạo Trước (Chưa Chứa Nghiệp Vụ)

### 3.1. `DataSourceHandle` (`ds`) & `TxAuditGuard` (Trái tim Transaction)
Cần thiết kế sẵn 5 năng lực cốt lõi để mọi chặng đều bám luật cứng:
1. **Quản lý vòng đời Tx rõ ràng:** `beginTransaction()`, `endTransaction()`, `rollback()`, kèm trạng thái `inTransaction` gắn theo connection/thread.
2. **Strict Transaction Audit:**
   - Mọi truy vấn đọc (`selectList`, `selectOne`) khi không nằm trong transaction ghi phải chạy ở chế độ đọc không mở Tx.
   - Nếu chế độ strict audit phát hiện hàm chỉ đọc mở `beginTransaction()`, hoặc một hàm ghi kết thúc mà chưa `endTransaction()` / `rollback()` → ném ngay `IllegalStateException` để bắt lỗi sớm từ Chặng 1 (`AC1.3`).
3. **API ghi trả về số dòng bị ảnh hưởng:** `executeUpdate(sqlKey, params)` phải trả `int` (`affectedRows`) để Chặng 2 kiểm tra trừ tồn kho nguyên tử (`STOCK_QTY - RESERVED_QTY >= ?`).
4. **Cấm nuốt lỗi:** Mọi `SQLException` phải được bọc thành unchecked/checked exception có giữ nguyên `cause` (`throw new DataAccessException(..., e)`).
5. **Side-effect Hook (tùy chọn):** Có thể hỗ trợ đăng ký `afterCommit` hoặc bắt buộc `UCBean` tự gọi mail/log sau dòng `ds.endTransaction()`.

### 3.2. `SqlLoader` & Bộ Kiểm Tra Cú Pháp DB2
Khi nạp câu SQL theo key (ví dụ `com.practice.fs.fsk0.FSK0_0100_mod.SQL_QUERY_DETAIL` hoặc `FSK0_0100_mod.SQL_xxx`):
1. **Đọc từ classpath:** Nạp nội dung `.sql`, chuẩn hóa khoảng trắng/comment.
2. **Validator bắt lỗi ngay lúc load/chạy:**
   - Nếu câu lệnh bắt đầu bằng `SELECT` (hoặc `WITH ... SELECT`) mà không kết thúc bằng `WITH UR` → ném lỗi cấu hình ngay lập tức.
   - Nếu câu `INSERT`/`UPDATE` chứa chuỗi `NULLIF(':PARAM','')` → chặn ngay để chống lặp lại bẫy `SQLCODE=-302` (Kata #1).
3. **Bind tham số `:PARAM`:** Chuyển `:PARAM` thành `?` của `PreparedStatement` theo đúng thứ tự xuất hiện để chạy an toàn trên JDBC (`H2Db2Executor`), không nối chuỗi thô tránh SQL Injection.
4. **Hỗ trợ SQL động (Chặng 1):** Cho phép các block điều kiện tùy chọn (chỉ chèn cụm `AND ...` khi tham số khác null/rỗng), sao cho bỏ trống `priceTo` thì cụm điều kiện biến mất hoàn toàn (`AC1.4`).

### 3.3. `H2Db2Executor` vs `InMemoryDbEngine`
- **Khuyến nghị dùng `H2Db2Executor` ngay từ đầu** với chuỗi kết nối:
  `jdbc:h2:mem:fsdb;MODE=DB2;DB_CLOSE_DELAY=-1`
- Lý do: H2 ở chế độ `MODE=DB2` hỗ trợ sẵn `WITH UR`, `VALUE(col, default)`, biểu thức số học `UPDATE ... SET RESERVED_QTY = RESERVED_QTY + ?`, row lock khi test 50 thread ở Chặng 2, CTE `WITH` ở Chặng 5, và `GROUP BY` + `COUNT(DISTINCT ...)` ở Chặng 6.
- Nếu chọn `InMemoryDbEngine` để tự rèn cấu trúc dữ liệu, phải bổ sung đủ 3 phần nêu ở Phần VII của [plan.md](./plan.md) trước khi sang Chặng 2, 5, 6.

### 3.4. `UCBean` & `DBModule`
- **`UCBean`:** Lớp cơ sở cho Controller web/API (`FSK0_0100`, `FSO1_0100`, ...).
  - Cung cấp helper lấy `UserObject` hiện tại từ session/request context (mô phỏng đăng nhập trong test hoặc servlet session khi chạy Tomcat).
  - Cung cấp template xử lý chuẩn: đọc không mở tx; ghi nhiều bước bọc `try { ds.beginTransaction(); ... ds.endTransaction(); } catch (Exception e) { ds.rollback(); throw ...; }`.
- **`DBModule`:** Lớp cơ sở cho `*_mod`.
  - Mọi method thao tác DB nhận `DataSourceHandle ds` từ `UCBean` truyền vào.
  - Có helper dựng SQL key theo tên lớp module hiện tại (`getSqlKey("SQL_xxx")`).

### 3.5. `UserObject`
- Chứa tối thiểu: `empNo`, `empName`, `email`, `roles` (hoặc truy vấn từ `FS_USER_ROLE`), `shopIds`, `subRegion`, `mainRegion`.
- Quy ước bất di bất dịch: `UCBean` và `DBModule` chỉ lấy thông tin danh tính/phạm vi quyền từ `UserObject` phía server, bỏ qua mọi field giả mạo từ client.

### 3.6. `SerialNumber`
- Sinh mã theo định dạng `yyyyMMdd_xxx` (ví dụ `20261218_001`).
- Phải **thread-safe** (dùng `AtomicInteger` kết hợp khóa theo ngày `yyyyMMdd` hoặc sequence DB), tuyệt đối **không** dùng `SELECT COUNT(*) + 1` (để pass `AC1.1`: 2 thread tạo sản phẩm cùng lúc không trùng mã).

### 3.7. `BatchBean`, `CountManager`, `ErrorLog` & `.sh` Wrapper
- **`BatchBean`:**
  - Chứa `execute(String[] args)` gọi `runBatch(args)` bên trong khối `try / catch / finally`.
  - Lưu `exitCode` (`0` mặc định, `-1` khi có lỗi).
  - Khối `finally` luôn gọi `printExitCode(getExitCode())`.
- **`CountManager`:** Đếm các bộ chỉ số (`readCount`, `successCount`, `skipCount`, `errorCount`) và in tổng kết khi kết thúc batch.
- **`ErrorLog`:** Ghi lỗi theo từng `orderNo` / bản ghi kèm thông điệp & timestamp để `HoldReleaseBatch` và `PaymentReconcileBatch` không chết giữa chừng khi 1 dòng dữ liệu lệch.
- **Script `.sh` trong `scripts/batch/`:** Chạy `java -cp ... com.practice.fs.fsb6.<BatchClass> "$@"` và trả exit code `$?` ra shell.

### 3.8. `FSUtil` & `MiniAssert`
- **`FSUtil`:**
  - Tiền tệ: helper `BigDecimal` (scale 2, rounding `HALF_UP`, cấm `double`).
  - Ngày tháng: parse chuỗi ngày qua `SimpleDateFormat` với `setLenient(false)` và kiểm tra khoảng ngày (tối đa 12 tháng cho Chặng 6) bằng `Calendar`.
  - JSON: chuẩn hóa key `camelCase`, không trả trùng dữ liệu.
  - File/Security: đọc **magic bytes** (JPEG `FF D8 FF`, PNG `89 50 4E 47`, PDF `%PDF-`).
- **`MiniAssert`:**
  - Các hàm cơ bản: `assertEquals`, `assertTrue`, `assertFalse`, `assertNotNull`, `assertThrows`.
  - Dùng cho toàn bộ bài test `AC` và công cụ đối chiếu `FSB6_B100Check` (`OLD vs NEW`).

---

## 4. Cấu Hình `pom.xml` & Môi Trường Chạy

Tham khảo cấu hình Java/Servlet đang dùng trong workspace ([practice/03/pom.xml](../../practice/03/pom.xml) dùng Maven + `war` + `javax.servlet-api:4.0.1`), đề xuất khai báo cho `source/pom.xml`:

1. **Packaging & Compiler:**
   - `<packaging>war</packaging>` để deploy được trên Tomcat (Servlet 4.0) và chạy test trực tiếp bằng `main` / JUnit trong IntelliJ.
   - **Lưu ý Java version:** Trong `plan.md`, Chặng Bonus ghi chú *Pure Java 7*. Nếu máy đang cài JDK 17, bạn có thể để compiler ở mức tương thích (`1.8` hoặc `17` tùy JDK cài sẵn) nhưng **tự giữ kỷ luật viết code kiểu Java 7** (không dùng lambda, Stream API, `var`) ở các package `com.practice.fs.*` để sát môi trường công ty nhất.
2. **Dependencies tối thiểu theo từng chặng:**
   - **Nền & Web (từ Chặng 1):** `javax.servlet:javax.servlet-api:4.0.1` (`provided`), `javax.servlet:jstl:1.2` (nếu dùng tag JSTL trong JSP).
   - **DB Engine (từ Chặng 0):** `com.h2database:h2` (chạy `MODE=DB2`).
   - **JSON (từ Chặng 1):** `com.fasterxml.jackson.core:jackson-databind` (hoặc helper nhẹ tự viết nếu muốn hạn chế thư viện ngoài).
   - **Excel `.xlsx` (cho Chặng 6):** `org.apache.poi:poi-ooxml`.
   - **Mail (cho Chặng 4):** Có thể tạo interface `MailSender` giả lập trong `ebaf/` (ghi log/lưu danh sách mail đã gửi trong bộ nhớ để `AC4.4`, `AC4.5` test được dễ dàng mà không cần SMTP server thật).
   - **Test (tùy chọn bổ sung ngoài `MiniAssert`):** `junit:junit:4.13.2` (`test`) nếu muốn chạy test hàng loạt từ Maven `mvn test`.

---

## 5. Quy Trình 6 Bước Dựng `src base` Lần Đầu

Thực hiện đúng thứ tự sau trước khi bước vào Chặng 1:

1. **Bước 1 — Tạo khung thư mục & `pom.xml`:**
   - Tạo cây thư mục ở Mục 2 trong `fashion-project/source/`, khai báo `pom.xml` và mở/import thành Maven project trong IntelliJ IDEA.
2. **Bước 2 — Cài đặt các lớp nền `com.practice.ebaf.*` và `FSUtil`:**
   - Hoàn thiện `UCBean`, `DBModule`, `DataSourceHandle`, `TxAuditGuard`, `SqlLoader`, `H2Db2Executor`, `UserObject`, `SerialNumber`, `BatchBean`, `CountManager`, `ErrorLog`, `MiniAssert`, `FSUtil`.
3. **Bước 3 — Tạo `schema.sql` cho 24 bảng `FS_*`:**
   - Chép đủ danh sách cột ở Phần III của [plan.md](./plan.md), chọn kiểu dữ liệu DB2 tương thích H2 (`VARCHAR`, `DECIMAL(15,2)`, `INT`, `TIMESTAMP`, `DATE`), **không đặt Foreign Key**.
4. **Bước 4 — Tạo `seed.sql` cho dữ liệu mẫu & bẫy nghiệp vụ:**
   - Nạp đủ 7 `ROLE_TYPE`, shop thường (`'00100'`) và shop `S0099` (`'00200'`), nhân viên `STATUS < 50` và `STATUS >= 50`, user kiêm `SEL_1` shop A + `BUY_1` shop B, và các bản ghi `FS_SHOP_HISTORY` có mốc đổi vùng.
5. **Bước 5 — Viết & chạy `BaseSmokeCheck` (Kiểm tra khung nền bằng `MiniAssert`):**
   - Kiểm tra 5 điều kiện cổng trước khi code nghiệp vụ:
     1. Khởi tạo `H2Db2Executor`, chạy `schema.sql` + `seed.sql` không lỗi.
     2. Câu `SELECT` thiếu `WITH UR` hoặc `INSERT` chứa `NULLIF(':PARAM','')` bị `SqlLoader` từ chối ngay.
     3. Gọi đọc dữ liệu khi cố tình mở `beginTransaction()` bị `TxAuditGuard` báo lỗi ngay.
     4. Gọi `SerialNumber` từ 10 thread song song trả về 10 mã `yyyyMMdd_xxx` khác nhau.
     5. Chạy 1 `BatchBean` thử nghiệm in được `ExitCode` từ khối `finally`.
6. **Bước 6 — Cấu hình Web & `.gitignore`:**
   - Tạo `WEB-INF/web.xml` (encoding UTF-8, servlet mapping cho các `UCBean`), kiểm tra mở thử `preview/preview.html` trên trình duyệt, và đảm bảo `.gitignore` bỏ qua `target/`, `*.log`, thư mục lưu ảnh/PDF upload tạm.
