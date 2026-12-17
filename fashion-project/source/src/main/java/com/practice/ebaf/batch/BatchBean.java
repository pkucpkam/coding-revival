package com.practice.ebaf.batch;

import com.practice.ebaf.db.DataSourceHandle;
import com.practice.ebaf.db.SqlEngine;

/**
 * Lớp cha cho mọi Batch job (HoldReleaseBatch, PaymentReconcileBatch, FSB6_B100).
 * Luôn gọi printExitCode(getExitCode()) trong finally.
 */
public abstract class BatchBean {

    private final CountManager countManager = new CountManager();
    private final ErrorLog errorLog = new ErrorLog();
    private int exitCode = 0;

    public final int execute(String[] args, SqlEngine engine) {
        try {
            runBatch(args, engine);
            if (errorLog.hasErrors() && exitCode == 0) {
                exitCode = -1;
            }
        } catch (Exception e) {
            exitCode = -1;
            errorLog.log("BATCH_FATAL", e.getMessage(), e);
        } finally {
            printExitCode(getExitCode());
        }
        return getExitCode();
    }

    protected abstract void runBatch(String[] args, SqlEngine engine) throws Exception;

    protected DataSourceHandle newDataSourceHandle(SqlEngine engine) {
        return new DataSourceHandle(engine);
    }

    protected CountManager getCountManager() {
        return countManager;
    }

    protected ErrorLog getErrorLog() {
        return errorLog;
    }

    public int getExitCode() {
        return exitCode;
    }

    protected void setExitCode(int exitCode) {
        this.exitCode = exitCode;
    }

    protected void printExitCode(int code) {
        String name = getClass().getSimpleName();
        if (name.isEmpty()) {
            name = getClass().getName();
        }
        System.out.println("[" + name + "] ExitCode=" + code);
    }
}
