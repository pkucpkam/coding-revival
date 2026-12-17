package com.practice.ebaf.db;

/**
 * Runtime exception cho tầng truy cập dữ liệu; luôn giữ nguyên cause.
 */
public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
