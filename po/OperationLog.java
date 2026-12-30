package com.example.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("operation_logs")
public class OperationLog extends BaseEntity {
    private Long userId;
    private String username;
    private String action;
    private String detail;
    private String note;
    private String operationTime;
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getOperationTime() { return operationTime; }
    public void setOperationTime(String operationTime) { this.operationTime = operationTime; }

}
