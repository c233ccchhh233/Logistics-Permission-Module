package com.example.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("users")
public class User extends BaseEntity {
    private String username;
    private String password;
    private String realName;
    private Integer enabled;
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

}
