package com.practice.ebaf.batch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Lưu nhật ký lỗi từng bản ghi/lô trong batch để đối soát hoặc báo cáo không mất dấu.
 */
public class ErrorLog {

    private final List<Entry> entries = new ArrayList<Entry>();

    public synchronized void log(String targetId, String message, Throwable cause) {
        entries.add(new Entry(new Date(), targetId, message, cause));
    }

    public synchronized boolean hasErrors() {
        return !entries.isEmpty();
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized List<Entry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<Entry>(entries));
    }

    public static final class Entry {
        private final Date timestamp;
        private final String targetId;
        private final String message;
        private final Throwable cause;

        public Entry(Date timestamp, String targetId, String message, Throwable cause) {
            this.timestamp = timestamp;
            this.targetId = targetId;
            this.message = message;
            this.cause = cause;
        }

        public Date getTimestamp() {
            return timestamp;
        }

        public String getTargetId() {
            return targetId;
        }

        public String getMessage() {
            return message;
        }

        public Throwable getCause() {
            return cause;
        }
    }
}
