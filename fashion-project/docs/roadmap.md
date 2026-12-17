# Roadmap Triển Khai Chức Năng Theo Thứ Tự — Dự Án e-BAF Thời Trang (`FS`)

**Tài liệu gốc:** [plan.md](./plan.md) · **Setup khung nền:** [setup-src-base.md](./setup-src-base.md)  
**Ngày lập:** 2026-12-17  
**Mục tiêu:** Chia nhỏ từng giai đoạn thành **từng chức năng cụ thể** cần code theo đúng thứ tự phụ thuộc trên `ebaf-practice-repo` (package `com.practice.fs.*`), nêu rõ đầu vào/bảng tác động/ràng buộc của mỗi chức năng và giữ nguyên tắc không chèn lời giải mẫu.

---

## 1. Sơ Đồ Thứ Tự & Phụ Thuộc Tổng Thể

```mermaid
flowchart TD
    G0["Giai đoạn 0: Hạ tầng, Schema FS_* & Seed Data"] --> G1["Giai đoạn 1: Catalog & SKU (FSK0)"]
    G1 --> G2["Giai đoạn 2: Giỏ hàng, Checkout & Thanh toán (FSO1)"]
    G2 --> G3["Giai đoạn 3: State Machine Đơn hàng (FSF2)"]
    G1 --> G4["Giai đoạn 4: Cô lập Shop, Ảnh/ZIP & Mail (FSS3)"]
    G3 --> G4
    G3 --> G5["Giai đoạn 5: Đổi trả, Hoàn tiền & Ủy quyền (FSR4)"]
    G2 --> G6["Giai đoạn 6: Dashboard & Xuất Excel (FSD5)"]
    G5 --> G6
    G2 --> G7A["Giai đoạn 7A: HoldReleaseBatch (FSB6)"]
    G2 --> G7B["Giai đoạn 7B: PaymentReconcileBatch (FSB6)"]
    G5 --> G7C["Giai đoạn 7C: Quyết toán tháng FSB6_B100"]
    G6 --> G7C
    G4 --> G8["Giai đoạn 8 (Bonus): Bảng Size PDF & Tìm kiếm BM25"]
```

> **Lưu ý chọn Engine SQL ngay từ đầu:** Nếu dùng `InMemoryDbEngine`, cần nâng cấp engine trước các chặng tương ứng:
> 1. Trước **Giai đoạn 2**: `UPDATE ... SET COL = COL + ?` và trả về **số dòng bị ảnh hưởng**.
> 2. Trước **Giai đoạn 5**: `WITH` (CTE) cho truy vấn đếm việc cần làm.
> 3. Trước **Giai đoạn 6**: `GROUP BY` kèm `SUM` / `COUNT(DISTINCT ...)`.
> Nếu muốn tập trung 100% vào nghiệp vụ, dùng `H2Db2Executor` (`jdbc:h2:mem:...;MODE=DB2`) ngay từ Giai đoạn 0.

---

## 2. Bảng Tổng Hợp Thứ Tự Từng Chức Năng (55 Mục)

| Thứ tự | Giai đoạn | Mã | Chức năng / Hạng mục cụ thể | Phụ thuộc trước |
|---|---|---|---|---|
| 1 | 0 — Nền tảng | `0.1` | Khung thực thi `UCBean` / `DBModule` / `BatchBean` & strict audit | — |
| 2 | 0 — Nền tảng | `0.2` | Kết nối Engine SQL (`InMemoryDbEngine` hoặc `H2Db2Executor`) | `0.1` |
| 3 | 0 — Nền tảng | `0.3` | Khởi tạo DDL toàn bộ bảng DB2 `FS_*` | `0.2` |
| 4 | 0 — Nền tảng | `0.4` | Nạp Seed Data nền & các ngoại lệ gài sẵn (`S0099`, kiêm role, nghỉ việc) | `0.3` |
| 5 | 0 — Nền tảng | `0.5` | Tiện ích lõi `FSUtil`, `SerialNumber`, `UserObject`, `MiniAssert` | `0.1` |
| 6 | 1 — `FSK0` | `1.1` | Tạo sản phẩm nháp (`DRAFT`) kèm danh sách SKU (`FR1.1`) | `0.4`, `0.5` |
| 7 | 1 — `FSK0` | `1.2` | Xem chi tiết sản phẩm chỉ đọc (`FR1.3`) | `1.1` |
| 8 | 1 — `FSK0` | `1.3` | Tìm kiếm & lọc động danh sách sản phẩm (`FR1.4`) | `1.1` |
| 9 | 1 — `FSK0` | `1.4` | Sửa sản phẩm `DRAFT` & thay danh sách SKU giữ tồn kho cũ (`FR1.2`) | `1.1` |
| 10 | 1 — `FSK0` | `1.5` | Phát hành sản phẩm (`DRAFT → PUBLISHED`) & sửa giá/mô tả (`BR1.4`) | `1.4` |
| 11 | 1 — `FSK0` | `1.6` | Kiểm thử `AC1.1`–`AC1.4` & **Incident Kata #1** | `1.1`–`1.5` |
| 12 | 2 — `FSO1` | `2.1` | Xem giỏ hàng theo `BUYER_ID` (`FR2.1`) | `1.5` |
| 13 | 2 — `FSO1` | `2.2` | Thêm sản phẩm (SKU) vào giỏ hàng (`FR2.1`) | `2.1` |
| 14 | 2 — `FSO1` | `2.3` | Cập nhật số lượng / xóa mục khỏi giỏ hàng (`FR2.1`) | `2.2` |
| 15 | 2 — `FSO1` | `2.4` | Kiểm tra hợp lệ & tính giảm giá Voucher (`BR2.3`) | `0.4`, `0.5` |
| 16 | 2 — `FSO1` | `2.5` | Checkout: tách đơn theo shop, giữ chỗ tồn kho nguyên tử & áp voucher (`FR2.2`) | `2.3`, `2.4` + Engine `UPDATE` |
| 17 | 2 — `FSO1` | `2.6` | Thanh toán đơn hàng idempotent & ghi `FS_PAYMENT` (`FR2.3`) | `2.5` |
| 18 | 2 — `FSO1` | `2.7` | Hủy đơn chưa thanh toán, nhả `RESERVED_QTY` & hoàn voucher (`FR2.4`) | `2.5` |
| 19 | 2 — `FSO1` | `2.8` | Giao diện JS giỏ hàng, checkout & thanh toán (`FSO10100.js`) | `2.5`, `2.6` |
| 20 | 2 — `FSO1` | `2.9` | Kiểm thử đồng thời `AC2.1`–`AC2.5` & **Incident Kata #2** | `2.1`–`2.8` |
| 21 | 3 — `FSF2` | `3.1` | Nạp bảng cấu hình `FS_FLOW_RULE`, `FS_ROLE_PERM`, `FS_USER_ROLE` | `0.4`, `2.5` |
| 22 | 3 — `FSF2` | `3.2` | Xác định & sắp xếp vai trò user theo độ ưu tiên (`getUserRoleTypes`) (`FR3.1`) | `3.1` |
| 23 | 3 — `FSF2` | `3.3` | Bộ nhớ đệm cấu hình luồng (10 phút) & quyền (2 phút) (`FR3.4`) | `3.1` |
| 24 | 3 — `FSF2` | `3.4` | Lấy danh sách hành động hợp lệ (`getPermittedActions`) (`FR3.2`) | `3.2`, `3.3` |
| 25 | 3 — `FSF2` | `3.5` | Thực thi chuyển bước đơn hàng có Optimistic Lock (`doTransition`) (`FR3.3`) | `3.4` |
| 26 | 3 — `FSF2` | `3.6` | JS `ACTION_REGISTRY`, `renderDetailButtons`, `dispatchAction` (`FR3.5`) | `3.5` |
| 27 | 3 — `FSF2` | `3.7` | Kiểm thử `AC3.1`–`AC3.4` & **Incident Kata #3** | `3.1`–`3.6` |
| 28 | 4 — `FSS3` | `4.1` | Cô lập xem/sửa/xóa sản phẩm & đơn theo shop; khóa sửa giá `SEL_2` (`FR4.1`) | `1.5`, `3.5` |
| 29 | 4 — `FSS3` | `4.2` | Upload ảnh sản phẩm (≤ 8 ảnh, ≤ 2MB, kiểm tra magic bytes) (`FR4.2`) | `4.1` |
| 30 | 4 — `FSS3` | `4.3` | Xóa ảnh sản phẩm & chỉ xóa file vật lý khi ref-count = 0 (`BR4.3`) | `4.2` |
| 31 | 4 — `FSS3` | `4.4` | Tải file ZIP toàn bộ ảnh sản phẩm dạng stream (`FR4.3`) | `4.2` |
| 32 | 4 — `FSS3` | `4.5` | Truy vấn `UNION ALL` 3 nhóm & gửi mail sau commit khi đơn sang `200` (`FR4.4`) | `3.5`, `4.1` |
| 33 | 4 — `FSS3` | `4.6` | Sửa xử lý lỗi fetch trong `FSS30100.js` (`!res.ok` → popup `Thử lại / Hủy`) | `4.1`–`4.5` |
| 34 | 4 — `FSS3` | `4.7` | Kiểm thử `AC4.1`–`AC4.5` & **Incident Kata #4** | `4.1`–`4.6` |
| 35 | 5 — `FSR4` | `5.1` | Tạo yêu cầu đổi trả theo từng dòng hàng trong hạn 7 ngày (`FR5.1`) | `3.5` (đơn `500`) |
| 36 | 5 — `FSR4` | `5.2` | Xem danh sách & chi tiết đổi trả theo mode `STANDARD` / `ARCHIVE` (`FR5.2`) | `5.1` |
| 37 | 5 — `FSR4` | `5.3` | Duyệt / Từ chối hoàn tiền (Observer vs Owner, chia voucher, nhập kho) (`FR5.3`) | `5.2` |
| 38 | 5 — `FSR4` | `5.4` | Kiểm tra điều kiện người nhận ủy quyền (`doCheckDelegate`) (`FR5.4`) | `5.2` |
| 39 | 5 — `FSR4` | `5.5` | Gán / Gán lại / Gỡ người duyệt thay trong 1 transaction (`doAssignDelegate`) (`FR5.4`) | `5.4` |
| 40 | 5 — `FSR4` | `5.6` | Thống kê số lượng việc cần xử lý (To-do Count dùng CTE + `CASE`) | `5.5` + Engine CTE |
| 41 | 5 — `FSR4` | `5.7` | Giao diện Modal Ủy quyền & Popup xác nhận chồng lớp (`FR5.5`) | `5.5` |
| 42 | 5 — `FSR4` | `5.8` | Kiểm thử `AC5.1`–`AC5.4` & **Incident Kata #5** | `5.1`–`5.7` |
| 43 | 6 — `FSD5` | `6.1` | Validate khoảng lọc ≤ 12 tháng & tính `deptScope`/`shopId` từ server (`FR6.2`) | `0.4` |
| 44 | 6 — `FSD5` | `6.2` | Truy vấn doanh thu 4 cấp (`Miền → Vùng → Shop → Đơn`) theo Effective-Date (`FR6.1`) | `2.5`, `5.3`, `6.1` + Engine `GROUP BY` |
| 45 | 6 — `FSD5` | `6.3` | Xuất báo cáo Excel 14 cột (format `@`, 0 bản ghi vẫn có header) (`FR6.3`) | `6.2` |
| 46 | 6 — `FSD5` | `6.4` | Xây dựng UI xem trước `preview.html` & JS 3 lớp (`FR6.4`) | `6.1`–`6.3` |
| 47 | 6 — `FSD5` | `6.5` | Tích hợp giao diện server `FSD50210.jsp`, `FSD50220.jsp` | `6.4` |
| 48 | 6 — `FSD5` | `6.6` | Kiểm thử `AC6.1`–`AC6.4` & **Incident Kata #6** | `6.1`–`6.5` |
| 49 | 7 — `FSB6` | `7.1` | Batch A (`HoldReleaseBatch`): Quét & nhả đơn quá hạn giữ chỗ 15 phút | `2.5`, `2.7` |
| 50 | 7 — `FSB6` | `7.2` | Batch B (`PaymentReconcileBatch`): Đối soát 3 chiều `DELTA` / `FULL` | `2.5`, `2.6` |
| 51 | 7 — `FSB6` | `7.3` | Batch C (`FSB6_B100`): Tính quyết toán hoa hồng tháng theo mốc `202611` | `5.3`, `6.2` |
| 52 | 7 — `FSB6` | `7.4` | Đối chiếu `FSB6_B100Check` (`OLD vs NEW`), `.sh` wrapper & **Kata #7** | `7.1`–`7.3` |
| 53 | 8 — Bonus | `8.1` | Upload bảng size PDF versioned (Master + History, magic bytes `%PDF-`) | `4.2` |
| 54 | 8 — Bonus | `8.2` | Stream xem trực tiếp (`inline`) & tải xuống (`attachment`) PDF | `8.1`, `4.4` |
| 55 | 8 — Bonus | `8.3` | Tách chunk & tìm kiếm TF-IDF/BM25 + từ điển đồng nghĩa + `<mark>` | `8.1` |

---

## 3. Chi Tiết Từng Chức Năng Trong Mỗi Giai Đoạn

### Giai đoạn 0 — Khởi tạo Nền tảng & Hạ tầng Kỹ thuật

**Mục tiêu:** Chuẩn bị toàn bộ lớp khung, cơ sở dữ liệu và tiện ích dùng chung để áp dụng **Luật cứng** (Phần IV của [plan.md](./plan.md)) cho mọi chặng sau. Xem chi tiết cây thư mục, hợp đồng lớp nền, `pom.xml` và quy trình khởi chạy tại [setup-src-base.md](./setup-src-base.md).  
**Phụ thuộc:** Không.

- **`0.1` Khung thực thi `UCBean` / `DBModule` / `BatchBean` & strict audit**
  - *Việc cần làm:* Tạo bộ khung phân tách Controller (`UCBean`), tầng DAO (`DBModule`), lớp chạy nền (`BatchBean`), `CountManager`, `ErrorLog`.
  - *Ràng buộc:* Bật cơ chế kiểm tra transaction nghiêm ngặt để báo lỗi ngay nếu thao tác `SELECT` thuần mở transaction; hàm ghi từ 2 thao tác trở lên bắt buộc đủ 3 nhánh begin / end / rollback.
- **`0.2` Kết nối Engine SQL (`InMemoryDbEngine` hoặc `H2Db2Executor`)**
  - *Việc cần làm:* Thiết lập bộ thực thi SQL hỗ trợ cú pháp DB2 (`WITH UR`, binding tham số `:PARAM`).
  - *Ràng buộc:* Không dùng `NULLIF(':PARAM','')` trong `INSERT`/`UPDATE`.
- **`0.3` Khởi tạo DDL toàn bộ bảng DB2 `FS_*`**
  - *Việc cần làm:* Tạo đủ 6 nhóm bảng (không dùng Foreign Key DB, toàn vẹn kiểm soát bằng transaction Java):
    - Catalog: `FS_PRODUCT`, `FS_SKU`, `FS_ATTACHMENT`
    - Đơn hàng: `FS_CART_ITEM`, `FS_ORDER`, `FS_ORDER_ITEM`, `FS_PAYMENT`, `FS_VOUCHER`, `FS_VOUCHER_USE`
    - Luồng & quyền: `FS_FLOW_RULE`, `FS_ROLE_PERM`, `FS_USER_ROLE`
    - Đổi trả: `FS_RETURN_REQ`, `FS_RETURN_FIELD`
    - Thống kê & tổ chức: `FS_SALES_STAT`, `FS_SHOP_HISTORY`, `FS_EMPLOYEE`
    - Batch & tài liệu: `FS_COMMISSION_POLICY`, `FS_SETTLEMENT_SUM`, `FS_SETTLEMENT_DETAIL`, `FS_BATCH_CKPT`, `FS_SIZE_DOC`, `FS_SIZE_DOC_HIS`, `FS_SIZE_CHUNK`
- **`0.4` Nạp Seed Data nền & các ngoại lệ gài sẵn**
  - *Việc cần làm:* Tạo dữ liệu mẫu cho 7 vai trò (`BUY_1`, `SEL_1`, `SEL_2`, `CS_1`, `CS_2`, `WH_1`, `ADM_1`), nhân viên đang làm (`STATUS < 50`) và đã nghỉ (`STATUS >= 50`), user kiêm nhiều vai trò (`SEL_1` shop A đồng thời là `BUY_1` shop B).
  - *Ràng buộc:* Phải có shop thường (mã quản lý `'00100'`) và shop chính hãng `S0099` (mã `'00200'`), cùng lịch sử đổi vùng trong `FS_SHOP_HISTORY`.
- **`0.5` Tiện ích lõi `FSUtil`, `SerialNumber`, `UserObject`, `MiniAssert`**
  - *Việc cần làm:* Cài đặt sinh mã atomic `yyyyMMdd_xxx` (`SerialNumber`), tiện ích `BigDecimal` cho tiền tệ, kiểm tra ngày `SimpleDateFormat.setLenient(false)` + `Calendar`, serializer JSON `camelCase`, và khung test `MiniAssert`.

---

### Giai đoạn 1 — Catalog, Biến Thể SKU & Bẫy DB2 (`FSK0` — Tuần 1)

**Mục tiêu:** Thành thạo tách `UCBean`/`DBModule`, sinh mã atomic, dynamic SQL và xử lý lỗi DB2 `-302`.  
**Phụ thuộc:** Giai đoạn 0.  
**File luyện:** `FSK0_0100.java`, `FSK0_0100_mod.java`, `FSUtil.java`, 3 file `.sql`.

- **`1.1` Tạo sản phẩm nháp kèm danh sách SKU (`FR1.1`)**
  - *Đầu vào / Tác động:* Thông tin sản phẩm + danh sách `(COLOR, SIZE_CODE, STOCK_QTY)` → ghi `FS_PRODUCT` (`STATUS = DRAFT`) và `FS_SKU`.
  - *Ràng buộc:* Chỉ chủ shop của `SHOP_ID` mới được tạo (kiểm tra ở server); mã `PRODUCT_ID` sinh qua `SerialNumber` (`yyyyMMdd_xxx`); giá > 0 (tối đa 2 chữ số thập phân); `STOCK_QTY >= 0`; mỗi `(PRODUCT_ID, COLOR, SIZE_CODE)` duy nhất; bọc trong 1 transaction.
- **`1.2` Xem chi tiết sản phẩm (`FR1.3`)**
  - *Đầu vào / Tác động:* `productId` → đọc `FS_PRODUCT` + danh sách `FS_SKU`.
  - *Ràng buộc:* `SELECT ... WITH UR`, tuyệt đối **không mở transaction**, trả JSON `camelCase` gọn, không nhét trùng dữ liệu.
- **`1.3` Tìm kiếm & lọc động danh sách sản phẩm (`FR1.4`)**
  - *Đầu vào / Tác động:* `category`, `priceFrom`, `priceTo`, `keyword`, danh sách `sizes` → đọc `FS_PRODUCT` + `FS_SKU`.
  - *Ràng buộc:* Khi bất kỳ tham số lọc nào rỗng/null (ví dụ bỏ trống `priceTo`), câu SQL động phải bỏ nguyên cụm điều kiện đó, không để lại tham số rỗng gây lỗi kiểu DB2.
- **`1.4` Sửa sản phẩm `DRAFT` & thay thế danh sách SKU (`FR1.2`)**
  - *Đầu vào / Tác động:* `productId` + thông tin chung + danh sách SKU mới → cập nhật `FS_PRODUCT` & đồng bộ `FS_SKU`.
  - *Ràng buộc:* Chỉ cho sửa danh sách SKU khi `STATUS = DRAFT` và đúng chủ shop; khi thay thế toàn bộ danh sách SKU **không được làm mất tồn kho của các SKU đã tồn tại**; lỗi giữa chừng phải rollback nguyên vẹn.
- **`1.5` Phát hành sản phẩm (`DRAFT → PUBLISHED`) & sửa thông tin sau phát hành (`BR1.4`)**
  - *Đầu vào / Tác động:* `productId` → cập nhật `STATUS` sang `PUBLISHED`; khi đã `PUBLISHED` chỉ nhận sửa giá/mô tả.
  - *Ràng buộc:* Chặn mọi yêu cầu sửa/thay đổi danh sách SKU ở server khi sản phẩm đã ở trạng thái `PUBLISHED`.
- **`1.6` Kiểm thử nghiệm thu & Incident Kata #1**
  - *Việc cần làm:* Viết test `MiniAssert` cho `AC1.1`–`AC1.4` (2 thread tạo đồng thời không trùng mã, rollback khi sửa SKU lỗi, `queryProductDetail` không mở tx, lọc rỗng `priceTo`); tự tái hiện bẫy `SQLCODE=-302` (`NULLIF(':STOCK_QTY','')`) và lỗi `checkProductExists(...)` nuốt exception trả `false`, rồi sửa chuẩn.

---

### Giai đoạn 2 — Giỏ hàng, Đặt hàng, Tồn kho & Idempotency (`FSO1` — Tuần 2–3)

**Mục tiêu:** Thành thạo transaction nhiều bảng, chống bán âm tồn kho đồng thời, idempotency và xử lý voucher.  
**Phụ thuộc:** Giai đoạn 1 (`FS_PRODUCT`, `FS_SKU`) + Engine hỗ trợ `UPDATE ... SET RESERVED_QTY = RESERVED_QTY + ? WHERE ...` trả về số dòng ảnh hưởng.  
**File luyện:** `FSO1_0100.java`, `FSO1_0100_mod.java`, `SQL_*.sql`, `FSO10100.js`.

- **`2.1` Xem giỏ hàng (`FR2.1`)**
  - *Đầu vào / Tác động:* `BUYER_ID` → đọc `FS_CART_ITEM` nối `FS_SKU` và `FS_PRODUCT` (`WITH UR`).
  - *Ràng buộc:* Lấy giá hiện tại từ DB, không mở transaction.
- **`2.2` Thêm sản phẩm (SKU) vào giỏ hàng (`FR2.1`)**
  - *Đầu vào / Tác động:* `BUYER_ID`, `skuId`, `qty` → thêm mới hoặc cộng dồn vào `FS_CART_ITEM`.
  - *Ràng buộc:* Kiểm tra `qty > 0`, SKU thuộc sản phẩm hợp lệ (`PUBLISHED`).
- **`2.3` Cập nhật số lượng & xóa mục khỏi giỏ hàng (`FR2.1`)**
  - *Đầu vào / Tác động:* `BUYER_ID`, `skuId`, `qty` → sửa hoặc xóa dòng trong `FS_CART_ITEM`.
  - *Ràng buộc:* Chỉ sửa/xóa đúng giỏ của `BUYER_ID` đang đăng nhập; `qty <= 0` thì từ chối hoặc xóa rõ ràng theo quy ước.
- **`2.4` Kiểm tra hợp lệ & tính giảm giá Voucher (`BR2.3`)**
  - *Đầu vào / Tác động:* `voucherCode`, `buyerId`, tổng tiền đơn của shop → đọc `FS_VOUCHER`, `FS_VOUCHER_USE`.
  - *Ràng buộc:* Còn hiệu lực theo ngày, `USED_COUNT < USAGE_LIMIT`, đơn đạt `MIN_ORDER_AMT`, mỗi người dùng tối đa 1 lần/voucher; mức giảm tính bằng `BigDecimal` và tối đa bằng tổng tiền hàng. Phải chạy **bên trong** transaction Checkout, cấm tự mở transaction riêng.
- **`2.5` Đặt hàng (Checkout): Tách đơn theo shop, giữ chỗ tồn kho & áp voucher (`FR2.2`)**
  - *Đầu vào / Tác động:* Danh sách mục giỏ + `voucherCode` (nếu có) + `REQUEST_ID` → ghi `FS_ORDER`, `FS_ORDER_ITEM`, cập nhật `FS_SKU.RESERVED_QTY`, `FS_VOUCHER`, ghi `FS_VOUCHER_USE`, xóa `FS_CART_ITEM`.
  - *Ràng buộc:*
    - **Idempotency:** Trùng `REQUEST_ID` trả đúng kết quả đơn cũ, không tạo lại.
    - **Giá từ DB:** Bỏ qua `unitPrice`/`totalAmt` từ client, server tự tính lại.
    - **Tách đơn:** Giỏ có N shop → N đơn `FS_ORDER` (`STATUS = 100`, `HOLD_EXPIRE_TIME = now + 15 phút`).
    - **Giữ chỗ nguyên tử:** `UPDATE ... SET RESERVED_QTY = RESERVED_QTY + ?` kèm `STOCK_QTY - RESERVED_QTY >= ?`, kiểm tra số dòng bị ảnh hưởng; cấm đọc trước rồi mới ghi.
    - **All-or-nothing:** Toàn bộ N đơn + giữ chỗ + voucher + xóa giỏ nằm trong **1 transaction duy nhất** (ghi rõ lý do chọn fail cả giỏ khi 1 SKU hết hàng).
- **`2.6` Thanh toán đơn hàng (`FR2.3`)**
  - *Đầu vào / Tác động:* `orderNo`, `payMethod`, `REQUEST_ID` → ghi `FS_PAYMENT` + cập nhật `FS_ORDER.PAY_STATUS`.
  - *Ràng buộc:* Kiểm tra `REQUEST_ID` idempotent để chống trừ tiền 2 lần; kiểm tra đơn chưa thanh toán và còn trong hạn `HOLD_EXPIRE_TIME`; lấy số tiền thanh toán từ DB (`BigDecimal`); gộp vào 1 transaction.
- **`2.7` Hủy đơn chưa thanh toán & nhả tồn kho (`FR2.4`)**
  - *Đầu vào / Tác động:* `orderNo` → cập nhật `FS_ORDER` sang trạng thái hủy (`990`), giảm `RESERVED_QTY` trên `FS_SKU`, hoàn lượt voucher (nếu có).
  - *Ràng buộc:* Chỉ hủy được đơn chưa thanh toán và đúng quyền; thực hiện trong 1 transaction.
- **`2.8` Giao diện JS giỏ hàng, checkout & thanh toán (`FSO10100.js`)**
  - *Việc cần làm:* Gắn `REQUEST_ID` duy nhất cho mỗi thao tác Checkout / Thanh toán, khóa nút chống bấm đúp ở UI (nhưng backend vẫn chịu trách nhiệm idempotency cuối cùng).
- **`2.9` Kiểm thử đồng thời & Incident Kata #2**
  - *Việc cần làm:* Test `AC2.1`–`AC2.5` (50 thread tranh 10 cái, gửi 2 lần cùng `REQUEST_ID`, lỗi dòng đơn thứ 3 rollback toàn bộ, 2 người tranh 1 lượt voucher cuối, giả mạo `totalAmt`); thực hành Kata #2 sửa 3 lỗi bán âm, trừ tiền 2 lần và lồng transaction ở `applyVoucher()`.

---

### Giai đoạn 3 — Vòng Đời Đơn Hàng Data-Driven (`FSF2` — Tuần 4)

**Mục tiêu:** Xây dựng state machine dựa trên bảng luật DB (`FS_FLOW_RULE` + `FS_ROLE_PERM`), sắp xếp độ ưu tiên role, cache TTL và optimistic locking.  
**Phụ thuộc:** Giai đoạn 2 (`FS_ORDER` có `STATUS`, `PROCESS_SEQ`).  
**File luyện:** `FSF2_0100_mod.java`, `FSFlowControl.js`.

- **`3.1` Nạp cấu hình luồng & quyền vào DB (`FS_FLOW_RULE`, `FS_ROLE_PERM`, `FS_USER_ROLE`)**
  - *Việc cần làm:* Cấu hình toàn bộ luồng mẫu trong DB (không hard-code trong Java/JS):
    - `100` Chờ thanh toán → `200` Đã thanh toán → `300` Shop đang chuẩn bị → `400` Đã bàn giao vận chuyển → `500` Đã giao → `900` Hoàn tất.
    - Nhánh hủy: `100` / `200` / `300` → `990` Đã hủy.
- **`3.2` Xác định danh sách vai trò theo độ ưu tiên (`getUserRoleTypes`) (`FR3.1`)**
  - *Đầu vào / Tác động:* `UserObject`, `order` → đọc `FS_USER_ROLE` & quan hệ shop/người mua của đơn.
  - *Ràng buộc:* Trả mảng vai trò sắp đúng thứ tự ưu tiên `ADM_1 > CS_2 > CS_1 > WH_1 > SEL_1 > SEL_2 > BUY_1`; định rõ & test quy tắc khi 1 người vừa là `SEL_1` vừa là `BUY_1` của chính đơn đó (`AC3.4`).
- **`3.3` Bộ nhớ đệm cấu hình luồng & quyền có TTL (`FR3.4`)**
  - *Việc cần làm:* Dùng static `synchronizedMap` cache cấu hình quyền (TTL **2 phút**) và luồng (TTL **10 phút**).
  - *Ràng buộc:* **Tuyệt đối không `cache.put`** khi query DB ném exception (`BR3.3`, `AC3.3`).
- **`3.4` Tính danh sách hành động được phép (`getPermittedActions`) (`FR3.2`)**
  - *Đầu vào / Tác động:* `(PROCESS_ID, PROCESS_SEQ)` hiện tại của đơn + vai trò user → lấy giao `FS_FLOW_RULE ∩ FS_ROLE_PERM`.
  - *Ràng buộc:* Không dùng fallback cứng kiểu `if (actions.isEmpty()) actions = defaultActions` (`BR3.2`).
- **`3.5` Thực thi chuyển bước đơn hàng có Optimistic Lock (`doTransition`) (`FR3.3`)**
  - *Đầu vào / Tác động:* `orderNo`, `action`, `processSeq` (client nhìn thấy) → cập nhật `FS_ORDER.PROCESS_SEQ` và `STATUS` (kèm dữ liệu bước như thông tin vận chuyển nếu có).
  - *Ràng buộc:* Server kiểm tra lại quyền thực hiện `action`; đối chiếu `processSeq` với DB (nếu client thiếu thì đọc đúng từ DB hoặc từ chối, **cấm fallback `"000"`**); nếu lệch báo lỗi *"đơn đã thay đổi"*; gộp tất cả cập nhật vào **1 transaction**. Hỗ trợ đồng nhất mọi chuyển bước (`100→200`, `200→300`, `300→400`, `400→500`, `500→900`, `100/200/300→990`).
- **`3.6` Điều khiển nút hành động trên JS (`FSFlowControl.js`) (`FR3.5`)**
  - *Việc cần làm:* Cài đặt `ACTION_REGISTRY`, `renderDetailButtons(actions)`, `dispatchAction()`.
  - *Ràng buộc:* Tuyệt đối không viết điều kiện hard-code kiểu `if (seq === '300')` (`BR3.5`); thêm bước mới chỉ bằng DB phải hiển thị và chạy được ngay không cần sửa Java/JS (`AC3.1`).
- **`3.7` Kiểm thử & Incident Kata #3**
  - *Việc cần làm:* Test `AC3.1`–`AC3.4`; làm Kata #3 sửa lỗi `ADM_1` mất nút do sai thứ tự mảng role, lỗi fallback `"000"`, và lỗi tách riêng transaction giữa `saveShippingInfo()` và chuyển bước.

---

### Giai đoạn 4 — Cô Lập Dữ Liệu Theo Shop, Ảnh/ZIP & Thông Báo Email (`FSS3` — Tuần 5)

**Mục tiêu:** Chặn truy cập chéo shop ở server, xử lý file an toàn bằng magic bytes & ref-count, stream ZIP và gửi side-effect sau commit.  
**Phụ thuộc:** Giai đoạn 1 (sản phẩm) và Giai đoạn 2–3 (đơn đi qua bước `200`).  
**File luyện:** `FSS3_0100.java`, `FSS3_0200.java`, `FSS3_mod.java`, `FSUtil.java`, `FSS30100.js`.

- **`4.1` Cô lập dữ liệu & phân quyền theo shop (`FR4.1`)**
  - *Đầu vào / Tác động:* Mọi API đọc/ghi sản phẩm & đơn hàng phía Seller.
  - *Ràng buộc:* Kiểm tra `SHOP_ID` từ `UserObject` ở **cả tầng hiển thị lẫn tầng ghi** (`save`, `delete`, `upload`, xử lý đơn); không có fallback *"lấy shop mặc định của user"*; khóa `SEL_2` chỉ được xử lý đơn, chặn sửa giá ở server.
- **`4.2` Upload ảnh sản phẩm an toàn (`FR4.2`)**
  - *Đầu vào / Tác động:* `productId` + file ảnh → lưu vật lý theo `FILE_ID`, ghi `FS_ATTACHMENT` với tên gốc ở `FILE_SHOW_NAME`.
  - *Ràng buộc:* Tối đa **8 ảnh/sản phẩm**, chỉ nhận `.jpg`/`.png`, mỗi ảnh **≤ 2MB**; xác thực **magic bytes** thực của file (chặn `.exe` đổi tên `.jpg`); kiểm tra quyền sở hữu shop trên `productId`.
- **`4.3` Xóa ảnh sản phẩm theo đếm tham chiếu (`BR4.3`)**
  - *Đầu vào / Tác động:* `productId`, `fileId` → xóa liên kết trong `FS_ATTACHMENT` và kiểm tra tham chiếu.
  - *Ràng buộc:* Chỉ xóa file vật lý trên đĩa khi số bản ghi tham chiếu đến `FILE_ID` trong DB về `0` (tránh 2 sản phẩm dùng chung tên/file xóa mất ảnh của nhau).
- **`4.4` Tải ZIP toàn bộ ảnh của sản phẩm dạng stream (`FR4.3`)**
  - *Đầu vào / Tác động:* `productId` → đọc danh sách `FS_ATTACHMENT` và stream luồng ZIP về client.
  - *Ràng buộc:* Stream trực tiếp, **không nạp toàn bộ ảnh vào RAM**; nếu tên hiển thị trùng nhau trong ZIP thì thêm hậu tố `_1`, `_2`; encode header tên file để tiếng Việt có dấu không bị lỗi.
- **`4.5` Truy vấn `UNION ALL` 3 nhóm & gửi mail thông báo khi đơn sang `200` (`FR4.4`)**
  - *Đầu vào / Tác động:* `orderNo` vừa chuyển bước `200` → 1 câu SQL `UNION ALL` lấy email chủ shop, nhân viên shop phụ trách, CSKH trực của shop đó.
  - *Ràng buộc:* Quy tắc shop `S0099` dùng mã quản lý `'00200'` (thay `'00100'`) đặt **trong SQL**, không đưa vào Java; khử trùng nếu 1 người thuộc nhiều nhóm; chia lô gửi **≤ 500 người nhận**; thực thi **sau `endTransaction()`** và lỗi gửi mail chỉ ghi log, không rollback đơn.
- **`4.6` Sửa xử lý lỗi fetch ở JS (`FSS30100.js`)**
  - *Việc cần làm:* Kiểm tra `!res.ok` trước khi `res.json()`; khi backend trả lỗi 500 HTML phải bật popup `Thử lại / Hủy`, không hiện "Thành công!" giả.
- **`4.7` Kiểm thử & Incident Kata #4**
  - *Việc cần làm:* Test `AC4.1`–`AC4.5`; làm Kata #4 sửa thiết kế path từ tên gốc sang `FILE_ID` và sửa `.catch()` báo thành công giả.

---

### Giai đoạn 5 — Đổi Trả, Hoàn Tiền, Observer vs Owner & Ủy Quyền (`FSR4` — Tuần 6)

**Mục tiêu:** Phân biệt quyền xem (Observer) với quyền duyệt (Owner), tính hoàn tiền có voucher, quản lý ủy quyền theo trạng thái nhân viên và stacked modal.  
**Phụ thuộc:** Giai đoạn 3 (đơn đã giao `500`), bảng `FS_EMPLOYEE`, `FS_VOUCHER_USE` + Engine hỗ trợ `WITH` (CTE).  
**File luyện:** `FSR4_0900.java`, `FSR4_0400.java`, JSP/CSS/JS, `FSR4_mod.java`.

- **`5.1` Tạo yêu cầu đổi trả theo từng dòng hàng (`FR5.1`)**
  - *Đầu vào / Tác động:* `orderNo`, `itemSeq`, lý do, số tiền yêu cầu hoàn → ghi `FS_RETURN_REQ`.
  - *Ràng buộc:* Đơn phải đã giao và trong vòng **7 ngày** kể từ ngày giao; mỗi dòng hàng tối đa **1 yêu cầu** đang xử lý.
- **`5.2` Xem danh sách & chi tiết đổi trả ở 2 chế độ `STANDARD` / `ARCHIVE` (`FR5.2`)**
  - *Đầu vào / Tác động:* Bộ lọc mode `STANDARD` (yêu cầu mới) hoặc `ARCHIVE` (đơn trước mốc chính sách mới, hậu tố `_LG`) → đọc `FS_RETURN_REQ` + `FS_RETURN_FIELD`.
  - *Ràng buộc:* `CS_1` xem được tất cả yêu cầu; backend tự gắn `IS_ASSIGNED_ASSESSOR = '1'/'0'` từ DB; đồng bộ hậu tố `_LG` giữa Java và SQL.
- **`5.3` Duyệt / Từ chối yêu cầu hoàn tiền (`approve` / `reject`) (`FR5.3`)**
  - *Đầu vào / Tác động:* `returnNo`, quyết định duyệt/từ chối → cập nhật `FS_RETURN_REQ` và (nếu đạt điều kiện) cộng lại `FS_SKU.STOCK_QTY`.
  - *Ràng buộc:* Server khóa chặt thao tác theo `ASSIGNEE_EMP_NO` trong DB (không tin cờ client); số tiền hoàn không vượt tiền thực trả của dòng hàng (tính cả voucher đã chia theo tỷ lệ, làm tròn chuẩn `BigDecimal`); chỉ cộng lại tồn kho nếu lý do là `"giao nhầm/lỗi"`, không cộng nếu `"hàng đã mặc"`; tất cả trong **1 transaction**.
- **`5.4` Kiểm tra người duyệt thay (`doCheckDelegate`) (`FR5.4`)**
  - *Đầu vào / Tác động:* `delegateEmpNo` → kiểm tra `FS_EMPLOYEE`.
  - *Ràng buộc:* Người nhận thay phải là nhân viên nội bộ đang làm việc (`STATUS < 50`); nếu đã nghỉ (`STATUS >= 50`) từ chối kèm thông báo rõ.
- **`5.5` Gán, gán lại & gỡ người duyệt thay (`doAssignDelegate`) (`FR5.4`)**
  - *Đầu vào / Tác động:* `returnNo`, `delegateEmpNo` (hoặc gỡ) → cập nhật `FS_RETURN_REQ` + upsert `FS_RETURN_FIELD` (`DELEGATE_EMP_NO`, `DELEGATE_EMP_NAME`) trong **1 transaction**.
  - *Ràng buộc:* Nếu người được gán gốc đã nghỉ (`STATUS >= 50`), cho phép `CS_2` gán lại; **cấm gỡ** ủy quyền nếu người gốc đã nghỉ.
- **`5.6` Thống kê số lượng việc cần xử lý (To-do Count dùng CTE + `CASE`)**
  - *Đầu vào / Tác động:* `empNo` / danh sách yêu cầu → truy vấn đếm theo từng người xử lý.
  - *Ràng buộc:* Dùng CTE + `CASE` gán đúng `EMP_NO` cho cả 3 nhóm: người được gán, người nhận thay, và chủ đơn tự xử lý (`PROCESS_ID=''`, `RECEIVER_NO` có mã); lọc bỏ rỗng/`NULL`; chuẩn hóa hậu tố `_LG` (không lẫn `%_OLD`).
- **`5.7` Giao diện Modal Ủy quyền & Popup xác nhận chồng lớp (`FR5.5`)**
  - *Việc cần làm:* Xây dựng `#delegateModal` và modal Confirm nổi chồng phía trên đúng `z-index` (đóng Confirm không làm mất `#delegateModal` bên dưới); CSS tương thích Tailwind v2 (không dùng `bg-emerald-*`, `bg-slate-*`, `shadow-xs`).
- **`5.8` Kiểm thử & Incident Kata #5**
  - *Việc cần làm:* Test `AC5.1`–`AC5.4` (chặn `CS_1` không được gán gọi `approve`, chặn gán người đã nghỉ, z-index stacked modal, làm tròn tiền hoàn chia voucher); hoàn thành Kata #5.

---

### Giai đoạn 6 — Dashboard Doanh Thu, Effective-Date & Xuất Excel (`FSD5` — Tuần 7)

**Mục tiêu:** Tổng hợp dữ liệu nhiều cấp chính xác theo ngày hiệu lực tổ chức, chống tin dữ liệu phạm vi từ client, xuất Excel chuẩn format và tách JS 3 lớp.  
**Phụ thuộc:** Dữ liệu `FS_SALES_STAT`, `FS_SHOP_HISTORY`, đơn hàng/hoàn trả + Engine hỗ trợ `GROUP BY` với `SUM`/`COUNT(DISTINCT ...)`.  
**File luyện:** `FSD5_0200.java`, `FSD5_0200_mod.java`, `FSD50210.jsp`, `FSD50220.jsp`, `preview.html`, `mock_data.js`, `data_service.js`, `dashboard.js`.

- **`6.1` Kiểm tra khoảng lọc ngày & tính phạm vi quyền phía server (`FR6.2`, `BR6.1`)**
  - *Đầu vào / Tác động:* `dateFrom`, `dateTo`, `UserObject` → validate ngày & sinh điều kiện `deptScope`/`shopId`.
  - *Ràng buộc:* Khoảng lọc tối đa **12 tháng**, dùng `Calendar` + `SimpleDateFormat.setLenient(false)` ở **cả frontend lẫn backend**; server tự tính phạm vi từ `UserObject` (Seller thấy shop mình, `CS_2` thấy theo vùng, `ADM_1` thấy toàn sàn), bỏ qua `deptScope`/`shopId` client gửi.
- **`6.2` Truy vấn doanh thu drill-down 4 cấp theo Effective-Date (`FR6.1`)**
  - *Đầu vào / Tác động:* Khoảng ngày + cấp drill-down → đọc `FS_SALES_STAT` JOIN `FS_SHOP_HISTORY`.
  - *Ràng buộc:*
    - Hỗ trợ 4 cấp: **Cấp 1 Miền (`MAIN_REGION`) → Cấp 2 Vùng (`SUB_REGION`) → Cấp 3 Shop → Cấp 4 Chi tiết Đơn hàng**.
    - JOIN `FS_SHOP_HISTORY` qua `SUB_REGION` kèm điều kiện `EFFECT_DATE <= ORDER_DATE AND VALUE(END_DATE,'9999-01-01') > ORDER_DATE`.
    - Mỗi `ORDER_NO` chỉ đếm **đúng 1 lần**, kể cả khi `SELLER_EMP_NO == BUYER_ID` hoặc user có 2 vai trò.
- **`6.3` Xuất báo cáo Excel 14 cột (`FR6.3`)**
  - *Đầu vào / Tác động:* Bộ lọc hiện tại → tạo file `.xlsx` 14 cột (mã đơn, mã người mua, shop, vùng, ngày, tiền hàng, giảm giá, phí ship, hoa hồng, ...).
  - *Ràng buộc:* Cột mã đơn và mã người mua dùng định dạng Text `@` để không mất số `0` đầu (`000123`); khi có `0` bản ghi vẫn xuất file hợp lệ có dòng tiêu đề.
- **`6.4` Giao diện xem trước `preview.html` & JS 3 lớp (`FR6.4`)**
  - *Việc cần làm:* Tách 3 lớp `mock_data.js → data_service.js → dashboard.js`, UI chỉ gọi `data_service.js` (`BR6.5`); mở trực tiếp `preview.html` để xem & kiểm thử dashboard không cần server.
- **`6.5` Tích hợp giao diện server JSP (`FSD50210.jsp`, `FSD50220.jsp`)**
  - *Việc cần làm:* Nối luồng dữ liệu thật từ `FSD5_0200` vào 2 trang JSP (bộ lọc, drill-down 4 cấp, nút xuất Excel).
- **`6.6` Kiểm thử & Incident Kata #6**
  - *Việc cần làm:* Test `AC6.1`–`AC6.4`; làm Kata #6 xử lý mốc `2026-12-03` khi `MAIN_REGION` bị đóng `END_DATE`, sửa JOIN qua `SUB_REGION` theo hiệu lực ngày và loại bỏ tin `deptScope` client.

---

### Giai đoạn 7 — Batch Tự Động: Nhả Hàng, Đối Soát & Quyết Toán (`FSB6` — Tuần 8)

**Mục tiêu:** Thành thạo `BatchBean`, xử lý transaction cô lập vs nguyên khối, checkpoint `DELTA`/`FULL`, và kiểm thử đối chiếu `OLD vs NEW`.  
**Phụ thuộc:** Giai đoạn 2, 5, 6.  
**File luyện:** `HoldReleaseBatch`, `PaymentReconcileBatch`, `FSB6_B100`, `FSB6_B100Check`, file `.sh` wrapper.

- **`7.1` Batch A (`HoldReleaseBatch`): Quét & nhả hàng giữ chỗ quá hạn (chạy mỗi 5 phút)**
  - *Các chức năng con cần làm theo thứ tự:*
    1. Quét danh sách đơn `STATUS = 100` có `HOLD_EXPIRE_TIME < now`.
    2. Xử lý **từng đơn trong 1 transaction riêng**: chuyển `STATUS = 990`, trừ lại `RESERVED_QTY` trên `FS_SKU`, hoàn lượt voucher (nếu có).
    3. Đếm kết quả bằng `CountManager`; lỗi đơn nào ghi `ErrorLog` và chạy tiếp các đơn còn lại; trả `ExitCode = -1` nếu có lỗi; bảo đảm chạy 2 lần liên tiếp idempotent.
- **`7.2` Batch B (`PaymentReconcileBatch`): Đối soát thanh toán 3 chiều (cuối ngày)**
  - *Các chức năng con cần làm theo thứ tự:*
    1. Đọc tham số `args[]` chọn chế độ `DELTA` (mặc định, lấy mốc từ `FS_BATCH_CKPT`) hoặc `FULL`.
    2. Đọc file CSV giả lập của đối tác thanh toán và đối soát 3 chiều: `FS_PAYMENT` ↔ file đối tác ↔ `FS_ORDER.PAY_STATUS`.
    3. Ghi mọi ca lệch vào `ErrorLog` (không tự sửa dữ liệu); chỉ cập nhật `FS_BATCH_CKPT` khi chạy `DELTA`, **cấm ghi đè checkpoint khi backfill `FULL`**; đặt `printExitCode(getExitCode())` trong `finally`.
- **`7.3` Batch C (`FSB6_B100`): Tính quyết toán hoa hồng shop theo tháng**
  - *Các chức năng con cần làm theo thứ tự:*
    1. Đọc quy chế hoa hồng từ `FS_COMMISSION_POLICY` và rẽ nhánh theo mốc `EFFECTIVE_YM = "202611"` (trước đó: `GROSS × RATE`; từ `202611`: tính trên `NET = GROSS - tiền hoàn` và lọc danh mục bằng `Set<String>`).
    2. Thực hiện cặp `delete + insert` trên `FS_SETTLEMENT_SUM` và `FS_SETTLEMENT_DETAIL` theo `WORK_YM` trong **1 transaction atomic** (idempotent khi chạy lại nhiều lần).
    3. Khi xảy ra lỗi bắt buộc `throw` lên để trả `ExitCode = -1`, cấm chỉ `log.fatal` rồi đi tiếp.
- **`7.4` Kiểm thử đối chiếu `FSB6_B100Check` (`OLD vs NEW`), `.sh` wrapper & Incident Kata #7**
  - *Việc cần làm:* Viết `FSB6_B100Check` dùng `MiniAssert` so sánh `OLD vs NEW` (danh sách rỗng, đơn hoàn toàn bộ, voucher chia tỷ lệ); viết file `.sh` wrapper; test `AC7.1`–`AC7.4`; thực hành Kata #7 (sửa backfill quên `FULL`, sửa nuốt lỗi ở `insertDetail`, bọc `delete + insert` trong 1 tx).

---

### Giai đoạn 8 (Bonus) — Bảng Size PDF & Tìm Kiếm TF-IDF/BM25 (Tuần 8+)

**Mục tiêu:** Quản lý tài liệu PDF có phiên bản và cài đặt tìm kiếm toàn văn không phụ thuộc thư viện ngoài (Pure Java 7).  
**Phụ thuộc:** Nền tảng file stream & transaction từ Giai đoạn 4.

- **`8.1` Upload & lưu phiên bản bảng hướng dẫn size PDF**
  - *Đầu vào / Tác động:* File PDF + metadata → kiểm tra magic bytes `%PDF-`, lưu theo tên `{DOC_ID}_v{VER}_{FILENAME}`.
  - *Ràng buộc:* Cập nhật bảng Master (`FS_SIZE_DOC`) và History (`FS_SIZE_DOC_HIS`) trong **1 transaction**.
- **`8.2` Xem trực tiếp (`inline`) & tải xuống (`attachment`) PDF**
  - *Đầu vào / Tác động:* `docId` + chế độ xem/tải → stream file với `Content-Disposition: inline` hoặc `attachment` khác nhau.
- **`8.3` Tách chunk & tìm kiếm TF-IDF/BM25 kèm từ điển đồng nghĩa**
  - *Đầu vào / Tác động:* Chuỗi truy vấn (ví dụ `"áo phông oversize"`) → tra trên `FS_SIZE_CHUNK`, mở rộng đồng nghĩa (`áo thun` = `t-shirt` = `áo phông`), chấm điểm TF-IDF/BM25 và trả snippet có thẻ `<mark>`.
  - *Nghiệm thu:* Tìm `"áo phông oversize"` ra đúng tài liệu chứa `"t-shirt form rộng"`.

---

## 4. Cổng Kiểm Tra Bắt Buộc Trước Khi Chuyển Chức Năng / Giai Đoạn

Trước khi đánh dấu xong bất kỳ mục nào, tự rà lại đủ 7 điểm:

- [ ] Mọi câu `SELECT` đều kết thúc bằng `WITH UR`?
- [ ] Có hàm chỉ đọc nào lỡ mở transaction không?
- [ ] Có tin bất kỳ giá trị quyền, `shopId`, `deptScope`, giá, `totalAmt` nào từ client không?
- [ ] Có khối `catch` nào nuốt lỗi hoặc trả `false`/list rỗng che lỗi không?
- [ ] Mọi side-effect (mail, audit log) đã nằm sau `endTransaction()` chưa?
- [ ] Đã có test `MiniAssert` cho case rỗng, trùng, làm tròn, và đồng thời chưa?
- [ ] Mọi phép tính tiền tệ đã dùng `BigDecimal` (hoặc số nguyên đơn vị đồng) chưa?
