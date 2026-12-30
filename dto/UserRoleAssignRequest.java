package com.example.logistics.dto.system;

import java.util.List;

public class UserRoleAssignRequest {
    private List<Long> roleIds;

    public UserRoleAssignRequest() {
    }

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }
}

