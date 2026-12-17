package com.practice.ebaf.bean;

import com.practice.ebaf.auth.UserObject;
import com.practice.ebaf.db.DataSourceHandle;
import com.practice.ebaf.db.SqlEngine;

/**
 * Lớp cha cho mọi Controller/UseCase Bean (FSK0_0100, FSO1_0100, ...).
 */
public abstract class UCBean {

    public abstract UCResponse execute(UCRequest request, SqlEngine engine);

    protected DataSourceHandle newDataSourceHandle(SqlEngine engine) {
        return new DataSourceHandle(engine);
    }

    protected UserObject requireAuthenticatedUser(UCRequest request) {
        if (request == null || request.getUser() == null) {
            throw new SecurityException("Authenticated UserObject is required");
        }
        return request.getUser();
    }
}
