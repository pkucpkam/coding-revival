package com.practice.ebaf.auth;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Đại diện thông tin người dùng đã xác thực phía server.
 * Controller/Module chỉ được đọc quyền và phạm vi shop/vùng từ đối tượng này,
 * tuyệt đối không tin dữ liệu quyền gửi từ client.
 */
public class UserObject implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String empNo;
    private final String empName;
    private final String email;
    private final Set<String> roles;
    private final Set<String> shopIds;
    private final String subRegion;
    private final String mainRegion;

    public UserObject(
            String empNo,
            String empName,
            String email,
            Set<String> roles,
            Set<String> shopIds,
            String subRegion,
            String mainRegion) {
        this.empNo = empNo;
        this.empName = empName;
        this.email = email;
        this.roles = roles == null
                ? Collections.<String>emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<String>(roles));
        this.shopIds = shopIds == null
                ? Collections.<String>emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<String>(shopIds));
        this.subRegion = subRegion;
        this.mainRegion = mainRegion;
    }

    public String getEmpNo() {
        return empNo;
    }

    public String getEmpName() {
        return empName;
    }

    public String getEmail() {
        return email;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public Set<String> getShopIds() {
        return shopIds;
    }

    public String getSubRegion() {
        return subRegion;
    }

    public String getMainRegion() {
        return mainRegion;
    }

    public boolean hasRole(String roleType) {
        return roleType != null && roles.contains(roleType);
    }

    public boolean ownsShop(String shopId) {
        return shopId != null && (shopIds.contains("ALL") || shopIds.contains(shopId));
    }
}
