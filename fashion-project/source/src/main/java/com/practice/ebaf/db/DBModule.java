package com.practice.ebaf.db;

/**
 * Lớp cha cho các DAO module (*_mod).
 * Mọi thao tác DB dùng chung DataSourceHandle (ds) truyền từ UCBean/BatchBean,
 * không tự mở hoặc commit transaction bên trong module.
 */
public abstract class DBModule {

    protected String getSqlKey(String sqlName) {
        return getClass().getName() + "." + sqlName;
    }
}
