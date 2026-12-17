package com.practice.ebaf.db;

/**
 * Bộ kiểm soát kỷ luật transaction theo thread:
 * - Chế độ strict read-only audit chặn các thao tác chỉ đọc mở transaction.
 * - Phát hiện transaction mở ra nhưng không được đóng hoặc rollback.
 */
public final class TxAuditGuard {

    private static final ThreadLocal<AuditState> STATE = new ThreadLocal<AuditState>() {
        @Override
        protected AuditState initialValue() {
            return new AuditState();
        }
    };

    private TxAuditGuard() {
    }

    public static void enableStrictReadOnlyAudit() {
        STATE.get().strictReadOnly = true;
    }

    public static void disableStrictReadOnlyAudit() {
        STATE.get().strictReadOnly = false;
    }

    public static boolean isStrictReadOnlyAuditEnabled() {
        return STATE.get().strictReadOnly;
    }

    public static void onBeginTransaction() {
        AuditState s = STATE.get();
        if (s.strictReadOnly) {
            throw new IllegalStateException("Strict audit violation: read-only operation attempted to beginTransaction()");
        }
        if (s.activeTx) {
            throw new IllegalStateException("Nested transaction detected: transaction is already active");
        }
        s.activeTx = true;
        s.txBeginCount++;
    }

    public static void onEndTransaction() {
        AuditState s = STATE.get();
        if (!s.activeTx) {
            throw new IllegalStateException("endTransaction() called without an active transaction");
        }
        s.activeTx = false;
    }

    public static void onRollback() {
        STATE.get().activeTx = false;
    }

    public static void onSelectExecuted() {
        STATE.get().selectCount++;
    }

    public static boolean isActiveTransaction() {
        return STATE.get().activeTx;
    }

    public static int getTxBeginCount() {
        return STATE.get().txBeginCount;
    }

    public static int getSelectCount() {
        return STATE.get().selectCount;
    }

    public static void resetCounters() {
        AuditState s = STATE.get();
        s.txBeginCount = 0;
        s.selectCount = 0;
    }

    public static void clearThread() {
        STATE.remove();
    }

    private static final class AuditState {
        private boolean strictReadOnly;
        private boolean activeTx;
        private int txBeginCount;
        private int selectCount;
    }
}
