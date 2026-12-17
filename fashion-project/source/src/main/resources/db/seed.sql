-- Seed Data nền & các ngoại lệ cố tình gài sẵn theo plan.md

-- 1. Nhân viên & Người dùng (STATUS >= 50 là đã nghỉ)
MERGE INTO FS_EMPLOYEE (EMP_NO, EMP_NAME, EMAIL, STATUS) KEY (EMP_NO) VALUES
    ('EMP_BUY1', 'Nguyen Van Mua',      'buyer1@fs.local',   10),
    ('EMP_SEL1', 'Tran Chu Shop A',     'sellerA@fs.local',  10),
    ('EMP_SEL2', 'Le Nhan Vien Shop A', 'staffA@fs.local',   10),
    ('EMP_CS1',  'Pham CSKH Truc',      'cs1@fs.local',      10),
    ('EMP_CS2',  'Hoang Truong CSKH',   'cs2@fs.local',      10),
    ('EMP_WH1',  'Do Kho Van Chuyen',   'wh1@fs.local',      10),
    ('EMP_ADM1', 'Vu Quan Tri San',     'admin@fs.local',    10),
    ('EMP_M099', 'Quan Ly Shop S0099',  'm099@fs.local',     10),
    ('EMP_OLD',  'Nhan Vien Da Nghi',   'old@fs.local',      90);

-- 2. Lịch sử tổ chức Shop (có đổi vùng và shop chính hãng S0099)
MERGE INTO FS_SHOP_HISTORY (SHOP_ID, EFFECT_DATE, END_DATE, SUB_REGION, MAIN_REGION, MANAGER_EMP_NO) KEY (SHOP_ID, EFFECT_DATE) VALUES
    ('S0001', DATE '2026-01-01', DATE '2026-10-01', 'HN_OLD',  'NORTH', 'EMP_SEL1'),
    ('S0001', DATE '2026-10-01', DATE '2026-12-03', 'HN_NEW',  'NORTH', 'EMP_SEL1'),
    ('S0001', DATE '2026-12-03', NULL,              'HN_SUB',  'NONE',  'EMP_SEL1'),
    ('S0002', DATE '2026-01-01', NULL,              'HCM_SUB', 'SOUTH', 'EMP_SEL2'),
    ('S0099', DATE '2026-01-01', NULL,              'FLAG_SUB','NORTH', 'EMP_M099');

-- 3. Phân quyền user (đủ 7 ROLE_TYPE, bao gồm user kiêm SEL_1 shop A và BUY_1 shop B, và ngoại lệ S0099)
MERGE INTO FS_USER_ROLE (EMP_NO, ROLE_TYPE, SHOP_ID, TITLE_CODE, EFFECT_DATE, END_DATE) KEY (EMP_NO, ROLE_TYPE, SHOP_ID, EFFECT_DATE) VALUES
    ('EMP_BUY1', 'BUY_1', 'ALL',   NULL,    DATE '2026-01-01', NULL),
    ('EMP_SEL1', 'SEL_1', 'S0001', '00100', DATE '2026-01-01', NULL),
    ('EMP_SEL1', 'BUY_1', 'S0002', NULL,    DATE '2026-01-01', NULL),
    ('EMP_SEL2', 'SEL_2', 'S0001', '00100', DATE '2026-01-01', NULL),
    ('EMP_CS1',  'CS_1',  'S0001', '00100', DATE '2026-01-01', NULL),
    ('EMP_CS2',  'CS_2',  'ALL',   '00100', DATE '2026-01-01', NULL),
    ('EMP_WH1',  'WH_1',  'ALL',   '00100', DATE '2026-01-01', NULL),
    ('EMP_ADM1', 'ADM_1', 'ALL',   '00100', DATE '2026-01-01', NULL),
    ('EMP_M099', 'SEL_1', 'S0099', '00200', DATE '2026-01-01', NULL);

-- 4. Luồng trạng thái đơn hàng mẫu (dữ liệu cho Chặng 3)
MERGE INTO FS_FLOW_RULE (PROCESS_ID, PROCESS_SEQ, ACTION, NXT_SEQ, IS_NOTIFY, NEXT_ROLE) KEY (PROCESS_ID, PROCESS_SEQ, ACTION) VALUES
    ('ORDER_FLOW', '100', 'PAY',          '200', 'Y', 'SEL_1'),
    ('ORDER_FLOW', '100', 'CANCEL',       '990', 'N', NULL),
    ('ORDER_FLOW', '200', 'PREPARE',      '300', 'N', 'SEL_1'),
    ('ORDER_FLOW', '200', 'CANCEL',       '990', 'N', NULL),
    ('ORDER_FLOW', '300', 'HANDOVER_WH',  '400', 'N', 'WH_1'),
    ('ORDER_FLOW', '300', 'CANCEL',       '990', 'N', NULL),
    ('ORDER_FLOW', '400', 'DELIVER',      '500', 'N', 'BUY_1'),
    ('ORDER_FLOW', '500', 'COMPLETE',     '900', 'N', NULL);

-- 5. Ma trận quyền hành động theo vai trò (dữ liệu cho Chặng 3)
MERGE INTO FS_ROLE_PERM (PROCESS_ID, PROCESS_SEQ, ROLE_TYPE, ACTION) KEY (PROCESS_ID, PROCESS_SEQ, ROLE_TYPE, ACTION) VALUES
    ('ORDER_FLOW', '100', 'BUY_1', 'PAY'),
    ('ORDER_FLOW', '100', 'BUY_1', 'CANCEL'),
    ('ORDER_FLOW', '100', 'ADM_1', 'CANCEL'),
    ('ORDER_FLOW', '200', 'SEL_1', 'PREPARE'),
    ('ORDER_FLOW', '200', 'SEL_2', 'PREPARE'),
    ('ORDER_FLOW', '200', 'SEL_1', 'CANCEL'),
    ('ORDER_FLOW', '200', 'CS_2',  'CANCEL'),
    ('ORDER_FLOW', '200', 'ADM_1', 'CANCEL'),
    ('ORDER_FLOW', '300', 'SEL_1', 'HANDOVER_WH'),
    ('ORDER_FLOW', '300', 'SEL_2', 'HANDOVER_WH'),
    ('ORDER_FLOW', '300', 'CS_2',  'CANCEL'),
    ('ORDER_FLOW', '300', 'ADM_1', 'CANCEL'),
    ('ORDER_FLOW', '400', 'WH_1',  'DELIVER'),
    ('ORDER_FLOW', '400', 'ADM_1', 'DELIVER'),
    ('ORDER_FLOW', '500', 'BUY_1', 'COMPLETE'),
    ('ORDER_FLOW', '500', 'ADM_1', 'COMPLETE');

-- 6. Voucher mẫu & Chính sách hoa hồng
MERGE INTO FS_VOUCHER (VOUCHER_CODE, SHOP_ID, VOUCHER_TYPE, VALUE_AMT, MIN_ORDER_AMT, EFFECT_DATE, END_DATE, USAGE_LIMIT, USED_COUNT) KEY (VOUCHER_CODE) VALUES
    ('FS100K', NULL, 'FIXED', 100000.00, 300000.00, DATE '2026-01-01', DATE '2027-12-31', 100, 0),
    ('LAST1',  NULL, 'FIXED',  50000.00, 100000.00, DATE '2026-01-01', DATE '2027-12-31',   1, 0);

MERGE INTO FS_COMMISSION_POLICY (EFFECTIVE_YM, CATEGORY, RATE) KEY (EFFECTIVE_YM, CATEGORY) VALUES
    ('202610', 'TOPS',    0.0800),
    ('202610', 'BOTTOMS', 0.0800),
    ('202611', 'TOPS',    0.1000),
    ('202611', 'BOTTOMS', 0.0900);

MERGE INTO FS_BATCH_CKPT (JOB_NAME, LAST_SCANNED_TIMESTAMP) KEY (JOB_NAME) VALUES
    ('PaymentReconcileBatch', TIMESTAMP '2026-12-16 00:00:00');
