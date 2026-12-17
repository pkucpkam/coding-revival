package com.practice.fs.sys;

import com.practice.ebaf.db.DBModule;
import com.practice.ebaf.db.DataSourceHandle;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Module DAO mẫu cho kiểm tra sức khỏe hệ thống & dữ liệu nền.
 * Quy ước: mọi SELECT đi qua ds, không tự mở transaction trong module.
 */
public class SYS_0000_mod extends DBModule {

    public int countEmployees(DataSourceHandle ds) {
        Map<String, Object> row = ds.selectOne(
                getSqlKey("SQL_COUNT_SEED"),
                Collections.<String, Object>emptyMap());
        if (row == null || row.get("EMP_COUNT") == null) {
            return 0;
        }
        return ((Number) row.get("EMP_COUNT")).intValue();
    }

    public List<Map<String, Object>> listEmployees(DataSourceHandle ds) {
        return ds.selectList(
                getSqlKey("SQL_LIST_EMPLOYEES"),
                Collections.<String, Object>emptyMap());
    }

    public List<Map<String, Object>> findUserRoles(DataSourceHandle ds, String empNo) {
        return ds.selectList(
                getSqlKey("SQL_USER_ROLES"),
                Collections.<String, Object>singletonMap("EMP_NO", empNo));
    }

    public List<Map<String, Object>> findUserRegions(DataSourceHandle ds, String empNo) {
        return ds.selectList(
                getSqlKey("SQL_USER_REGION"),
                Collections.<String, Object>singletonMap("EMP_NO", empNo));
    }
}
