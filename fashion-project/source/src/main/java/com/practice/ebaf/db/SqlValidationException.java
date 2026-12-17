package com.practice.ebaf.db;

/**
 * Báo lỗi khi câu SQL vi phạm quy tắc cứng DB2 (thiếu WITH UR, dùng NULLIF(':PARAM',''), ...).
 */
public class SqlValidationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SqlValidationException(String message) {
        super(message);
    }
}
