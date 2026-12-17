package com.practice.ebaf.batch;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bộ đếm chỉ số chạy batch (READ / SUCCESS / SKIP / ERROR).
 */
public class CountManager {

    private final Map<String, Integer> counters = new LinkedHashMap<String, Integer>();

    public synchronized void increment(String key) {
        Integer cur = counters.get(key);
        counters.put(key, Integer.valueOf((cur == null ? 0 : cur.intValue()) + 1));
    }

    public synchronized int get(String key) {
        Integer cur = counters.get(key);
        return cur == null ? 0 : cur.intValue();
    }

    public synchronized Map<String, Integer> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(counters));
    }
}
