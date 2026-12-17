package com.practice.ebaf.db;

import org.h2.tools.RunScript;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Executor SQL chạy trên H2 ở chế độ tương thích DB2 (MODE=DB2).
 */
public class H2Db2Executor implements SqlEngine {

    public static final String DEFAULT_JDBC_URL = "jdbc:h2:mem:fsdb;MODE=DB2;DB_CLOSE_DELAY=-1";

    private final String jdbcUrl;
    private final String username;
    private final String password;

    public H2Db2Executor() {
        this(DEFAULT_JDBC_URL, "sa", "");
    }

    public H2Db2Executor(String jdbcUrl, String username, String password) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new DataAccessException("H2 JDBC Driver not found on classpath", e);
        }
    }

    @Override
    public Connection openConnection() {
        try {
            return DriverManager.getConnection(jdbcUrl, username, password);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to open H2 DB2 connection: " + jdbcUrl, e);
        }
    }

    @Override
    public List<Map<String, Object>> selectList(Connection conn, SqlLoader.PreparedSql prepared) {
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement(prepared.getJdbcSql());
            bindParameters(ps, prepared.getParameters());
            rs = ps.executeQuery();
            ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();
            List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                for (int i = 1; i <= cols; i++) {
                    String label = meta.getColumnLabel(i).toUpperCase();
                    row.put(label, rs.getObject(i));
                }
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute SELECT: " + prepared.getJdbcSql(), e);
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
        }
    }

    @Override
    public int executeUpdate(Connection conn, SqlLoader.PreparedSql prepared) {
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(prepared.getJdbcSql());
            bindParameters(ps, prepared.getParameters());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute UPDATE/INSERT/DELETE: " + prepared.getJdbcSql(), e);
        } finally {
            closeQuietly(ps);
        }
    }

    @Override
    public void executeScript(String classpathResource) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = H2Db2Executor.class.getClassLoader();
        }
        InputStream is = cl.getResourceAsStream(classpathResource);
        if (is == null) {
            throw new DataAccessException("SQL script not found on classpath: " + classpathResource);
        }
        Connection conn = null;
        InputStreamReader reader = null;
        try {
            conn = openConnection();
            conn.setAutoCommit(true);
            reader = new InputStreamReader(is, StandardCharsets.UTF_8);
            RunScript.execute(conn, reader);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute SQL script: " + classpathResource, e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
            closeQuietly(conn);
        }
    }

    private void bindParameters(PreparedStatement ps, List<Object> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) {
            ps.setObject(i + 1, parameters.get(i));
        }
    }

    private void closeQuietly(AutoCloseable res) {
        if (res != null) {
            try {
                res.close();
            } catch (Exception ignored) {
            }
        }
    }
}
