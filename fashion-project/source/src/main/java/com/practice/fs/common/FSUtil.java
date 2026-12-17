package com.practice.fs.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * Tiện ích dùng chung cho toàn dự án FS (tiền tệ BigDecimal, ngày tháng strict, JSON camelCase, magic bytes).
 */
public final class FSUtil {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private FSUtil() {
    }

    public static BigDecimal money(String amount) {
        if (amount == null || amount.trim().isEmpty()) {
            throw new IllegalArgumentException("Money amount must not be empty");
        }
        return new BigDecimal(amount.trim()).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal money(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static Date parseDateStrict(String text, String pattern) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Date string must not be empty");
        }
        SimpleDateFormat sdf = new SimpleDateFormat(pattern);
        sdf.setLenient(false);
        try {
            return sdf.parse(text.trim());
        } catch (ParseException e) {
            throw new IllegalArgumentException("Invalid date '" + text + "' for pattern " + pattern, e);
        }
    }

    public static boolean isWithinMonths(Date from, Date to, int maxMonths) {
        if (from == null || to == null || to.before(from)) {
            return false;
        }
        Calendar limit = Calendar.getInstance();
        limit.setTime(from);
        limit.add(Calendar.MONTH, maxMonths);
        return !to.after(limit.getTime());
    }

    public static String toJson(Object value) {
        try {
            return JSON_MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize object to JSON", e);
        }
    }

    public static boolean isJpegOrPng(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return false;
        }
        boolean isJpeg = (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
        boolean isPng = bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47;
        return isJpeg || isPng;
    }

    public static boolean isPdf(byte[] bytes) {
        if (bytes == null || bytes.length < 5) {
            return false;
        }
        return bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
