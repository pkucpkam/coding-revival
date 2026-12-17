package com.practice.fs.sys;

import com.practice.ebaf.auth.UserObject;
import com.practice.ebaf.bean.UCBean;
import com.practice.ebaf.bean.UCRequest;
import com.practice.ebaf.bean.UCResponse;
import com.practice.ebaf.db.DataSourceHandle;
import com.practice.ebaf.db.SqlEngine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller mẫu chuẩn UCBean: đọc không mở transaction, trả JSON camelCase.
 * Dùng để kiểm tra server Tomcat + H2 DB2 mode hoạt động thông suốt.
 */
public class SYS_0000 extends UCBean {

    private final SYS_0000_mod module = new SYS_0000_mod();

    @Override
    public UCResponse execute(UCRequest request, SqlEngine engine) {
        DataSourceHandle ds = newDataSourceHandle(engine);
        int employeeCount = module.countEmployees(ds);
        List<Map<String, Object>> rawEmployees = module.listEmployees(ds);

        List<Map<String, Object>> employees = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < rawEmployees.size(); i++) {
            Map<String, Object> row = rawEmployees.get(i);
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("empNo", row.get("EMP_NO"));
            item.put("empName", row.get("EMP_NAME"));
            item.put("email", row.get("EMAIL"));
            item.put("status", row.get("STATUS"));
            employees.add(item);
        }

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("ok", Boolean.TRUE);
        payload.put("service", "ebaf-fashion-practice");
        payload.put("employeeCount", Integer.valueOf(employeeCount));
        UserObject user = request != null ? request.getUser() : null;
        if (user != null) {
            Map<String, Object> u = new LinkedHashMap<String, Object>();
            u.put("empNo", user.getEmpNo());
            u.put("empName", user.getEmpName());
            u.put("roles", new ArrayList<String>(user.getRoles()));
            u.put("shopIds", new ArrayList<String>(user.getShopIds()));
            payload.put("currentUser", u);
        }
        payload.put("employees", employees);
        return UCResponse.okJson(payload);
    }
}
