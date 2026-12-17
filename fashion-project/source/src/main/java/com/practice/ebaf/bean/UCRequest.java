package com.practice.ebaf.bean;

import com.practice.ebaf.auth.UserObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Đầu vào chuẩn cho UCBean, dùng được cả qua HTTP Servlet lẫn chạy test trực tiếp.
 */
public class UCRequest {

    private final String action;
    private final UserObject user;
    private final Map<String, String> params;
    private final String rawBody;

    public UCRequest(String action, UserObject user, Map<String, String> params, String rawBody) {
        this.action = action;
        this.user = user;
        this.params = params == null
                ? Collections.<String, String>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<String, String>(params));
        this.rawBody = rawBody;
    }

    public String getAction() {
        return action;
    }

    public UserObject getUser() {
        return user;
    }

    public Map<String, String> getParams() {
        return params;
    }

    public String getParam(String name) {
        return params.get(name);
    }

    public String getRawBody() {
        return rawBody;
    }
}
