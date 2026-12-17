package com.practice.ebaf.test;

/**
 * Khung assert gọn nhẹ cho các bài test AC và FSB6_B100Check.
 */
public final class MiniAssert {

    private MiniAssert() {
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError("Assertion failed (expected false): " + message);
        }
    }

    public static void assertNotNull(Object value, String message) {
        if (value == null) {
            throw new AssertionError("Assertion failed (expected non-null): " + message);
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null && actual == null) {
            return;
        }
        if (expected != null && expected.equals(actual)) {
            return;
        }
        throw new AssertionError(message + " — expected=<" + expected + "> but was=<" + actual + ">");
    }

    public static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " — expected=<" + expected + "> but was=<" + actual + ">");
        }
    }

    public static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return;
            }
            throw new AssertionError(
                    message + " — expected exception " + expectedType.getName() + " but caught " + t.getClass().getName(),
                    t);
        }
        throw new AssertionError(message + " — expected exception " + expectedType.getName() + " but nothing was thrown");
    }
}
