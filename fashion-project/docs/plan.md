# Bản Thiết Kế & Lộ Trình Luyện Code Tay e-BAF (Chủ Đề: `FS` — Sàn Thương Mại Điện Tử Thời Trang)

**Ngày lập:** 2026-12-17
**Nguyên tắc:** Giữ nguyên xương sống kỹ thuật như `GuildQuest` (UCBean/DBModule, Transaction atomic, DB2, Batch, JSP/JS tách lớp), chỉ đổi nghiệp vụ sang **sàn thời trang nhiều shop** (kiểu Shopee/Zalora mini). Tài liệu này chỉ có **đề bài + yêu cầu + tiêu chí nghiệm thu**, không có lời giải. Bạn tự thiết kế và gõ.

Chạy trên repo riêng `ebaf-practice-repo` (xem `eBAF-Standalone-Repo-Design.md`). Package: `com.practice.fs.*`.

---

## Phần I — Mỗi chặng rèn gì (map sang trụ cột cũ)

| Chặng | Chủ đề nghiệp vụ | Trụ cột kỹ thuật |
|---|---|---|
| 1 | Sản phẩm, biến thể SKU (màu/size), ảnh | Tách `UCBean`/`DBModule`, sinh mã atomic, bẫy `SQLCODE=-302` |
| 2 | Giỏ hàng → Đặt hàng → Thanh toán | **Transaction nhiều bảng, tồn kho không âm, idempotency, voucher** |
| 3 | Vòng đời đơn hàng | State machine data-driven, role priority, cache TTL |
| 4 | Cô lập dữ liệu theo shop, ảnh/ZIP, thông báo | Phân quyền server-side, `UNION ALL`, file stream |
| 5 | Đổi trả & hoàn tiền | Observer vs Owner, ủy quyền duyệt, stacked modal |
| 6 | Dashboard doanh thu & Excel | Aggregation, effective-date, xuất `.xlsx` |
| 7 | Batch: nhả hàng giữ chỗ, đối soát, tính hoa hồng | `BatchBean`, DELTA/FULL, `OLD vs NEW` |

---

## Phần II — Bối cảnh & Vai trò

### Vai trò (`ROLE_TYPE`)
- `BUY_1` — Người mua.
- `SEL_1` — Chủ shop. `SEL_2` — Nhân viên shop (chỉ xử lý đơn, không sửa giá).
- `CS_1` — CSKH (xem được mọi đơn). `CS_2` — Trưởng CSKH (quyền duyệt hoàn tiền cao hơn).
- `WH_1` — Kho/vận chuyển.
- `ADM_1` — Quản trị sàn (quyền cao nhất).

### Ngoại lệ dữ liệu cố tình đặt sẵn (để luyện phản xạ)
- Shop mã `S0099` (shop chính hãng của sàn) dùng mã chức danh quản lý `'00200'` thay vì `'00100'` như mọi shop khác.
- Một người có thể vừa là `SEL_1` của shop A vừa là `BUY_1` (mua hàng shop B). Không được đếm trùng.

### Quy tắc đặt tên
- Controller: `FSK0_0100`, module `FSK0_0100_mod`, SQL key `...FSK0_0100_mod.SQL_xxx`.
- Prefix chặng: `FSK0` (catalog), `FSO1` (order), `FSF2` (flow), `FSS3` (shop/file), `FSR4` (return), `FSD5` (dashboard), `FSB6` (batch).

---

## Phần III — Schema DB2 (không Foreign Key, toàn vẹn bằng transaction Java)

```sql
-- Catalog
FS_PRODUCT        (PRODUCT_ID, SHOP_ID, PRODUCT_NAME, CATEGORY, BASE_PRICE, STATUS, LST_PROC_ID, LST_PROC_TIME)
FS_SKU            (SKU_ID, PRODUCT_ID, COLOR, SIZE_CODE, STOCK_QTY, RESERVED_QTY, VERSION_NO)
FS_ATTACHMENT     (FILE_ID, REF_NO, ATT_TYPE, FILE_PATH, FILE_NAME, FILE_SHOW_NAME)

-- Đơn hàng
FS_CART_ITEM      (BUYER_ID, SKU_ID, QTY, ADDED_TIME)
FS_ORDER          (ORDER_NO, BUYER_ID, SHOP_ID, STATUS, PROCESS_SEQ, TOTAL_AMT, DISCOUNT_AMT, PAY_STATUS, REQUEST_ID, HOLD_EXPIRE_TIME, LST_PROC_ID, LST_PROC_TIME)
FS_ORDER_ITEM     (ORDER_NO, ITEM_SEQ, SKU_ID, QTY, UNIT_PRICE)
FS_PAYMENT        (PAYMENT_ID, ORDER_NO, REQUEST_ID, AMT, PAY_METHOD, STATUS, PAID_TIME)
FS_VOUCHER        (VOUCHER_CODE, SHOP_ID, VOUCHER_TYPE, VALUE_AMT, MIN_ORDER_AMT, EFFECT_DATE, END_DATE, USAGE_LIMIT, USED_COUNT)
FS_VOUCHER_USE    (VOUCHER_CODE, ORDER_NO, BUYER_ID, USED_TIME)

-- State machine & quyền (tách khỏi Java/JS)
FS_FLOW_RULE      (PROCESS_ID, PROCESS_SEQ, ACTION, NXT_SEQ, IS_NOTIFY, NEXT_ROLE)
FS_ROLE_PERM      (PROCESS_ID, PROCESS_SEQ, ROLE_TYPE, ACTION)
FS_USER_ROLE      (EMP_NO, ROLE_TYPE, SHOP_ID, EFFECT_DATE, END_DATE)

-- Đổi trả
FS_RETURN_REQ     (RETURN_NO, ORDER_NO, ITEM_SEQ, REASON, REFUND_AMT, STATUS, PROCESS_SEQ, ASSIGNEE_EMP_NO, RECEIVER_NO, LST_PROC_ID, LST_PROC_TIME)
FS_RETURN_FIELD   (RETURN_NO, FIELD_NAME, FIELD_VALUE)   -- DELEGATE_EMP_NO, DELEGATE_EMP_NAME

-- Thống kê & tổ chức
FS_SALES_STAT     (ORDER_NO, SHOP_ID, BUYER_ID, SELLER_EMP_NO, ORDER_DATE, GROSS_AMT, STATUS)
FS_SHOP_HISTORY   (SHOP_ID, EFFECT_DATE, END_DATE, SUB_REGION, MAIN_REGION, MANAGER_EMP_NO)
FS_EMPLOYEE       (EMP_NO, EMP_NAME, EMAIL, STATUS)      -- STATUS >= 50: đã nghỉ

-- Batch & tìm kiếm
FS_COMMISSION_POLICY (EFFECTIVE_YM, CATEGORY, RATE)
FS_SETTLEMENT_SUM    (WORK_YM, SHOP_ID, GROSS_AMT, COMMISSION_AMT, NET_AMT)
FS_SETTLEMENT_DETAIL (WORK_YM, SHOP_ID, ORDER_NO, GROSS_AMT, COMMISSION_AMT)
FS_BATCH_CKPT        (JOB_NAME, LAST_SCANNED_TIMESTAMP)
FS_SIZE_DOC / FS_SIZE_DOC_HIS / FS_SIZE_CHUNK   -- Bảng size, versioned, để tìm kiếm
```

Gợi ý: bạn được tự điều chỉnh cột. Nhưng phải tự giải thích được vì sao thêm/bớt.

---

## Phần IV — Luật cứng áp cho MỌI chặng

Tái dùng đúng bộ khung ở Phần III của `GuildQuest` (Tx-Bean, Module DAO, SQL DB2, Batch). Ngoài ra:

1. Mọi `SELECT` kết thúc `WITH UR`. Cấm `NULLIF(':PARAM','')` trong `INSERT/UPDATE`.
2. `SELECT` thuần không mở transaction. Ghi từ 2 thao tác trở lên bắt buộc có đủ 3 nhánh begin/end/rollback.
3. Side-effect (mail, audit log) chạy **sau** `endTransaction()`.
4. Không nuốt exception, không trả `false`/list rỗng khi lỗi, luôn giữ `cause`.
5. **Không tin dữ liệu quyền từ client** (`role`, `shopId`, `deptScope`, `price`, `totalAmt`). Server tự tính lại.
6. Tiền tệ dùng `BigDecimal` (hoặc số nguyên đơn vị đồng), cấm `double`.
7. JSON trả về `camelCase`, tinh gọn, không nhét trùng dữ liệu.

---

## Phần V — Lộ trình 7 chặng

Mỗi chặng ghi: **FR** (yêu cầu chức năng), **BR** (luật nghiệp vụ), **AC** (tiêu chí nghiệm thu, tự viết test `MiniAssert` cho từng cái), rồi **Incident Kata**.

### Chặng 1: Catalog, SKU & Bẫy DB2

**File luyện:** `FSK0_0100.java`, `FSK0_0100_mod.java`, `FSUtil.java`, 3 file `.sql`.

**FR**
- FR1.1: Seller tạo sản phẩm nháp gồm thông tin chung + danh sách SKU (màu × size).
- FR1.2: Seller sửa sản phẩm: **thay toàn bộ** danh sách SKU nhưng không được làm mất tồn kho của SKU đã tồn tại.
- FR1.3: Truy vấn chi tiết sản phẩm (chỉ đọc), trả JSON gọn.
- FR1.4: Truy vấn danh sách có lọc động theo `category`, `priceFrom`, `priceTo`, `keyword`, danh sách `sizes`.

**BR**
- BR1.1: Mã sản phẩm `yyyyMMdd_xxx` sinh bằng `SerialNumber` (không `SELECT COUNT`).
- BR1.2: Giá > 0, tối đa 2 chữ số thập phân. `STOCK_QTY >= 0`.
- BR1.3: Mỗi cặp `(PRODUCT_ID, COLOR, SIZE_CODE)` là duy nhất.
- BR1.4: Sản phẩm `STATUS = DRAFT` mới cho sửa SKU; đã `PUBLISHED` chỉ được sửa giá/mô tả.
- BR1.5: Chỉ chủ shop của sản phẩm mới tạo/sửa (kiểm tra ở server).

**AC**
- AC1.1: Tạo 2 sản phẩm cùng lúc (2 thread) không trùng mã.
- AC1.2: Sửa SKU giữa chừng bị lỗi → dữ liệu cũ nguyên vẹn (test rollback).
- AC1.3: `queryProductDetail` không mở transaction (bật strict audit không báo).
- AC1.4: Để trống `priceTo` thì SQL động bỏ nguyên cụm điều kiện, không lỗi.

**Incident Kata #1 — `-302` & nuốt exception**
- *Tình huống:* `INSERT INTO FS_SKU` viết `NULLIF(':STOCK_QTY','')` khi form để trống ô tồn kho; hàm `checkProductExists(...)` bắt `Exception` rồi `return false`, kết quả là DB sập vẫn cho tạo trùng sản phẩm.
- *Yêu cầu:* Tự tái hiện lỗi, giải thích vì sao DB2 suy diễn kiểu sai, viết lại Java + SQL, và nêu hậu quả nghiệp vụ của việc `return false`.

---

### Chặng 2: Đặt hàng, Tồn kho & Idempotency (chặng quan trọng nhất)

**File luyện:** `FSO1_0100.java`, `FSO1_0100_mod.java`, `SQL_*.sql`, `FSO10100.js`.

**FR**
- FR2.1: Thêm/sửa/xóa giỏ hàng.
- FR2.2: Checkout: từ giỏ → tách thành **1 đơn / 1 shop**, giữ chỗ tồn kho, áp voucher, ghi đơn + dòng đơn.
- FR2.3: Thanh toán: ghi `FS_PAYMENT`, cập nhật `PAY_STATUS` của đơn.
- FR2.4: Hủy đơn chưa thanh toán: nhả tồn kho đã giữ.

**BR**
- BR2.1: Giá lấy **từ DB**, không nhận `unitPrice`/`totalAmt` từ client.
- BR2.2: Tồn khả dụng = `STOCK_QTY - RESERVED_QTY`. Không bao giờ để khả dụng < 0 dù nhiều người mua đồng thời.
- BR2.3: Voucher: còn hiệu lực theo ngày, `USED_COUNT < USAGE_LIMIT`, đơn đạt `MIN_ORDER_AMT`, mỗi người dùng 1 lần/voucher. Giảm tối đa bằng tổng tiền hàng.
- BR2.4: Đơn giữ hàng **15 phút** (`HOLD_EXPIRE_TIME`), quá hạn mà chưa thanh toán thì hết hiệu lực (batch ở chặng 7 xử lý).
- BR2.5: **Idempotency:** mọi request đặt hàng/thanh toán có `REQUEST_ID`. Gửi lại cùng `REQUEST_ID` trả đúng kết quả cũ, không tạo đơn/trừ tiền lần 2.
- BR2.6: Một giỏ có 3 shop → 3 đơn, **tất cả hoặc không gì** (1 transaction). Quyết định của bạn: nếu 1 SKU hết hàng thì cả giỏ fail hay chỉ shop đó? Phải ghi rõ lựa chọn và lý do.

**AC**
- AC2.1: 50 thread cùng mua SKU còn 10 cái → đúng 10 đơn thành công, tồn khả dụng = 0, không âm.
- AC2.2: Gửi 2 lần cùng `REQUEST_ID` → 1 đơn, 1 payment.
- AC2.3: Lỗi ở dòng đơn thứ 3 → giỏ, tồn kho, voucher đều về trạng thái ban đầu.
- AC2.4: Voucher còn 1 lượt, 2 người dùng cùng lúc → chỉ 1 người được.
- AC2.5: Gửi `totalAmt` giả từ client → bị bỏ qua, tổng tính lại từ DB.

**Gợi ý tư duy (không phải lời giải):** nghĩ về `UPDATE ... SET RESERVED_QTY = RESERVED_QTY + ? WHERE ... AND STOCK_QTY - RESERVED_QTY >= ?` và kiểm tra số dòng bị ảnh hưởng, so với đọc-rồi-ghi.

**Incident Kata #2 — Trừ kho âm & trừ tiền 2 lần**
- *Tình huống:* (a) Code đọc tồn bằng `SELECT`, kiểm tra `>= qty` ở Java rồi mới `UPDATE`. Black Friday bán âm 37 cái. (b) Người dùng bấm "Thanh toán" 2 lần do mạng chậm, bị trừ 2 lần. (c) `applyVoucher()` tự mở transaction riêng và commit trước khi `createOrder()` lỗi, voucher bị đốt mà không có đơn.
- *Yêu cầu:* Sửa cả 3. Với (c) gộp vào chung 1 `ds`, và giải thích vì sao không được lồng transaction.

---

### Chặng 3: Vòng đời đơn hàng — State Machine, Role Priority, Cache

**File luyện:** `FSF2_0100_mod.java`, `FSFlowControl.js`.

**Luồng mẫu (đặt trong `FS_FLOW_RULE`, **không hard-code trong Java/JS**):**
`100 Chờ thanh toán → 200 Đã thanh toán → 300 Shop đang chuẩn bị → 400 Đã bàn giao vận chuyển → 500 Đã giao → 900 Hoàn tất`; nhánh hủy: `100/200/300 → 990 Đã hủy`.

**FR**
- FR3.1: `getUserRoleTypes(user, order)` trả mảng role đã **sắp theo độ ưu tiên**.
- FR3.2: `getPermittedActions(...)` = giao `FS_FLOW_RULE ∩ FS_ROLE_PERM` theo bước hiện tại + role.
- FR3.3: `doTransition(orderNo, action)` kiểm tra hành động hợp lệ **ở server**, rồi chuyển `PROCESS_SEQ`.
- FR3.4: Cache cấu hình luồng và quyền (static `synchronizedMap`, TTL: quyền 2 phút, luồng 10 phút).
- FR3.5: JS `ACTION_REGISTRY` + `renderDetailButtons(actions)` + `dispatchAction()`.

**BR**
- BR3.1: Thứ tự ưu tiên role: `ADM_1` trước `CS_2, CS_1, WH_1, SEL_1, SEL_2, BUY_1`.
- BR3.2: Cấm fallback cứng kiểu `if (actions.isEmpty()) actions = defaultActions`.
- BR3.3: **Không `cache.put` khi query ném exception.**
- BR3.4: Mỗi lần chuyển bước phải kèm `processSeq` hiện tại client thấy; server so với DB để phát hiện **đơn đã bị người khác đổi** (optimistic lock).
- BR3.5: JS không được có `if (seq === '300')`. Mọi khác biệt do rule quyết định.

**AC**
- AC3.1: Thêm 1 bước mới chỉ bằng cách thêm dòng vào bảng rule, không sửa Java/JS.
- AC3.2: Hai người cùng bấm "Bàn giao vận chuyển" → 1 thắng, 1 nhận lỗi "đơn đã thay đổi".
- AC3.3: DB lỗi khi nạp cache → lần gọi sau thử lại DB, không đọc cache rác.
- AC3.4: Người vừa là `SEL_1` vừa là `BUY_1` của cùng đơn (mua shop của chính mình) → xử lý theo quy tắc bạn tự đặt, có test.

**Incident Kata #3 — Mất nút & kẹt bản nháp**
- *Tình huống:* (a) `ADM_1` có `["SEL_1","BUY_1","ADM_1"]` mở đơn mất sạch nút vì `ADM_1` nằm cuối mảng. (b) Request chuyển bước không gửi `processSeq`, backend fallback `"000"` rồi tưởng là tạo mới. (c) `confirmAndShip()` gọi `saveShippingInfo()` (transaction riêng) rồi mới `getFlowSetting()` lỗi, địa chỉ giao đã bị ghi nhưng đơn không chuyển bước.
- *Yêu cầu:* Sửa thứ tự ưu tiên, đọc `PROCESS_SEQ` từ DB khi thiếu, gộp vào 1 transaction.

---

### Chặng 4: Cô lập theo Shop, File ảnh/ZIP & Thông báo

**File luyện:** `FSS3_0100.java`, `FSS3_0200.java`, `FSS3_mod.java`, `FSUtil.java`, `FSS30100.js`.

**FR**
- FR4.1: Seller xem/sửa **chỉ** sản phẩm và đơn thuộc shop mình. `SEL_2` chỉ xử lý đơn, không đổi giá.
- FR4.2: Upload ảnh sản phẩm (tối đa 8 ảnh, `.jpg/.png`, ≤ 2MB mỗi ảnh). Lưu theo `FILE_ID`, giữ tên gốc ở `FILE_SHOW_NAME`.
- FR4.3: Seller tải ZIP toàn bộ ảnh của 1 sản phẩm (stream, không load hết vào RAM).
- FR4.4: Khi đơn chuyển sang `200` (đã thanh toán), gửi mail cho **3 nhóm** bằng 1 SQL `UNION ALL`: chủ shop, nhân viên shop phụ trách, CSKH trực của shop đó.

**BR**
- BR4.1: Chặn ở **cả** tầng hiển thị lẫn tầng ghi (`save`, `delete`, `upload`). Không có fallback "lấy shop mặc định của user".
- BR4.2: Kiểm tra magic bytes của ảnh, không tin phần mở rộng.
- BR4.3: Xóa file vật lý **chỉ khi** số tham chiếu trong DB về 0.
- BR4.4: Tên file trong ZIP trùng nhau thì thêm `_1`, `_2`. Header tên file encode đúng để tiếng Việt có dấu không bể.
- BR4.5: Shop `S0099` dùng mã quản lý `'00200'`, các shop khác `'00100'` (đưa vào SQL, không đưa vào Java).
- BR4.6: Gửi mail theo lô ≤ 500 người nhận, **sau commit**.

**AC**
- AC4.1: Seller shop A gọi API sửa sản phẩm shop B (đổi `productId` trong request) → bị từ chối ở server.
- AC4.2: 2 sản phẩm cùng upload `ao-so-mi.jpg`, xóa ảnh ở sản phẩm 1 → ảnh sản phẩm 2 vẫn còn.
- AC4.3: Upload file `.exe` đổi tên thành `.jpg` → bị từ chối.
- AC4.4: Một người thuộc cả 3 nhóm nhận mail đúng 1 lần (nghĩ xem `UNION ALL` có đủ không, cần xử lý gì).
- AC4.5: Giả lập lỗi gửi mail → đơn vẫn đã chuyển bước, lỗi mail được ghi log, không rollback đơn.

**Incident Kata #4 — Xóa nhầm file & JS báo thành công giả**
- *Tình huống:* (a) Path lưu theo tên gốc nên shop A xóa `map.jpg` làm shop B mất ảnh. (b) JS gọi `/ship` bị lỗi 500 trả HTML, `.catch()` lại hiện "Thành công!" và quay về danh sách.
- *Yêu cầu:* Chốt thiết kế path theo `FILE_ID`, thêm kiểm tra `!res.ok` trước khi parse JSON, thay "thành công giả" bằng popup `Thử lại / Hủy`.

---

### Chặng 5: Đổi trả & Hoàn tiền — Observer vs Owner, Ủy quyền

**File luyện:** `FSR4_0900.java`, `FSR4_0400.java`, JSP/CSS/JS, `FSR4_mod.java`.

**FR**
- FR5.1: Buyer tạo yêu cầu đổi trả cho **từng dòng hàng** trong đơn đã giao.
- FR5.2: Danh sách xử lý có 2 mode: `STANDARD` (yêu cầu mới) và `ARCHIVE` (đơn đã giao trước mốc chính sách mới, hậu tố `_LG`).
- FR5.3: `CS_1` **xem được tất cả** yêu cầu, nhưng chỉ `ASSIGNEE_EMP_NO` được gán mới **duyệt/từ chối**.
- FR5.4: Gán người duyệt thay (`doCheckDelegate`, `doAssignDelegate`).
- FR5.5: Popup ủy quyền (modal) + popup xác nhận chồng lên trên (stacked modal).

**BR**
- BR5.1: Chỉ đổi trả trong 7 ngày kể từ ngày giao; mỗi dòng hàng tối đa 1 yêu cầu đang xử lý.
- BR5.2: Backend gắn `IS_ASSIGNED_ASSESSOR = '1'/'0'` và **khóa `approve`/`reject` theo DB**, không theo cờ client gửi.
- BR5.3: Người duyệt thay phải là nhân viên nội bộ, `STATUS < 50`.
- BR5.4: Nếu người được gán đã nghỉ (`STATUS >= 50`) thì CS_2 được phép gán lại; không cho **gỡ** ủy quyền nếu người gốc đã nghỉ.
- BR5.5: Gán ủy quyền cập nhật `FS_RETURN_REQ` và upsert `FS_RETURN_FIELD` trong 1 transaction.
- BR5.6: Hoàn tiền không vượt số tiền đã thanh toán của dòng hàng (tính cả voucher đã chia theo tỷ lệ).
- BR5.7: Duyệt hoàn tiền thì nhập lại tồn kho **chỉ khi** lý do là "giao nhầm/lỗi", không nhập nếu "hàng đã mặc".
- CSS: tương thích Tailwind v2, không dùng `bg-emerald-*`, `bg-slate-*`, `shadow-xs`.

**AC**
- AC5.1: `CS_1` không được gán gọi `approve` bằng Postman → từ chối.
- AC5.2: Gán người đã nghỉ → từ chối với thông báo rõ.
- AC5.3: Popup Confirm luôn nổi trên `#delegateModal` (z-index đúng, đóng Confirm không làm mất modal dưới).
- AC5.4: Đơn có voucher 100k chia cho 2 món, hoàn 1 món → số tiền hoàn tính đúng, có test làm tròn.

**Incident Kata #5 — Số liệu to-do sai & hậu tố lệch**
- *Tình huống:* (a) SQL đếm việc cần xử lý chỉ `GROUP BY PROCESS_ID` nên các yêu cầu do chủ đơn tự xử lý (`PROCESS_ID=''`, `RECEIVER_NO` có mã) rơi vào nhóm rỗng và hiện `0`. (b) SQL lọc `%_OLD` trong khi Java ghi `_LG`.
- *Yêu cầu:* Viết lại bằng CTE + `CASE` gán đúng `EMP_NO` cho cả 3 loại đối tượng (người được gán, người nhận thay, tự xử lý), lọc rỗng/`NULL`, chuẩn hóa hậu tố.

---

### Chặng 6: Dashboard Doanh Thu, Effective-Date & Excel

**File luyện:** `FSD5_0200.java`, `FSD5_0200_mod.java`, `FSD50210.jsp`, `FSD50220.jsp`, `preview.html` + `mock_data.js`, `data_service.js`, `dashboard.js`.

**FR**
- FR6.1: Dashboard doanh thu theo khoảng ngày, drill-down 4 cấp: `Miền → Vùng → Shop → Đơn hàng`.
- FR6.2: Seller chỉ thấy shop mình; `CS_2` thấy theo vùng; `ADM_1` thấy toàn sàn. **Phạm vi do server tính từ `UserObject`.**
- FR6.3: Xuất Excel 14 cột (mã đơn, mã người mua, shop, vùng, ngày, tiền hàng, giảm giá, phí ship, hoa hồng, ...).
- FR6.4: Trang xem trước chạy được bằng `preview.html` không cần server.

**BR**
- BR6.1: Khoảng lọc tối đa **12 tháng**, dùng `Calendar` + `SimpleDateFormat.setLenient(false)`.
- BR6.2: Mỗi `ORDER_NO` đếm đúng 1 lần, kể cả khi `SELLER_EMP_NO == BUYER_ID` (shop tự mua của chính mình) hoặc khi 1 người có 2 vai trò.
- BR6.3: Tra vùng của shop theo `EFFECT_DATE <= ORDER_DATE AND VALUE(END_DATE,'9999-01-01') > ORDER_DATE`, nối qua `SUB_REGION`.
- BR6.4: Excel: cột mã đơn và mã người mua dùng định dạng Text `@` để giữ số `0` đầu. 0 bản ghi vẫn xuất file có dòng tiêu đề.
- BR6.5: JS tách 3 lớp `mock_data → data_service → dashboard`, UI không gọi thẳng mock.

**AC**
- AC6.1: Lọc 13 tháng → báo lỗi ở **cả** frontend và backend.
- AC6.2: Shop đổi vùng giữa kỳ: đơn trước ngày đổi tính vào vùng cũ, sau ngày đổi tính vùng mới.
- AC6.3: Mở Excel thấy mã `000123` không bị đổi thành `123`.
- AC6.4: Sửa `deptScope`/`shopId` trong request → kết quả không đổi.

**Incident Kata #6 — Mất vùng sau khi tổ chức đổi cấu trúc**
- *Tình huống:* Từ `2026-12-03`, toàn bộ dòng `MAIN_REGION` bị đóng `END_DATE` và mapping chuyển sang `SUB_REGION`, đơn mới tạo ra vùng rỗng. Controller còn tin `deptScope` do trình duyệt gửi.
- *Yêu cầu:* Sửa JOIN qua `SUB_REGION` kèm kiểm tra hiệu lực ngày, và tính lại `deptScope` hoàn toàn từ `UserObject` phía server.

---

### Chặng 7: Batch — Nhả hàng giữ chỗ, Đối soát thanh toán, Tính hoa hồng

**File luyện:** `HoldReleaseBatch`, `PaymentReconcileBatch`, `FSB6_B100` (+ `FSB6_B100Check`), file `.sh` wrapper.

**Batch A — `HoldReleaseBatch`** (chạy mỗi 5 phút)
- Quét đơn `STATUS=100` và `HOLD_EXPIRE_TIME < now`, chuyển `990`, nhả `RESERVED_QTY`, hoàn voucher. Mỗi đơn **1 transaction riêng** (1 đơn lỗi không kéo cả mẻ).
- Đếm bằng `CountManager`, lỗi ghi `ErrorLog`, `ExitCode=-1` nếu có lỗi.

**Batch B — `PaymentReconcileBatch`** (cuối ngày)
- Đối soát với file đối tác cổng thanh toán (CSV giả lập) theo `DELTA` (đọc checkpoint) hoặc `FULL` (qua `args[]`).
- Đối soát 3 chiều: `FS_PAYMENT` ↔ file đối tác ↔ `FS_ORDER.PAY_STATUS`. Lệch thì ghi `ErrorLog`, không tự sửa.
- `printExitCode(getExitCode())` luôn nằm trong `finally`.

**Batch C — `FSB6_B100` tính quyết toán shop theo tháng**
- Quy chế hoa hồng đổi từ `EFFECTIVE_YM = "202611"`: trước đó `GROSS × RATE`, từ đó tính trên `NET = GROSS - tiền hoàn` và lọc theo danh mục bằng `Set<String>`.
- `FSB6_B100Check` dùng `MiniAssert` so sánh output `OLD vs NEW` (gồm cả case danh sách rỗng, đơn hoàn toàn bộ, voucher chia tỷ lệ).

**BR chung**
- BR7.1: `DELTA` là mặc định, `FULL` chỉ khi truyền cờ rõ ràng. **Chạy bù `FULL` không được ghi đè checkpoint.**
- BR7.2: Cặp `delete + insert` của quyết toán nằm trong **1 transaction**; chạy lại cùng `WORK_YM` phải ra cùng kết quả (idempotent).
- BR7.3: Lỗi phải `throw` lên để `ExitCode=-1`, cấm chỉ `log.fatal` rồi đi tiếp.

**AC**
- AC7.1: Chạy `HoldReleaseBatch` 2 lần liên tiếp → lần 2 không đổi gì.
- AC7.2: Giả lập lỗi ở đơn thứ 3 trong 10 đơn → 9 đơn xử lý xong, 1 đơn vào `ErrorLog`, `ExitCode=-1`.
- AC7.3: Chạy `FSB6_B100` cho `202610` và `202611` → ra 2 công thức khác nhau, test chứng minh.
- AC7.4: Chạy lại `202611` 3 lần → tổng không nhân đôi.

**Incident Kata #7 — Checkpoint lệch & nuốt lỗi**
- *Tình huống:* Chạy bù dữ liệu cũ quên cờ `FULL` nên checkpoint bị kéo lùi; ở batch quyết toán, `insertDetail` chỉ `log.fatal` mà không throw, và `delete + insert` không có transaction nên shop mất toàn bộ chi tiết quyết toán tháng đó.
- *Yêu cầu:* Tách logic không ghi checkpoint khi backfill `FULL`, bọc `delete + insert` trong 1 transaction atomic, rethrow để `ExitCode=-1`.

---

### Chặng Bonus: Tìm kiếm sản phẩm & Bảng size (Pure Java 7)

- Tạo bảng hướng dẫn size dạng PDF, lưu versioned `{DOC_ID}_v{VER}_{FILENAME}`, kiểm tra magic bytes `%PDF-`, cập nhật Master + History trong 1 transaction.
- Tự viết tìm kiếm **TF-IDF/BM25** trên chunk + từ điển đồng nghĩa (`áo thun` = `t-shirt` = `áo phông`) + snippet có `<mark>`.
- AC: tìm "áo phông oversize" ra đúng tài liệu có "t-shirt form rộng"; stream `inline` (xem) và `attachment` (tải) khác nhau.

---

## Phần VI — Nhịp luyện đề xuất

| Tuần | Chặng | Ghi chú |
|---|---|---|
| 1 | 1 + Kata #1 | Làm quen khung, chưa cần hoàn hảo |
| 2–3 | **2 + Kata #2** | Dành gấp đôi thời gian. Đây là chặng cốt lõi |
| 4 | 3 + Kata #3 | |
| 5 | 4 + Kata #4 | |
| 6 | 5 + Kata #5 | |
| 7 | 6 + Kata #6 | |
| 8 | 7 + Kata #7 (+ Bonus) | |

**Mỗi buổi 90 phút:**
1. **45 phút code chay:** tắt autocomplete AI, tự viết theo FR/BR, chạy test.
2. **25 phút Incident Kata:** cố tình viết bản lỗi trước, tự bắt lỗi, rồi sửa.
3. **20 phút review:** đưa code cho AI với yêu cầu *"chỉ chỉ ra lỗi và thiếu sót, không sửa hộ"*.

**Checklist tự chấm trước khi review:**
- [ ] Mọi `SELECT` có `WITH UR`?
- [ ] Có `SELECT` nào lỡ mở transaction?
- [ ] Có chỗ nào tin dữ liệu quyền/giá từ client?
- [ ] Có `catch` nào nuốt lỗi?
- [ ] Side-effect đã nằm sau `endTransaction()`?
- [ ] Có test cho trường hợp rỗng, trùng, đồng thời?
- [ ] Tiền có dùng `BigDecimal`?

---

## Phần VII — Lưu ý với Mini-eBAF Engine

`InMemoryDbEngine` chỉ hỗ trợ tập SQL giới hạn. Khi làm chặng 2, 5, 6 bạn sẽ cần thêm vào engine (tự làm cũng là bài luyện):
- `UPDATE ... SET COL = COL + ?` (biểu thức số học trong `SET`) và trả về **số dòng bị ảnh hưởng** (chặng 2 phụ thuộc điều này).
- `WITH` (CTE) cho Kata #5.
- `GROUP BY` kèm `SUM`/`COUNT(DISTINCT ...)` cho chặng 6.

Nếu thấy việc mở rộng engine quá tốn thời gian, dùng phương án `H2Db2Executor` (`jdbc:h2:mem:...;MODE=DB2`) đã nêu trong thiết kế repo.