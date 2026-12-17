package com.practice.ebaf.bean;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Đầu ra chuẩn từ UCBean (hỗ trợ trả JSON hoặc chuyển tiếp JSP).
 */
public class UCResponse {

    private final int status;
    private final Object jsonBody;
    private final String forwardJsp;
    private final Map<String, Object> viewAttributes = new LinkedHashMap<String, Object>();

    private UCResponse(int status, Object jsonBody, String forwardJsp) {
        this.status = status;
        this.jsonBody = jsonBody;
        this.forwardJsp = forwardJsp;
    }

    public static UCResponse okJson(Object body) {
        return new UCResponse(200, body, null);
    }

    public static UCResponse errorJson(int status, String message) {
        Map<String, Object> err = new LinkedHashMap<String, Object>();
        err.put("ok", Boolean.FALSE);
        err.put("message", message);
        return new UCResponse(status, err, null);
    }

    public static UCResponse jsp(String jspPath) {
        return new UCResponse(200, null, jspPath);
    }

    public UCResponse attr(String key, Object value) {
        this.viewAttributes.put(key, value);
        return this;
    }

    public int getStatus() {
        return status;
    }

    public Object getJsonBody() {
        return jsonBody;
    }

    public String getForwardJsp() {
        return forwardJsp;
    }

    public Map<String, Object> getViewAttributes() {
        return viewAttributes;
    }

    public boolean isJspForward() {
        return forwardJsp != null && !forwardJsp.trim().isEmpty();
    }
}
