package com.example.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("login_logs")
public class LoginLog extends BaseEntity {
    private Long userId;
    private String username;
    private String ip;
    private String loginTime;
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getLoginTime() { return loginTime; }
    public void setLoginTime(String loginTime) { this.loginTime = loginTime; }

}
