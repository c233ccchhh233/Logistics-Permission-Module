package com.example.logistics.dto.system;

import java.util.List;

public class RolePermissionAssignRequest {
    private List<Long> permissionIds;

    public RolePermissionAssignRequest() {
    }

    public List<Long> getPermissionIds() {
        return permissionIds;
    }

    public void setPermissionIds(List<Long> permissionIds) {
        this.permissionIds = permissionIds;
    }
}

