package com.practice.ebaf.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sinh mã tuần tự atomic theo định dạng yyyyMMdd_xxx (thread-safe, không SELECT COUNT).
 */
public final class SerialNumber {

    private static final ConcurrentHashMap<String, AtomicInteger> COUNTERS =
            new ConcurrentHashMap<String, AtomicInteger>();

    private SerialNumber() {
    }

    public static String nextId() {
        String datePart = new SimpleDateFormat("yyyyMMdd").format(new Date());
        return nextIdForDate(datePart);
    }

    public static String nextIdForDate(String yyyyMMdd) {
        AtomicInteger counter = COUNTERS.get(yyyyMMdd);
        if (counter == null) {
            AtomicInteger created = new AtomicInteger(0);
            AtomicInteger existing = COUNTERS.putIfAbsent(yyyyMMdd, created);
            counter = existing != null ? existing : created;
        }
        int seq = counter.incrementAndGet();
        return yyyyMMdd + "_" + String.format("%03d", Integer.valueOf(seq));
    }

    public static void resetForTest() {
        COUNTERS.clear();
    }
}
