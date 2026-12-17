package com.practice.fs.web;

import com.practice.ebaf.auth.UserObject;
import com.practice.ebaf.bean.UCBean;
import com.practice.ebaf.db.DataSourceHandle;
import com.practice.ebaf.db.H2Db2Executor;
import com.practice.ebaf.db.SqlEngine;
import com.practice.fs.sys.SYS_0000;
import com.practice.fs.sys.SYS_0000_mod;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ngữ cảnh ứng dụng giữ SqlEngine, registry các UCBean và tiện ích nạp UserObject từ DB.
 */
public final class AppContext {

    public static final String SESSION_USER_KEY = "EBAF_USER_OBJECT";
    private static final ConcurrentHashMap<String, UCBean> UC_REGISTRY =
            new ConcurrentHashMap<String, UCBean>();

    private static volatile SqlEngine sqlEngine;
    private static volatile boolean initialized;

    private AppContext() {
    }

    public static synchronized void initDefault() {
        if (initialized) {
            return;
        }
        H2Db2Executor engine = new H2Db2Executor();
        engine.executeScript("db/schema.sql");
        engine.executeScript("db/seed.sql");
        sqlEngine = engine;
        register("SYS_0000", new SYS_0000());
        initialized = true;
    }

    public static SqlEngine getSqlEngine() {
        if (!initialized) {
            initDefault();
        }
        return sqlEngine;
    }

    public static void register(String ucCode, UCBean bean) {
        UC_REGISTRY.put(ucCode, bean);
    }

    public static UCBean resolveBean(String ucCode) {
        if (ucCode == null || ucCode.trim().isEmpty()) {
            return null;
        }
        String code = ucCode.trim();
        UCBean registered = UC_REGISTRY.get(code);
        if (registered != null) {
            return registered;
        }
        // Tự tìm theo quy ước com.practice.fs.<prefix>.<Code> (vd: FSK0_0100 -> com.practice.fs.fsk0.FSK0_0100)
        int underscore = code.indexOf('_');
        if (underscore <= 0) {
            return null;
        }
        String prefix = code.substring(0, underscore).toLowerCase();
        String className = "com.practice.fs." + prefix + "." + code;
        try {
            Class<?> clazz = Class.forName(className);
            Object instance = clazz.getDeclaredConstructor().newInstance();
            if (instance instanceof UCBean) {
                UCBean bean = (UCBean) instance;
                UC_REGISTRY.putIfAbsent(code, bean);
                return bean;
            }
            return null;
        } catch (ClassNotFoundException e) {
            return null;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to instantiate UCBean " + className, e);
        }
    }

    public static UserObject loadUserFromDb(String empNo) {
        SqlEngine engine = getSqlEngine();
        DataSourceHandle ds = new DataSourceHandle(engine);
        SYS_0000_mod mod = new SYS_0000_mod();

        Map<String, Object> emp = ds.selectOne(
                "com.practice.fs.sys.SYS_0000_mod.SQL_FIND_EMPLOYEE",
                Collections.<String, Object>singletonMap("EMP_NO", empNo));
        if (emp == null) {
            return null;
        }

        List<Map<String, Object>> roleRows = mod.findUserRoles(ds, empNo);
        Set<String> roles = new LinkedHashSet<String>();
        Set<String> shopIds = new LinkedHashSet<String>();
        for (int i = 0; i < roleRows.size(); i++) {
            Map<String, Object> r = roleRows.get(i);
            Object roleType = r.get("ROLE_TYPE");
            Object shopId = r.get("SHOP_ID");
            if (roleType != null) {
                roles.add(String.valueOf(roleType));
            }
            if (shopId != null) {
                shopIds.add(String.valueOf(shopId));
            }
        }

        String subRegion = null;
        String mainRegion = null;
        List<Map<String, Object>> regions = mod.findUserRegions(ds, empNo);
        if (!regions.isEmpty()) {
            Object sr = regions.get(0).get("SUB_REGION");
            Object mr = regions.get(0).get("MAIN_REGION");
            subRegion = sr == null ? null : String.valueOf(sr);
            mainRegion = mr == null ? null : String.valueOf(mr);
        }

        return new UserObject(
                String.valueOf(emp.get("EMP_NO")),
                String.valueOf(emp.get("EMP_NAME")),
                String.valueOf(emp.get("EMAIL")),
                roles,
                shopIds,
                subRegion,
                mainRegion);
    }

    public static int countFsTables() {
        DataSourceHandle ds = new DataSourceHandle(getSqlEngine());
        Map<String, Object> row = ds.selectOne(
                "com.practice.fs.sys.SYS_0000_mod.SQL_COUNT_TABLES",
                Collections.<String, Object>emptyMap());
        if (row == null || row.get("TABLE_CNT") == null) {
            return 0;
        }
        return ((Number) row.get("TABLE_CNT")).intValue();
    }
}
