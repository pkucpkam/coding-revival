package com.practice.ebaf.db;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

/**
 * Giao diện thực thi SQL cho mini-eBAF (có thể cài bằng H2Db2Executor hoặc InMemoryDbEngine).
 */
public interface SqlEngine {

    Connection openConnection();

    List<Map<String, Object>> selectList(Connection conn, SqlLoader.PreparedSql prepared);

    int executeUpdate(Connection conn, SqlLoader.PreparedSql prepared);

    void executeScript(String classpathResource);
}
