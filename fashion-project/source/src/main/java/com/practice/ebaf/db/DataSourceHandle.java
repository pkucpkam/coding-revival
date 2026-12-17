package com.practice.ebaf.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Tay cầm truy cập dữ liệu & điều khiển transaction (`ds`) truyền từ UCBean/BatchBean vào DBModule.
 */
public class DataSourceHandle {

    private final SqlEngine engine;
    private Connection txConnection;
    private boolean inTransaction;

    public DataSourceHandle(SqlEngine engine) {
        if (engine == null) {
            throw new IllegalArgumentException("SqlEngine must not be null");
        }
        this.engine = engine;
    }

    public void beginTransaction() {
        TxAuditGuard.onBeginTransaction();
        if (inTransaction) {
            throw new IllegalStateException("Transaction is already active on this DataSourceHandle");
        }
        Connection conn = engine.openConnection();
        try {
            conn.setAutoCommit(false);
        } catch (SQLException e) {
            closeQuietly(conn);
            TxAuditGuard.onRollback();
            throw new DataAccessException("Failed to begin transaction", e);
        }
        this.txConnection = conn;
        this.inTransaction = true;
    }

    public void endTransaction() {
        TxAuditGuard.onEndTransaction();
        if (!inTransaction || txConnection == null) {
            throw new IllegalStateException("endTransaction() called when no transaction is active");
        }
        try {
            txConnection.commit();
        } catch (SQLException e) {
            rollbackQuietly(txConnection);
            throw new DataAccessException("Failed to commit transaction", e);
        } finally {
            closeQuietly(txConnection);
            this.txConnection = null;
            this.inTransaction = false;
        }
    }

    public void rollback() {
        TxAuditGuard.onRollback();
        if (txConnection != null) {
            try {
                rollbackQuietly(txConnection);
            } finally {
                closeQuietly(txConnection);
                this.txConnection = null;
                this.inTransaction = false;
            }
        } else {
            this.inTransaction = false;
        }
    }

    public boolean isInTransaction() {
        return inTransaction;
    }

    public List<Map<String, Object>> selectList(String sqlKey, Map<String, Object> params) {
        TxAuditGuard.onSelectExecuted();
        SqlLoader.PreparedSql prepared = SqlLoader.prepare(sqlKey, params);
        if (inTransaction && txConnection != null) {
            return engine.selectList(txConnection, prepared);
        }
        Connection conn = engine.openConnection();
        try {
            conn.setAutoCommit(true);
            return engine.selectList(conn, prepared);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to configure autoCommit for SELECT", e);
        } finally {
            closeQuietly(conn);
        }
    }

    public Map<String, Object> selectOne(String sqlKey, Map<String, Object> params) {
        List<Map<String, Object>> rows = selectList(sqlKey, params);
        if (rows.isEmpty()) {
            return null;
        }
        if (rows.size() > 1) {
            throw new DataAccessException("Expected at most 1 row for " + sqlKey + " but got " + rows.size());
        }
        return rows.get(0);
    }

    public int executeUpdate(String sqlKey, Map<String, Object> params) {
        SqlLoader.PreparedSql prepared = SqlLoader.prepare(sqlKey, params);
        if (inTransaction && txConnection != null) {
            return engine.executeUpdate(txConnection, prepared);
        }
        Connection conn = engine.openConnection();
        try {
            conn.setAutoCommit(true);
            return engine.executeUpdate(conn, prepared);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute standalone update for " + sqlKey, e);
        } finally {
            closeQuietly(conn);
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
