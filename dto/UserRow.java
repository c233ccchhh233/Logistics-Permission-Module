package com.example.logistics.dto.system;

import java.util.List;

public class UserRow {
    private Long id;
    private String username;
    private String realName;
    private Integer enabled;
    private List<Long> roleIds;

    public UserRow() {
    }

    public UserRow(Long id, String username, String realName, Integer enabled, List<Long> roleIds) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.enabled = enabled;
        this.roleIds = roleIds;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }
}

