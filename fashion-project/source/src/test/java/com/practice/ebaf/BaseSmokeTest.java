package com.practice.ebaf;

import com.practice.ebaf.auth.UserObject;
import com.practice.ebaf.batch.BatchBean;
import com.practice.ebaf.bean.UCRequest;
import com.practice.ebaf.bean.UCResponse;
import com.practice.ebaf.db.DataSourceHandle;
import com.practice.ebaf.db.H2Db2Executor;
import com.practice.ebaf.db.SqlEngine;
import com.practice.ebaf.db.SqlLoader;
import com.practice.ebaf.db.SqlValidationException;
import com.practice.ebaf.db.TxAuditGuard;
import com.practice.ebaf.test.MiniAssert;
import com.practice.ebaf.util.SerialNumber;
import com.practice.fs.common.FSUtil;
import com.practice.fs.sys.SYS_0000;
import com.practice.fs.web.AppContext;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Smoke test kiểm tra toàn bộ src base trước khi code nghiệp vụ Chặng 1.
 */
public class BaseSmokeTest {

    @BeforeClass
    public static void setupDatabase() {
        AppContext.initDefault();
    }

    @Test
    public void testSchemaAndSeedLoaded() {
        int tableCount = AppContext.countFsTables();
        MiniAssert.assertEquals(24L, tableCount, "Phải khởi tạo đủ 24 bảng FS_*");

        UserObject flagshipUser = AppContext.loadUserFromDb("EMP_M099");
        MiniAssert.assertNotNull(flagshipUser, "Phải tồn tại tài khoản quản lý shop S0099");
        MiniAssert.assertTrue(flagshipUser.ownsShop("S0099"), "EMP_M099 phải quản lý shop S0099");

        UserObject dualRoleUser = AppContext.loadUserFromDb("EMP_SEL1");
        MiniAssert.assertNotNull(dualRoleUser, "Phải tồn tại EMP_SEL1");
        MiniAssert.assertTrue(dualRoleUser.hasRole("SEL_1"), "EMP_SEL1 phải có role SEL_1");
        MiniAssert.assertTrue(dualRoleUser.hasRole("BUY_1"), "EMP_SEL1 phải kiêm role BUY_1");
    }

    @Test
    public void testSqlValidatorRejectsViolations() {
        MiniAssert.assertThrows(SqlValidationException.class, new Runnable() {
            @Override
            public void run() {
                SqlLoader.prepareFromRaw(
                        "BAD_SELECT",
                        "SELECT EMP_NO FROM FS_EMPLOYEE",
                        Collections.<String, Object>emptyMap());
            }
        }, "SELECT thiếu WITH UR phải bị chặn");

        MiniAssert.assertThrows(SqlValidationException.class, new Runnable() {
            @Override
            public void run() {
                SqlLoader.prepareFromRaw(
                        "BAD_INSERT",
                        "INSERT INTO FS_SKU (SKU_ID, STOCK_QTY) VALUES ('S1', NULLIF(':STOCK_QTY',''))",
                        Collections.<String, Object>singletonMap("STOCK_QTY", "10"));
            }
        }, "NULLIF(':PARAM','') trong INSERT phải bị chặn");

        SqlLoader.PreparedSql dynamicSql = SqlLoader.prepareFromRaw(
                "DYNAMIC_OK",
                "SELECT EMP_NO FROM FS_EMPLOYEE WHERE 1=1 /*#IF EMP_NO*/ AND EMP_NO = :EMP_NO /*#ENDIF*/ WITH UR",
                Collections.<String, Object>singletonMap("EMP_NO", ""));
        MiniAssert.assertFalse(
                dynamicSql.getJdbcSql().contains("EMP_NO = ?"),
                "Block #IF rỗng phải được bỏ hẳn khỏi câu SQL");
        MiniAssert.assertEquals(0L, dynamicSql.getParameters().size(), "Không còn parameter bind khi bỏ block");
    }

    @Test
    public void testStrictReadOnlyAuditAndReferenceUcBean() {
        SqlEngine engine = AppContext.getSqlEngine();
        final DataSourceHandle ds = new DataSourceHandle(engine);
        TxAuditGuard.enableStrictReadOnlyAudit();
        try {
            MiniAssert.assertThrows(IllegalStateException.class, new Runnable() {
                @Override
                public void run() {
                    ds.beginTransaction();
                }
            }, "Strict read-only audit phải chặn beginTransaction()");

            UserObject user = AppContext.loadUserFromDb("EMP_ADM1");
            SYS_0000 bean = new SYS_0000();
            UCResponse resp = bean.execute(
                    new UCRequest("ping", user, Collections.<String, String>emptyMap(), null),
                    engine);
            MiniAssert.assertEquals(200L, resp.getStatus(), "UCBean mẫu phải trả 200");
            @SuppressWarnings("unchecked")
            Map<String, Object> body = (Map<String, Object>) resp.getJsonBody();
            MiniAssert.assertEquals(Boolean.TRUE, body.get("ok"), "Response ok=true");
            MiniAssert.assertEquals(Integer.valueOf(9), body.get("employeeCount"), "Phải có 9 nhân viên seed");
        } finally {
            TxAuditGuard.disableStrictReadOnlyAudit();
            TxAuditGuard.clearThread();
        }
    }

    @Test
    public void testSerialNumberConcurrentUniqueness() throws Exception {
        SerialNumber.resetForTest();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        try {
            List<Callable<String>> tasks = new ArrayList<Callable<String>>();
            for (int i = 0; i < 10; i++) {
                tasks.add(new Callable<String>() {
                    @Override
                    public String call() {
                        return SerialNumber.nextIdForDate("20261218");
                    }
                });
            }
            List<Future<String>> futures = pool.invokeAll(tasks);
            Set<String> unique = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
            for (int i = 0; i < futures.size(); i++) {
                unique.add(futures.get(i).get());
            }
            MiniAssert.assertEquals(10L, unique.size(), "10 thread sinh SerialNumber phải ra 10 mã khác nhau");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void testBatchBeanExitCodeAndUtils() {
        BatchBean okBatch = new BatchBean() {
            @Override
            protected void runBatch(String[] args, SqlEngine engine) {
                getCountManager().increment("READ");
                getCountManager().increment("SUCCESS");
            }
        };
        int codeOk = okBatch.execute(new String[]{"DELTA"}, new H2Db2Executor());
        MiniAssert.assertEquals(0L, codeOk, "Batch thành công phải trả ExitCode=0");

        BatchBean errBatch = new BatchBean() {
            @Override
            protected void runBatch(String[] args, SqlEngine engine) {
                throw new IllegalStateException("Simulated batch error");
            }
        };
        int codeErr = errBatch.execute(new String[]{"DELTA"}, new H2Db2Executor());
        MiniAssert.assertEquals(-1L, codeErr, "Batch lỗi phải trả ExitCode=-1");

        MiniAssert.assertEquals(new BigDecimal("125000.00"), FSUtil.money("125000"), "BigDecimal scale 2");
        MiniAssert.assertTrue(FSUtil.isPdf("%PDF-1.4 sample".getBytes()), "Nhận diện magic bytes PDF");
        MiniAssert.assertFalse(FSUtil.isJpegOrPng("MZ_FAKE_EXE".getBytes()), "Từ chối non-image magic bytes");
    }
}
